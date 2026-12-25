package com.muyao.wanzaihyperos.data.cjh52

import com.muyao.wanzaihyperos.data.ListMeta
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.jw.OwnerSnapshotStore
import com.muyao.wanzaihyperos.data.metaOrNull
import com.muyao.wanzaihyperos.data.repo.AccountEpoch
import com.muyao.wanzaihyperos.data.repo.StaleGuard
import com.muyao.wanzaihyperos.data.repo.catchingActive
import com.muyao.wanzaihyperos.data.repo.finishRefresh
import com.muyao.wanzaihyperos.data.repo.retainCachedOnFailure
import com.muyao.wanzaihyperos.data.settleFirstPage
import com.muyao.wanzaihyperos.data.startRefresh
import com.muyao.wanzaihyperos.net.Cjh52Client
import com.muyao.wanzaihyperos.net.HzcuException
import com.muyao.wanzaihyperos.net.asArrayOrNull
import com.muyao.wanzaihyperos.net.asBoolOrNull
import com.muyao.wanzaihyperos.net.asObjectOrNull
import com.muyao.wanzaihyperos.net.asStringOrNull
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File

interface CampusActivityRepository {
    val state: StateFlow<ListState<ActivityDetail>>
    suspend fun restoreSnapshot() {}
    suspend fun refresh(silent: Boolean = false)
    suspend fun fetchDetail(id: String): Result<ActivityDetail>
    suspend fun fetchRegistration(activityId: String): Result<ActivityRegistrationState>
    suspend fun register(activityId: String): Cjh52ActionResult
    suspend fun cancelRegister(activityId: String): Cjh52ActionResult
}

interface CampusLabourRepository {
    val state: StateFlow<ListState<LabourDetail>>
    suspend fun restoreSnapshot() {}
    suspend fun refresh(silent: Boolean = false)
    suspend fun fetchDetail(id: String): Result<LabourDetail>
    suspend fun fetchIsRegistered(id: String): Result<Boolean>
    suspend fun registerSelf(id: String): Cjh52ActionResult
    suspend fun cancelRegister(id: String): Cjh52ActionResult
}

