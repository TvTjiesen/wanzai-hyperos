package com.muyao.wanzaihyperos.data.portal

import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.settleFirstPage
import com.muyao.wanzaihyperos.data.startRefresh
import com.muyao.wanzaihyperos.data.withHasMore
import com.muyao.wanzaihyperos.data.repo.AccountEpoch
import com.muyao.wanzaihyperos.data.repo.StaleGuard
import com.muyao.wanzaihyperos.data.repo.catchingActive
import com.muyao.wanzaihyperos.data.repo.retainCachedOnFailure
import com.muyao.wanzaihyperos.data.jw.OwnerSnapshotStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import com.muyao.wanzaihyperos.net.HzcuResponse
import com.muyao.wanzaihyperos.net.HzcuException
import com.muyao.wanzaihyperos.net.PortalApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex

interface PortalBroadcastRepository {
    val state: StateFlow<ListState<PortalBroadcastItem>>
    val detail: StateFlow<ListState<PortalBroadcastDetail>>
    suspend fun refresh()
    suspend fun refresh(silent: Boolean) = refresh()
    suspend fun restoreSnapshot()
    suspend fun open(item: PortalBroadcastItem)
    fun closeDetail()
}

class LivePortalBroadcastRepository(
    private val readList: suspend () -> HzcuResponse,
    private val readDetail: suspend (String) -> HzcuResponse,
    private val clock: () -> Long = System::currentTimeMillis,
    private val epoch: AccountEpoch = AccountEpoch(),
    snapshotFile: File? = null,
) : PortalBroadcastRepository {
    constructor(api: PortalApi, epoch: AccountEpoch, snapshotFile: File? = null) : this(
        api::fetchBroadcasts, api::fetchBroadcastDetail, epoch = epoch, snapshotFile = snapshotFile,
    )

    private val guard = StaleGuard(epoch)
    private val detailGuard = StaleGuard(epoch)
    private val mutex = Mutex()
    private val _state = MutableStateFlow<ListState<PortalBroadcastItem>>(ListState.FirstLoad)
    private val _detail = MutableStateFlow<ListState<PortalBroadcastDetail>>(ListState.FirstLoad)
    override val state = _state.asStateFlow()
    override val detail = _detail.asStateFlow()
    private data class DetailKey(val owner: Long, val id: String)
    private val detailSnapshots = mutableMapOf<DetailKey, ListState<PortalBroadcastDetail>>()
    private val snapshotStore = snapshotFile?.let { OwnerSnapshotStore(it, "portal-broadcast-list", epoch) }
    private val snapshotJson = Json { ignoreUnknownKeys = true }
    @Serializable private data class BroadcastSnapshot(val rows: List<BroadcastRow>, val checkedAt: Long)
    @Serializable private data class BroadcastRow(val id: String, val title: String, val description: String, val sendTime: String)
    private var diskSeeded = false
    private var selectedId: String? = null
    private var activeDetailToken: Long? = null

    private fun <T> settled(state: ListState<T>): ListState<T> = when (state) {
        is ListState.Content -> state.copy(meta = state.meta.copy(refreshing = false, loadingMore = false))
        is ListState.Empty -> state.copy(meta = state.meta.copy(refreshing = false, loadingMore = false))
        else -> state
    }

    private fun rememberDetail() {
        val id = selectedId ?: return
        val current = settled(_detail.value)
        if (current is ListState.Content || current is ListState.Empty) {
            detailSnapshots[DetailKey(epoch.token(), id)] = current
        }
    }

    private fun <T> failed(state: ListState<T>, error: Throwable): ListState<T> {
        val failure = error.asPortalException()
        val current = settled(state)
        return if (failure is HzcuException.LoginExpired) when (current) {
            is ListState.Content -> current.copy(meta = current.meta.copy(stale = true, lastRefreshError = failure))
            is ListState.Empty -> current.copy(meta = current.meta.copy(stale = true, lastRefreshError = failure))
            else -> retainCachedOnFailure(current, failure)
        } else retainCachedOnFailure(current, failure)
    }

    init {
        epoch.registerReset {
            guard.invalidate()
            detailGuard.invalidate()
            detailSnapshots.clear()
            diskSeeded = false
            snapshotFile?.let { check(!it.exists() || it.delete()) { "Could not clear portal broadcast snapshot" } }
            selectedId = null
            activeDetailToken = null
            _state.value = ListState.FirstLoad
            _detail.value = ListState.FirstLoad
        }
    }

    override suspend fun restoreSnapshot() = withContext(Dispatchers.IO) {
        val owner = epoch.token()
        var shouldRead = false
        if (!epoch.publishData(owner) {
            if (!diskSeeded && epoch.identity() != null) { diskSeeded = true; shouldRead = true }
        } || !shouldRead) return@withContext
        val restored = catchingActive { snapshotStore?.read(owner)?.let { snapshotJson.decodeFromString<BroadcastSnapshot>(it) } }.getOrNull()
        epoch.publishData(owner) {
            if (restored != null && restored.checkedAt >= 0L && restored.rows.size <= 2000 &&
                restored.rows.all { it.id.isNotBlank() && it.id.length <= 512 && it.title.isNotBlank() && it.title.length <= 8192 }) {
                _state.value = _state.value.settleFirstPage(restored.rows.map {
                    PortalBroadcastItem(it.id, it.title, it.description, it.sendTime)
                }, restored.checkedAt) { it.id }.withHasMore(false).let { state ->
                    when (state) {
                        is ListState.Content -> state.copy(meta = state.meta.copy(stale = true))
                        is ListState.Empty -> state.copy(meta = state.meta.copy(stale = true))
                        else -> state
                    }
                }
            }
        }
    }

    override suspend fun refresh() = refresh(silent = false)

    override suspend fun refresh(silent: Boolean) {
        if (!mutex.tryLock()) return
        val token = guard.begin()
        val requestOwner = epoch.token()
        try {
            if (!guard.publish(token) { if (!silent) _state.value = _state.value.startRefresh() }) return
            val result = catchingActive { PortalBroadcastParser.parseList(readList().raw) }
            var persistedRows: List<PortalBroadcastItem>? = null
            var checkedAt = 0L
            guard.publish(token) {
                _state.value = result.fold(
                    onSuccess = { rows ->
                        checkedAt = clock()
                        persistedRows = rows
                        _state.value.settleFirstPage(rows, checkedAt) { item -> item.id }.withHasMore(false)
                    },
                    onFailure = { if (silent && it.asPortalException() !is HzcuException.LoginExpired) settled(_state.value) else failed(_state.value, it) },
                )
            }
            if (result.isSuccess) withContext(Dispatchers.IO) {
                if (guard.isCurrent(token) && epoch.isDataCurrent(requestOwner)) catchingActive {
                    val rows = persistedRows.orEmpty().map {
                        BroadcastRow(it.id, it.title, it.description, it.sendTime)
                    }
                    snapshotStore?.write(requestOwner, snapshotJson.encodeToString(BroadcastSnapshot(rows, checkedAt)))
                }
            }
        } finally {
            guard.publish(token) {
                _state.value = when (val current = _state.value) {
                    is ListState.Content -> current.copy(meta = current.meta.copy(refreshing = false))
                    is ListState.Empty -> current.copy(meta = current.meta.copy(refreshing = false))
                    else -> current
                }
            }
            mutex.unlock()
        }
    }

    override suspend fun open(item: PortalBroadcastItem) {
        var request: Long? = null
        if (!epoch.publishData(epoch.token()) {
            if (selectedId == item.id && activeDetailToken == detailGuard.current) return@publishData
            rememberDetail()
            request = detailGuard.begin()
            activeDetailToken = request
            selectedId = item.id
            val cached = detailSnapshots[DetailKey(epoch.token(), item.id)]
            val restored = if (cached is ListState.Content) {
                cached.copy(items = cached.items.map { it.copy(item = item) })
            } else cached
            _detail.value = (restored ?: ListState.FirstLoad).startRefresh()
        }) return
        val token = request ?: return
        try {
            val result = catchingActive { PortalBroadcastParser.parseDetail(readDetail(item.id).raw, item) }
            detailGuard.publish(token) {
                _detail.value = result.fold(
                    onSuccess = { _detail.value.settleFirstPage(listOf(it), clock()).withHasMore(false) },
                    onFailure = { failed(_detail.value, it) },
                )
            }
        } finally {
            detailGuard.publish(token) {
                activeDetailToken = null
                _detail.value = settled(_detail.value)
                rememberDetail()
            }
        }
    }

    override fun closeDetail() {
        epoch.publishData(epoch.token()) {
            rememberDetail()
            detailGuard.invalidate()
            activeDetailToken = null
            selectedId = null
            _detail.value = ListState.FirstLoad
        }
    }
}