class LiveCampusActivityRepository(
    private val client: Cjh52Client,
    private val clock: () -> Long = System::currentTimeMillis,
    private val epoch: AccountEpoch = AccountEpoch(),
    snapshotFile: File? = null,
) : CampusActivityRepository {
    private val service = Cjh52InteractionService(client)
    private val disk = OwnerSnapshotStore(snapshotFile, "cjh52-activities", epoch)
    private val guard = StaleGuard(epoch)
    private val mutex = Mutex()
    @Volatile private var diskSeeded = false
    private val _state = MutableStateFlow<ListState<ActivityDetail>>(ListState.FirstLoad)
    override val state: StateFlow<ListState<ActivityDetail>> = _state.asStateFlow()

    init { epoch.registerReset { guard.invalidate(); _state.value = ListState.FirstLoad; diskSeeded = false } }

    override suspend fun restoreSnapshot() {
        val token = epoch.token()
        withContext(Dispatchers.IO) {
            val raw = disk.read(token)
            val snapshot = raw?.let { catchingActive { Json.decodeFromString<Snapshot>(it) }.getOrNull() }
            epoch.publishData(token) {
                if (snapshot != null && _state.value === ListState.FirstLoad) {
                    _state.value = snapshot.items.mapNotNull { Cjh52ActivityParser.parseAbstract(buildJsonObject { put("data", it) }) }
                        .toListState(snapshot.updatedAtMillis, stale = true)
                }
                diskSeeded = true
            }
        }
    }

    override suspend fun refresh(silent: Boolean) {
        if (!diskSeeded) restoreSnapshot()
        val token = guard.begin()
        val ownerToken = epoch.token()
        try {
            mutex.withLock {
                if (!guard.isCurrent(token)) return
                val preserve = silent && (_state.value is ListState.Content || _state.value is ListState.Empty)
                if (!guard.publish(token) { if (!preserve) _state.value = _state.value.startRefresh() }) return
                val result = catchingActive {
                    val root = client.post(ACTIVITY_LIST_PATH, buildJsonObject { put("pageNum", 0); put("pageSize", 20) })
                    val rows = root["data"].asObjectOrNull()?.get("data").asArrayOrNull()
                        ?: root["data"].asArrayOrNull().orEmpty()
                    rows.mapNotNull { item ->
                        val obj = item.asObjectOrNull() ?: return@mapNotNull null
                        Cjh52ActivityParser.parseAbstract(buildJsonObject { put("data", obj) })
                    }
                }
                guard.publish(token) {
                    _state.value = result.fold(
                        onSuccess = { items -> diskSeeded = true; _state.value.settleFirstPage(items, clock()) { it.id } },
                        onFailure = { retainCachedOnFailure(_state.value, it.asCampusException()) },
                    )
                }
                if (result.isSuccess) persist(token, ownerToken)
            }
        } finally { guard.publish(token) { _state.value = _state.value.finishRefresh() } }
    }

    override suspend fun fetchDetail(id: String): Result<ActivityDetail> = catchingActive {
        service.findActivityAbstract(id) ?: throw HzcuException.Parse("活动详情数据无效")
    }
    override suspend fun fetchRegistration(activityId: String) = catchingActive {
        service.findRegistration(activityId).getOrThrow()
    }
    override suspend fun register(activityId: String) = service.registerActivityWithoutForm(activityId)
    override suspend fun cancelRegister(activityId: String) = service.cancelRegistration(activityId)

    private suspend fun persist(token: Long, ownerToken: Long) {
        if (!guard.isCurrent(token)) return
        val current = _state.value
        if (current !is ListState.Content && current !is ListState.Empty) return
        val snapshot = Snapshot((current as? ListState.Content)?.items.orEmpty().map(::activityJson), current.metaOrNull?.updatedAtMillis ?: clock())
        withContext(Dispatchers.IO) { catchingActive { disk.write(ownerToken, Json.encodeToString(snapshot)) } }
    }

    @Serializable private data class Snapshot(val items: List<JsonObject>, val updatedAtMillis: Long)
    companion object { private const val ACTIVITY_LIST_PATH = "/dapi/v2/activity/activity_service/find_activities_with_self_scope" }
}

class LiveCampusLabourRepository(
    private val client: Cjh52Client,
    private val clock: () -> Long = System::currentTimeMillis,
    private val epoch: AccountEpoch = AccountEpoch(),
    snapshotFile: File? = null,
) : CampusLabourRepository {
    private val service = Cjh52InteractionService(client)
    private val disk = OwnerSnapshotStore(snapshotFile, "cjh52-labours", epoch)
    private val guard = StaleGuard(epoch)
    private val mutex = Mutex()
    @Volatile private var diskSeeded = false
    private val _state = MutableStateFlow<ListState<LabourDetail>>(ListState.FirstLoad)
    override val state: StateFlow<ListState<LabourDetail>> = _state.asStateFlow()

    init { epoch.registerReset { guard.invalidate(); _state.value = ListState.FirstLoad; diskSeeded = false } }

    override suspend fun restoreSnapshot() {
        val token = epoch.token()
        withContext(Dispatchers.IO) {
            val raw = disk.read(token)
            val snapshot = raw?.let { catchingActive { Json.decodeFromString<LabourSnapshot>(it) }.getOrNull() }
            epoch.publishData(token) {
                if (snapshot != null && _state.value === ListState.FirstLoad) {
                    _state.value = snapshot.items.mapNotNull { Cjh52LabourParser.parseDetail(buildJsonObject { put("data", it) }) }
                        .toListState(snapshot.updatedAtMillis, stale = true)
                }
                diskSeeded = true
            }
        }
    }

    override suspend fun refresh(silent: Boolean) {
        if (!diskSeeded) restoreSnapshot()
        val token = guard.begin()
        val ownerToken = epoch.token()
        try {
            mutex.withLock {
                if (!guard.isCurrent(token)) return
                val preserve = silent && (_state.value is ListState.Content || _state.value is ListState.Empty)
                if (!guard.publish(token) { if (!preserve) _state.value = _state.value.startRefresh() }) return
                val result = catchingActive {
                    val root = client.post(LABOUR_LIST_PATH, buildJsonObject { put("pageNum", 0); put("pageSize", 20) })
                    val rows = root["data"].asObjectOrNull()?.get("data").asArrayOrNull()
                        ?: root["data"].asArrayOrNull().orEmpty()
                    rows.mapNotNull { item -> item.asObjectOrNull()?.let { Cjh52LabourParser.parseDetail(buildJsonObject { put("data", it) }) } }
                }
                guard.publish(token) {
                    _state.value = result.fold(
                        onSuccess = { items -> diskSeeded = true; _state.value.settleFirstPage(items, clock()) { it.id } },
                        onFailure = { retainCachedOnFailure(_state.value, it.asCampusException()) },
                    )
                }
                if (result.isSuccess && guard.isCurrent(token)) {
                    val current = _state.value
                    if (current is ListState.Content || current is ListState.Empty) {
                        val snapshot = LabourSnapshot((current as? ListState.Content)?.items.orEmpty().map(::labourJson), current.metaOrNull?.updatedAtMillis ?: clock())
                        withContext(Dispatchers.IO) { catchingActive { disk.write(ownerToken, Json.encodeToString(snapshot)) } }
                    }
                }
            }
        } finally { guard.publish(token) { _state.value = _state.value.finishRefresh() } }
    }

    override suspend fun fetchDetail(id: String) = catchingActive {
        service.findLabour(id) ?: throw HzcuException.Parse("劳动详情数据无效")
    }
    override suspend fun fetchIsRegistered(id: String) = catchingActive { service.isLabourRegistered(id) }
    override suspend fun registerSelf(id: String): Cjh52ActionResult {
        try {
            val sid = client.currentUser().userSid.toLongOrNull()
                ?: return Cjh52ActionResult(false, "未获取到当前用户 SID")
            return service.registerLabourSelf(id, sid)
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (error: HzcuException) { return Cjh52ActionResult(false, error.userText) }
    }
    override suspend fun cancelRegister(id: String) = service.cancelLabourRegistration(id)

    @Serializable private data class LabourSnapshot(val items: List<JsonObject>, val updatedAtMillis: Long)
    companion object { private const val LABOUR_LIST_PATH = "/dapi/v2/activity/labour_service/find_labours_with_self_scope" }
}

class DemoCampusActivityRepository : CampusActivityRepository {
    private val _state = MutableStateFlow<ListState<ActivityDetail>>(demoList(activitySamples))
    private val registered = mutableSetOf<String>()
    override val state: StateFlow<ListState<ActivityDetail>> = _state.asStateFlow()
    override suspend fun refresh(silent: Boolean) { _state.value = demoList(activitySamples) }
    override suspend fun fetchDetail(id: String) = activitySamples.find { it.id == id }?.let { Result.success(it) } ?: Result.failure(NoSuchElementException(id))
    override suspend fun fetchRegistration(activityId: String): Result<ActivityRegistrationState> = Result.success(
        if (activityId in registered) ActivityRegistrationState.Registered(null, "演示用户", "", null, false) else ActivityRegistrationState.NotRegistered,
    )
    override suspend fun register(activityId: String): Cjh52ActionResult = toggle(activityId, true)
    override suspend fun cancelRegister(activityId: String): Cjh52ActionResult = toggle(activityId, false)
    private fun toggle(id: String, value: Boolean): Cjh52ActionResult {
        if (activitySamples.none { it.id == id }) return Cjh52ActionResult(false, "活动不存在")
        if (value) registered.add(id) else registered.remove(id)
        return Cjh52ActionResult(true, if (value) "报名成功" else "取消成功")
    }
    companion object {
        private val activitySamples = listOf(
            ActivityDetail("demo-activity-free", "校园春日公益市集", "published", "志愿服务", "中心广场", "2027-04-18T09:00:00+08:00", "2027-04-18T12:00:00+08:00", "2027-04-17T20:00:00+08:00", "参与校园公益市集与旧物循环活动。", true, null, 28, null, false, "全校学生", "校级", "已发布"),
            ActivityDetail("demo-activity-form", "创意设计与校园文化交流会", "published", "文化交流", "图书馆报告厅", "2027-04-22T14:00:00+08:00", "2027-04-22T16:00:00+08:00", "2027-04-21T18:00:00+08:00", "围绕校园文化开展创意分享与交流。", false, 80, 34, "abcdef0123456789abcdef01", true, "全校学生", "校级", "已发布"),
        )
    }
}

class DemoCampusLabourRepository : CampusLabourRepository {
    private val _state = MutableStateFlow<ListState<LabourDetail>>(demoList(labourSamples))
    private val registered = mutableSetOf<String>()
    override val state: StateFlow<ListState<LabourDetail>> = _state.asStateFlow()
    override suspend fun refresh(silent: Boolean) { _state.value = demoList(labourSamples) }
    override suspend fun fetchDetail(id: String) = labourSamples.find { it.id == id }?.let { Result.success(it) } ?: Result.failure(NoSuchElementException(id))
    override suspend fun fetchIsRegistered(id: String): Result<Boolean> = Result.success(id in registered)
    override suspend fun registerSelf(id: String): Cjh52ActionResult = toggle(id, true)
    override suspend fun cancelRegister(id: String): Cjh52ActionResult = toggle(id, false)
    private fun toggle(id: String, value: Boolean): Cjh52ActionResult {
        if (labourSamples.none { it.id == id }) return Cjh52ActionResult(false, "劳动项目不存在")
        if (value) registered.add(id) else registered.remove(id)
        return Cjh52ActionResult(true, if (value) "报名成功" else "取消成功")
    }
    companion object {
        private val labourSamples = listOf(
            LabourDetail("demo-labour-garden", "校园绿地养护实践", "published", "生态实践园", 1808285400000L, 1808294400000L, 1808215200000L, 30, 18, "参与花草养护与环境整理，需自备便携水杯与运动鞋。"),
            LabourDetail("demo-labour-service", "图书整理与阅读空间服务", "published", "图书馆", 1808614800000L, 1808623800000L, 1808560800000L, 24, 11, "协助整理书籍上架，维护阅读区域安静整洁的秩序。"),
        )
    }
}

interface DirectInfoRepository {
    val state: StateFlow<ListState<DirectInfoItem>>
    suspend fun restoreSnapshot() {}
    suspend fun refresh(silent: Boolean = false)
    suspend fun fetchDetail(id: String): Result<DirectInfoItem>
}

data class DirectInfoItem(
    val id: String,
    val title: String,
    val publishTime: String,
    val finishTime: String,
    val collegeName: String,
    val userName: String,
    val noticeTypeName: String,
    val memo: String,
    val read: Boolean,
)

class LiveDirectInfoRepository(
    private val client: Cjh52Client,
    private val clock: () -> Long = System::currentTimeMillis,
    private val epoch: AccountEpoch = AccountEpoch(),
    snapshotFile: File? = null,
) : DirectInfoRepository {
    private val disk = OwnerSnapshotStore(snapshotFile, "cjh52-direct-info", epoch)
    private val guard = StaleGuard(epoch)
    private val mutex = Mutex()
    @Volatile private var diskSeeded = false
    private val _state = MutableStateFlow<ListState<DirectInfoItem>>(ListState.FirstLoad)
    override val state: StateFlow<ListState<DirectInfoItem>> = _state.asStateFlow()

    init { epoch.registerReset { guard.invalidate(); _state.value = ListState.FirstLoad; diskSeeded = false } }

    override suspend fun restoreSnapshot() {
        val token = epoch.token()
        withContext(Dispatchers.IO) {
            val raw = disk.read(token)
            val snapshot = raw?.let { catchingActive { Json.decodeFromString<DirectSnapshot>(it) }.getOrNull() }
            epoch.publishData(token) {
                if (snapshot != null && _state.value === ListState.FirstLoad) {
                    _state.value = snapshot.items.mapNotNull(::parseDirectInfoItem)
                        .toListState(snapshot.updatedAtMillis, stale = true)
                }
                diskSeeded = true
            }
        }
    }

    override suspend fun refresh(silent: Boolean) {
        if (!diskSeeded) restoreSnapshot()
        val token = guard.begin()
        val ownerToken = epoch.token()
        try {
            mutex.withLock {
                if (!guard.isCurrent(token)) return
                val preserve = silent && (_state.value is ListState.Content || _state.value is ListState.Empty)
                if (!guard.publish(token) { if (!preserve) _state.value = _state.value.startRefresh() }) return
                val result = catchingActive {
                    val active = fetchPage(finished = false, sortDirection = "ASC")
                    val finished = fetchPage(finished = true, sortDirection = "DESC")
                    (active + finished)
                        .distinctBy { it.id }
                        .sortedByDescending { it.publishTime.ifBlank { it.finishTime } }
                }
                guard.publish(token) {
                    _state.value = result.fold(
                        onSuccess = { items -> diskSeeded = true; _state.value.settleFirstPage(items, clock()) { it.id } },
                        onFailure = { retainCachedOnFailure(_state.value, it.asCampusException()) },
                    )
                }
                if (result.isSuccess && guard.isCurrent(token)) {
                    val current = _state.value
                    if (current is ListState.Content || current is ListState.Empty) {
                        val snapshot = DirectSnapshot(
                            (current as? ListState.Content)?.items.orEmpty().map(::directInfoJson),
                            current.metaOrNull?.updatedAtMillis ?: clock(),
                        )
                        withContext(Dispatchers.IO) { catchingActive { disk.write(ownerToken, Json.encodeToString(snapshot)) } }
                    }
                }
            }
        } finally { guard.publish(token) { _state.value = _state.value.finishRefresh() } }
    }

    override suspend fun fetchDetail(id: String): Result<DirectInfoItem> = catchingActive {
        val root = client.post(DIRECT_DETAIL_PATH, buildJsonObject { put("directInformationId", id) })
        val obj = root["data"].asObjectOrNull() ?: throw HzcuException.Parse("直达通知详情数据无效")
        parseDirectInfoItem(obj) ?: throw HzcuException.Parse("直达通知详情数据无效")
    }

    private suspend fun fetchPage(finished: Boolean, sortDirection: String): List<DirectInfoItem> {
        val root = client.post(DIRECT_LIST_PATH, buildJsonObject {
            put("title", "")
            put("pageNum", 0)
            put("pageSize", 20)
            put("sortDirection", sortDirection)
            put("finished", finished)
        })
        val rows = root["data"].asObjectOrNull()?.get("data").asArrayOrNull()
            ?: root["data"].asArrayOrNull().orEmpty()
        return rows.mapNotNull { it.asObjectOrNull()?.let(::parseDirectInfoItem) }
    }

    @Serializable private data class DirectSnapshot(val items: List<JsonObject>, val updatedAtMillis: Long)
    companion object {
        private const val DIRECT_LIST_PATH = "/dapi/v2/school_manager/direct_information_service/get_my_direct_information_list_for_app"
        private const val DIRECT_DETAIL_PATH = "/dapi/v2/school_manager/direct_information_service/get_direct_information_detail_for_app"
    }
}

class DemoDirectInfoRepository : DirectInfoRepository {
    private val _state = MutableStateFlow<ListState<DirectInfoItem>>(demoList(samples))
    override val state: StateFlow<ListState<DirectInfoItem>> = _state.asStateFlow()
    override suspend fun refresh(silent: Boolean) { _state.value = demoList(samples) }
    override suspend fun fetchDetail(id: String): Result<DirectInfoItem> =
        samples.find { it.id == id }?.let { Result.success(it) } ?: Result.failure(NoSuchElementException(id))
    companion object {
        private val samples = listOf(
            DirectInfoItem(
                id = "demo-direct-1",
                title = "关于期末考前宿舍安全用电排查的直达提醒",
                publishTime = "2026-12-25 10:00",
                finishTime = "2026-12-30 22:00",
                collegeName = "学生工作处",
                userName = "值班老师",
                noticeTypeName = "安全提醒",
                memo = "请在离校及考前检查寝室插排与大功率电器，确保人走断电。",
                read = false,
            ),
        )
    }
}

private fun parseDirectInfoItem(data: JsonObject): DirectInfoItem? {
    val id = data["id"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: return null
    return DirectInfoItem(
        id = id,
        title = data["title"].asStringOrNull().orEmpty(),
        publishTime = data["publishTime"].asStringOrNull().orEmpty(),
        finishTime = data["finishTime"].asStringOrNull().orEmpty(),
        collegeName = data["collegeName"].asStringOrNull().orEmpty(),
        userName = data["userName"].asStringOrNull().orEmpty(),
        noticeTypeName = data["directInformationNoticeTypeName"].asStringOrNull().orEmpty(),
        memo = htmlToPlainText(data["memo"].asStringOrNull().orEmpty()),
        read = data["read"].asBoolOrNull() ?: true,
    )
}

private fun directInfoJson(value: DirectInfoItem): JsonObject = buildJsonObject {
    put("id", value.id); put("title", value.title); put("publishTime", value.publishTime)
    put("finishTime", value.finishTime); put("collegeName", value.collegeName); put("userName", value.userName)
    put("directInformationNoticeTypeName", value.noticeTypeName); put("memo", value.memo); put("read", value.read)
}

private fun <T> List<T>.toListState(updatedAtMillis: Long, stale: Boolean): ListState<T> =
    if (isEmpty()) ListState.Empty(ListMeta(updatedAtMillis = updatedAtMillis, stale = stale))
    else ListState.Content(this, ListMeta(updatedAtMillis = updatedAtMillis, stale = stale))

private fun <T> demoList(items: List<T>): ListState<T> =
    if (items.isEmpty()) ListState.Empty(ListMeta(updatedAtMillis = System.currentTimeMillis()))
    else ListState.Content(items, ListMeta(updatedAtMillis = System.currentTimeMillis()))

private fun activityJson(value: ActivityDetail): JsonObject = buildJsonObject {
    put("id", value.id); put("name", value.name); put("state", value.state); put("type", value.type)
    put("address", value.address); put("startTime", value.startTimeIso); put("endTime", value.endTimeIso)
    put("registrationDeadline", value.registrationDeadlineIso); put("introduction", value.introduction)
    put("unlimitedRegistration", value.unlimitedRegistration); value.registrationNumber?.let { put("registrationNumber", it) }
    value.registeredCount?.let { put("registeredCount", it) }; value.formGroupId?.let { put("formGroupId", it) }
    put("toScore", value.toScore); put("participation", value.participation); put("level", value.level); put("approveStateName", value.approveStateName)
}

private fun labourJson(value: LabourDetail): JsonObject = buildJsonObject {
    put("id", value.id); put("name", value.name); put("state", value.state); put("address", value.address)
    value.startMillis?.let { put("startMillis", it) }; value.endMillis?.let { put("endMillis", it) }
    value.deadlineMillis?.let { put("deadline", it) }; value.capacity?.let { put("registrationNumber", it) }
    value.registeredCount?.let { put("registeredCount", it) }; put("content", value.content)
}

private fun Throwable.asCampusException(): HzcuException =
    this as? HzcuException ?: HzcuException.Parse("校园活动数据读取失败", cause = this)
