package com.muyao.wanzaihyperos.data.demo

import com.muyao.wanzaihyperos.app.AppGraph
import com.muyao.wanzaihyperos.data.CountValue
import com.muyao.wanzaihyperos.data.repo.CountState
import com.muyao.wanzaihyperos.data.ListMeta
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.cjh52.Cjh52Exam
import com.muyao.wanzaihyperos.data.cjh52.Cjh52Notice
import com.muyao.wanzaihyperos.data.cjh52.ClazzInfo
import com.muyao.wanzaihyperos.data.cjh52.ClazzRepository
import com.muyao.wanzaihyperos.data.cjh52.Course
import com.muyao.wanzaihyperos.data.cjh52.CourseRepository
import com.muyao.wanzaihyperos.data.cjh52.ExamRepository
import com.muyao.wanzaihyperos.data.cjh52.GrowthRepository
import com.muyao.wanzaihyperos.data.cjh52.GrowthSnapshot
import com.muyao.wanzaihyperos.data.cjh52.Lecture
import com.muyao.wanzaihyperos.data.cjh52.LectureDetail
import com.muyao.wanzaihyperos.data.cjh52.LectureRegistrationState
import com.muyao.wanzaihyperos.data.cjh52.LectureActionResult
import com.muyao.wanzaihyperos.data.cjh52.LectureRepository
import com.muyao.wanzaihyperos.data.cjh52.NoticeRepository
import com.muyao.wanzaihyperos.data.jw.JwEngine
import com.muyao.wanzaihyperos.data.jw.JwFeature
import com.muyao.wanzaihyperos.data.jw.JwRawPage
import com.muyao.wanzaihyperos.data.jw.JwRepository
import com.muyao.wanzaihyperos.data.jw.JwTimetableRepository
import com.muyao.wanzaihyperos.data.jw.JwTimetableResult
import com.muyao.wanzaihyperos.data.portal.PortalAppEntry
import com.muyao.wanzaihyperos.data.portal.PortalAppGroup
import com.muyao.wanzaihyperos.data.portal.PortalBill
import com.muyao.wanzaihyperos.data.portal.PortalBillBucket
import com.muyao.wanzaihyperos.data.portal.PortalBillRepository
import com.muyao.wanzaihyperos.data.portal.PortalBroadcastDetail
import com.muyao.wanzaihyperos.data.portal.PortalBroadcastItem
import com.muyao.wanzaihyperos.data.portal.PortalBroadcastRepository
import com.muyao.wanzaihyperos.data.portal.PortalCatalog
import com.muyao.wanzaihyperos.data.portal.PortalCatalogRepository
import com.muyao.wanzaihyperos.data.portal.PortalFrequentAppsRepository
import com.muyao.wanzaihyperos.data.portal.PortalMessageGroup
import com.muyao.wanzaihyperos.data.portal.PortalMessageItem
import com.muyao.wanzaihyperos.data.portal.PortalMessageRepository
import com.muyao.wanzaihyperos.data.portal.PortalNewsGroup
import com.muyao.wanzaihyperos.data.portal.PortalNewsItem
import com.muyao.wanzaihyperos.data.portal.PortalNewsRepository
import com.muyao.wanzaihyperos.data.portal.PortalSearchRepository
import com.muyao.wanzaihyperos.data.portal.PortalTodoCounts
import com.muyao.wanzaihyperos.data.portal.PortalTodoRepository
import com.muyao.wanzaihyperos.data.portal.PortalUnreadRepository
import com.muyao.wanzaihyperos.data.repo.AccountEpoch
import com.muyao.wanzaihyperos.data.szty.SztyRepository
import com.muyao.wanzaihyperos.data.szty.SztySnapshot
import com.muyao.wanzaihyperos.data.todo.TodoBoard
import com.muyao.wanzaihyperos.data.todo.TodoRepository
import com.muyao.wanzaihyperos.data.tronclass.ClassHomework
import com.muyao.wanzaihyperos.data.tronclass.CourseDetailRepository
import com.muyao.wanzaihyperos.data.tronclass.HomeworkDetail
import com.muyao.wanzaihyperos.data.tronclass.HomeworkDetailRepository
import com.muyao.wanzaihyperos.data.tronclass.HomeworkRepository
import com.muyao.wanzaihyperos.data.tronclass.HomeworkSubmitResult
import com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerKind
import com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerResult
import com.muyao.wanzaihyperos.data.tronclass.RollcallRepository
import com.muyao.wanzaihyperos.data.tronclass.ScheduleRepository
import com.muyao.wanzaihyperos.data.tronclass.TronCourse
import com.muyao.wanzaihyperos.data.tronclass.TronCourseDetailBundle
import com.muyao.wanzaihyperos.data.tronclass.TronFeed
import com.muyao.wanzaihyperos.data.tronclass.TronFeedRepository
import com.muyao.wanzaihyperos.data.tronclass.TronHome
import com.muyao.wanzaihyperos.data.tronclass.TronHomeRepository
import com.muyao.wanzaihyperos.data.tronclass.TronMe
import com.muyao.wanzaihyperos.data.tronclass.TronMeRepository
import com.muyao.wanzaihyperos.data.tronclass.TronMember
import com.muyao.wanzaihyperos.data.tronclass.TronMembersRepository
import com.muyao.wanzaihyperos.data.tronclass.TronResource
import com.muyao.wanzaihyperos.data.tronclass.TronResourcesQuery
import com.muyao.wanzaihyperos.data.tronclass.TronResourcesRepository
import com.muyao.wanzaihyperos.data.tronclass.TronRollcall
import com.muyao.wanzaihyperos.data.tronclass.TronSchedule
import com.muyao.wanzaihyperos.data.zy.ZyEngine
import com.muyao.wanzaihyperos.data.zy.ZyLiveInfo
import com.muyao.wanzaihyperos.data.zy.ZyRepository
import com.muyao.wanzaihyperos.data.zy.ZyScheduleItem
import com.muyao.wanzaihyperos.net.ResponseCache
import com.muyao.wanzaihyperos.session.Cjh52Session
import com.muyao.wanzaihyperos.session.JwSession
import com.muyao.wanzaihyperos.session.PortalSession
import com.muyao.wanzaihyperos.session.SecureStore
import com.muyao.wanzaihyperos.session.SessionTransaction
import com.muyao.wanzaihyperos.session.SztySession
import com.muyao.wanzaihyperos.session.TronclassSession
import com.muyao.wanzaihyperos.session.ZhgySession
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/** 纯内存 SecureStore，仅服务演示模式，不触碰 Keystore 或磁盘。 */
internal class DemoSecureStore : SecureStore {
    private val map = linkedMapOf<String, String>()

    override fun read(key: String): String? = synchronized(map) { map[key] }

    override fun write(key: String, value: String?) {
        synchronized(map) {
            if (value == null) map.remove(key) else map[key] = value
        }
    }

    override fun delete(key: String) {
        synchronized(map) { map.remove(key) }
    }

    override fun writeAtomically(changes: Map<String, String?>) {
        synchronized(map) {
            changes.forEach { (k, v) -> if (v == null) map.remove(k) else map[k] = v }
        }
    }
}

/**
 * 组装纯内存、零磁盘/网络污染的完整演示 [AppGraph]。
 */
internal object DemoAppGraph {

    fun create(base: AppGraph): AppGraph {
        val now = DemoCampusData.nowMillis()
        val store = DemoSecureStore()
        val portalSession = PortalSession(store).apply {
            savePortalSession("demo-portal-token", DemoCampusData.DEMO_ACCOUNT, "[]")
        }
        val tronSession = TronclassSession(store).apply {
            saveTokens("demo-tron-access", "demo-tron-refresh")
            saveXSessionId("demo-x-session-id")
        }
        val cjh52Session = Cjh52Session(store).apply {
            save("demo-cjh52-token", now)
        }
        val zhgySession = ZhgySession(store).apply {
            save("demo-zhgy-code", now)
        }
        val jwSession = JwSession(store).apply {
            save(DemoCampusData.DEMO_ACCOUNT, "demo-only-placeholder", now)
        }
        val sztySession = SztySession(store).apply {
            save("demo-szty-token", 20250000, now)
        }
        val demoCache = ResponseCache(File(base.appContext.cacheDir, "demo_noop"))
        val demoEpoch = AccountEpoch(demoCache).apply {
            activate(DemoCampusData.DEMO_ACCOUNT, allowData = true)
        }
        val demoTx = SessionTransaction(
            store, portalSession, tronSession, cjh52Session, zhgySession, jwSession, sztySession,
        )

        val meta = ListMeta(updatedAtMillis = now, stale = false, hasMore = false)

        val tronHomeRepo = object : TronHomeRepository {
            private val _state = MutableStateFlow<ListState<TronHome>>(
                ListState.Content(listOf(TronHome(DemoCampusData.tronCourses(), DemoCampusData.tronTodos())), meta),
            )
            override val state: StateFlow<ListState<TronHome>> = _state.asStateFlow()
            override suspend fun refresh() {}
        }

        val rollcallRepo = object : RollcallRepository {
            private val _state = MutableStateFlow<ListState<TronRollcall>>(
                ListState.Content(DemoCampusData.initialRollcalls(), meta),
            )
            override val state: StateFlow<ListState<TronRollcall>> = _state.asStateFlow()
            override suspend fun refresh() {}
            override suspend fun answer(rollcallId: Int, kind: RollcallAnswerKind, code: String?): RollcallAnswerResult {
                val cur = (_state.value as? ListState.Content)?.items.orEmpty()
                _state.value = ListState.Content(
                    cur.map { item ->
                        if (item.id == rollcallId) item.copy(myStatus = "on_call", status = "finished", expired = true)
                        else item
                    },
                    meta.copy(updatedAtMillis = System.currentTimeMillis()),
                )
                return RollcallAnswerResult(ok = true, httpStatus = 200, message = AppI18n.s(R.string.i18n_demo_0148))
            }

            override suspend fun verifyAttendance(rollcallId: Int, courseId: Int): String? {
                val cur = (_state.value as? ListState.Content)?.items.orEmpty()
                return cur.firstOrNull { it.id == rollcallId }?.myStatus
            }
        }

        val homeworkRepo = object : HomeworkRepository {
            private val _state = MutableStateFlow<ListState<ClassHomework>>(
                ListState.Content(DemoCampusData.homeworksForCourse(9101), meta),
            )
            override val state: StateFlow<ListState<ClassHomework>> = _state.asStateFlow()
            private val _courseName = MutableStateFlow(AppI18n.s(R.string.i18n_demo_0149))
            override val courseName: StateFlow<String> = _courseName.asStateFlow()
            override var currentCourseId: Int = 9101
            override suspend fun load(courseId: Int, courseName: String) {
                currentCourseId = courseId
                _courseName.value = courseName
                _state.value = ListState.Content(DemoCampusData.homeworksForCourse(courseId), meta)
            }

            override suspend fun refresh() {}
        }

        val homeworkDetailRepo = object : HomeworkDetailRepository {
            private val _state = MutableStateFlow<ListState<HomeworkDetail>>(
                ListState.Content(listOf(DemoCampusData.homeworkDetail(9101, 7001, AppI18n.s(R.string.i18n_demo_0149), AppI18n.s(R.string.i18n_demo_0150))), meta),
            )
            override val state: StateFlow<ListState<HomeworkDetail>> = _state.asStateFlow()
            override suspend fun load(courseId: Int, homeworkId: Int, courseName: String, title: String) {
                _state.value = ListState.Content(listOf(DemoCampusData.homeworkDetail(courseId, homeworkId, courseName, title)), meta)
            }

            override suspend fun refresh() {}
            override suspend fun submit(comment: String, draft: Boolean): HomeworkSubmitResult =
                HomeworkSubmitResult(ok = true, httpStatus = 200, message = if (draft) AppI18n.s(R.string.i18n_demo_0151) else AppI18n.s(R.string.i18n_demo_0152))
        }

        val tronFeedRepo = object : TronFeedRepository {
            private val _state = MutableStateFlow<ListState<TronFeed>>(
                ListState.Content(
                    listOf(TronFeed(DemoCampusData.tronBulletins(), DemoCampusData.tronTodos(), DemoCampusData.tronCourses())),
                    meta,
                ),
            )
            override val state: StateFlow<ListState<TronFeed>> = _state.asStateFlow()
            override suspend fun refresh() {}
        }

        val tronMeRepo = object : TronMeRepository {
            private val _state = MutableStateFlow<ListState<TronMe>>(
                ListState.Content(listOf(TronMe(DemoCampusData.tronProfile(), DemoCampusData.stats())), meta),
            )
            override val state: StateFlow<ListState<TronMe>> = _state.asStateFlow()
            override suspend fun refresh() {}
        }

        val courseDetailRepo = object : CourseDetailRepository {
            private val _state = MutableStateFlow<ListState<TronCourseDetailBundle>>(
                ListState.Content(listOf(DemoCampusData.courseDetailBundle(DemoCampusData.tronCourses().first())), meta),
            )
            override val state: StateFlow<ListState<TronCourseDetailBundle>> = _state.asStateFlow()
            override suspend fun load(course: TronCourse) {
                _state.value = ListState.Content(listOf(DemoCampusData.courseDetailBundle(course)), meta)
            }

            override suspend fun refresh() {}
        }

        val tronMembersRepo = object : TronMembersRepository {
            private val _state = MutableStateFlow<ListState<TronMember>>(
                ListState.Content(DemoCampusData.tronMembers(), meta),
            )
            override val state: StateFlow<ListState<TronMember>> = _state.asStateFlow()
            private val _course = MutableStateFlow<TronCourse?>(DemoCampusData.tronCourses().first())
            override val course: StateFlow<TronCourse?> = _course.asStateFlow()
            override suspend fun open(course: TronCourse) {
                _course.value = course
            }

            override suspend fun refresh() {}
        }

        val tronResourcesRepo = object : TronResourcesRepository {
            private val _state = MutableStateFlow<ListState<TronResource>>(
                ListState.Content(DemoCampusData.tronResources(), meta),
            )
            override val state: StateFlow<ListState<TronResource>> = _state.asStateFlow()
            private val _query = MutableStateFlow(TronResourcesQuery())
            override val query: StateFlow<TronResourcesQuery> = _query.asStateFlow()
            override suspend fun open(query: TronResourcesQuery) {
                _query.value = query
                val filtered = if (query.keyword.isBlank()) DemoCampusData.tronResources()
                else DemoCampusData.tronResources().filter { it.name.contains(query.keyword, ignoreCase = true) }
                _state.value = if (filtered.isEmpty()) ListState.Empty(meta) else ListState.Content(filtered, meta)
            }

            override suspend fun refresh() {}
            override suspend fun loadMore() {}
        }

        val scheduleRepo = object : ScheduleRepository {
            private val _state = MutableStateFlow<ListState<TronSchedule>>(
                ListState.Content(listOf(DemoCampusData.tronSchedule()), meta),
            )
            override val state: StateFlow<ListState<TronSchedule>> = _state.asStateFlow()
            override val allowsPersistentCalibration: Boolean = false
            override suspend fun refresh() {}
        }

        val catalogData = DemoCampusData.portalCatalog()
        val catalogRepo = object : PortalCatalogRepository {
            private val _state = MutableStateFlow<ListState<PortalAppGroup>>(ListState.Content(catalogData.groups, meta))
            override val state: StateFlow<ListState<PortalAppGroup>> = _state.asStateFlow()
            override suspend fun refresh() {}
        }

        val frequentRepo = object : PortalFrequentAppsRepository {
            private val _state = MutableStateFlow<ListState<PortalAppEntry>>(
                ListState.Content(DemoCampusData.frequentApps(), meta),
            )
            override val state: StateFlow<ListState<PortalAppEntry>> = _state.asStateFlow()
            override suspend fun refresh() {}
        }

        val unreadRepo = object : PortalUnreadRepository {
            private val _state = MutableStateFlow(CountState(CountValue.Known(3), stale = false, updatedAtMillis = now))
            override val state: StateFlow<CountState> = _state.asStateFlow()
            override suspend fun refresh(force: Boolean): Boolean = true
            override fun reset() {}
        }

        val todoCountsRepo = object : PortalTodoRepository {
            private val _counts = MutableStateFlow<PortalTodoCounts?>(DemoCampusData.portalTodoCounts())
            override val counts: StateFlow<PortalTodoCounts?> = _counts.asStateFlow()
            private val _stale = MutableStateFlow(false)
            override val stale: StateFlow<Boolean> = _stale.asStateFlow()
            override suspend fun refresh(force: Boolean): Boolean = true
        }

        val newsGroups = DemoCampusData.newsGroups()
        val newsRepo = object : PortalNewsRepository {
            private val _groups = MutableStateFlow<ListState<PortalNewsGroup>>(ListState.Content(newsGroups, meta))
            override val groups: StateFlow<ListState<PortalNewsGroup>> = _groups.asStateFlow()
            private val _news = MutableStateFlow<ListState<PortalNewsItem>>(ListState.Content(DemoCampusData.newsItems(), meta))
            override val news: StateFlow<ListState<PortalNewsItem>> = _news.asStateFlow()
            private val _selectedGroup = MutableStateFlow<PortalNewsGroup?>(newsGroups.firstOrNull())
            override val selectedGroup: StateFlow<PortalNewsGroup?> = _selectedGroup.asStateFlow()
            override suspend fun refreshGroups() {}
            override suspend fun selectGroup(group: PortalNewsGroup) {
                _selectedGroup.value = group
            }

            override suspend fun loadMore() {}
            override suspend fun refreshKeepingContent() {}
        }

        val messageGroups = DemoCampusData.messageGroups()
        val messageRepo = object : PortalMessageRepository {
            private val _groups = MutableStateFlow<ListState<PortalMessageGroup>>(ListState.Content(messageGroups, meta))
            override val groups: StateFlow<ListState<PortalMessageGroup>> = _groups.asStateFlow()
            private val _messages = MutableStateFlow<ListState<PortalMessageItem>>(ListState.Content(DemoCampusData.initialMessages(), meta))
            override val messages: StateFlow<ListState<PortalMessageItem>> = _messages.asStateFlow()
            private val _selectedGroup = MutableStateFlow<PortalMessageGroup?>(messageGroups.firstOrNull())
            override val selectedGroup: StateFlow<PortalMessageGroup?> = _selectedGroup.asStateFlow()
            override suspend fun refreshGroups() {}
            override suspend fun selectGroup(group: PortalMessageGroup) {
                _selectedGroup.value = group
            }

            override suspend fun refreshMessages() {}
            override suspend fun loadMore() {}
            override suspend fun refreshKeepingContent() {}
            override suspend fun markRead(id: String): Boolean {
                val cur = (_messages.value as? ListState.Content)?.items.orEmpty()
                _messages.value = ListState.Content(cur.map { if (it.id == id) it.copy(isRead = true) else it }, meta)
                return true
            }

            override suspend fun markAllRead(group: String): Boolean {
                val cur = (_messages.value as? ListState.Content)?.items.orEmpty()
                _messages.value = ListState.Content(cur.map { if (it.group == group) it.copy(isRead = true) else it }, meta)
                return true
            }
        }

        val broadcastRepo = object : PortalBroadcastRepository {
            private val _state = MutableStateFlow<ListState<PortalBroadcastItem>>(
                ListState.Content(DemoCampusData.broadcasts(), meta),
            )
            override val state: StateFlow<ListState<PortalBroadcastItem>> = _state.asStateFlow()
            private val _detail = MutableStateFlow<ListState<PortalBroadcastDetail>>(ListState.Empty())
            override val detail: StateFlow<ListState<PortalBroadcastDetail>> = _detail.asStateFlow()
            override suspend fun refresh() {}
            override suspend fun restoreSnapshot() {}
            override suspend fun open(item: PortalBroadcastItem) {
                _detail.value = ListState.Content(listOf(DemoCampusData.broadcastDetail(item.id)), meta)
            }

            override fun closeDetail() {
                _detail.value = ListState.Empty()
            }
        }

        val searchRepo = object : PortalSearchRepository {
            private val _state = MutableStateFlow<ListState<PortalAppEntry>>(ListState.Empty())
            override val state: StateFlow<ListState<PortalAppEntry>> = _state.asStateFlow()
            override suspend fun search(keyword: String) {
                val q = keyword.trim()
                if (q.isEmpty()) {
                    clear()
                    return
                }
                val hits = catalogData.allApps.filter {
                    it.name.contains(q, ignoreCase = true) ||
                        it.groupName.contains(q, ignoreCase = true) ||
                        (it.introduction?.contains(q, ignoreCase = true) == true)
                }
                _state.value = if (hits.isEmpty()) ListState.Empty(meta) else ListState.Content(hits, meta)
            }

            override fun clear() {
                _state.value = ListState.Empty()
            }
        }

        val courseRepo = object : CourseRepository {
            private val _state = MutableStateFlow<ListState<Course>>(ListState.Content(DemoCampusData.cjh52Courses(), meta))
            override val state: StateFlow<ListState<Course>> = _state.asStateFlow()
            override suspend fun refresh() {}
        }

        val billRepo = object : PortalBillRepository {
            private val _bucket = MutableStateFlow(PortalBillBucket.TODO)
            override val bucket: StateFlow<PortalBillBucket> = _bucket.asStateFlow()
            private val _state = MutableStateFlow<ListState<PortalBill>>(ListState.Content(DemoCampusData.portalBills(), meta))
            override val state: StateFlow<ListState<PortalBill>> = _state.asStateFlow()
            override suspend fun refresh() {}
            override suspend fun selectBucket(bucket: PortalBillBucket) {
                _bucket.value = bucket
                val items = when (bucket) {
                    PortalBillBucket.TODO -> DemoCampusData.portalBills()
                    PortalBillBucket.APPLIED -> DemoCampusData.portalBills().take(1)
                    PortalBillBucket.FINISHED -> listOf(
                        PortalBill(
                            id = "BILL-2026-8509",
                            name = AppI18n.s(R.string.i18n_demo_0153),
                            description = AppI18n.s(R.string.i18n_demo_0154),
                            ownerId = DemoCampusData.DEMO_ACCOUNT,
                            ownerName = AppI18n.s(R.string.i18n_demo_0155),
                            createdAt = "2026-11-18 10:20:00",
                            state = 3,
                            handledAt = "2026-11-19 15:10:00",
                            detailUrl = null,
                        ),
                    )
                }
                _state.value = ListState.Content(items, meta)
            }

            override suspend fun loadMore() {}
        }

        val noticeRepo = object : NoticeRepository {
            private val _state = MutableStateFlow<ListState<Cjh52Notice>>(ListState.Content(DemoCampusData.notices(), meta))
            override val state: StateFlow<ListState<Cjh52Notice>> = _state.asStateFlow()
            override suspend fun refresh() {}
        }

        val examRepo = object : ExamRepository {
            private val _state = MutableStateFlow<ListState<Cjh52Exam>>(ListState.Content(DemoCampusData.exams(), meta))
            override val state: StateFlow<ListState<Cjh52Exam>> = _state.asStateFlow()
            override suspend fun refresh() {}
        }

        val growthRepo = object : GrowthRepository {
            private val _state = MutableStateFlow<ListState<GrowthSnapshot>>(
                ListState.Content(listOf(DemoCampusData.growthSnapshot()), meta),
            )
            override val state: StateFlow<ListState<GrowthSnapshot>> = _state.asStateFlow()
            override suspend fun refresh() {}
        }

        val clazzRepo = object : ClazzRepository {
            private val _state = MutableStateFlow<ListState<ClazzInfo>>(
                ListState.Content(listOf(DemoCampusData.clazzInfo()), meta),
            )
            override val state: StateFlow<ListState<ClazzInfo>> = _state.asStateFlow()
            override suspend fun refresh() {}
        }

        val todoBoardRepo = object : TodoRepository {
            private val _state = MutableStateFlow<ListState<TodoBoard>>(
                ListState.Content(listOf(DemoCampusData.todoBoard()), meta),
            )
            override val state: StateFlow<ListState<TodoBoard>> = _state.asStateFlow()
            override suspend fun refresh() {}
        }

        val lectureRepo = object : LectureRepository {
            private val _state = MutableStateFlow<ListState<Lecture>>(ListState.Content(DemoCampusData.lectures(), meta))
            private val registeredIds = mutableSetOf<String>()
            override val state: StateFlow<ListState<Lecture>> = _state.asStateFlow()
            private val _hasMore = MutableStateFlow(false)
            override val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()
            override suspend fun refresh() {}
            override suspend fun loadMore() {}
            override suspend fun fetchDetail(id: String): Result<LectureDetail> = runCatching {
                val lecture = DemoCampusData.lectures().firstOrNull { it.id == id } ?: error("讲座不存在")
                LectureDetail(
                    id = lecture.id, title = lecture.title, state = if (lecture.registering) "published" else "ended",
                    category = lecture.category, speaker = lecture.speaker, speakerUnit = lecture.unit,
                    speakerJob = lecture.speakerJob, speakerResume = "", content = "欢迎参加本场讲座。",
                    address = lecture.address, startMillis = lecture.startMillis, endMillis = lecture.endMillis,
                    deadlineMillis = lecture.deadlineMillis, standbyDeadlineMillis = lecture.deadlineMillis,
                    capacity = lecture.capacity, registered = lecture.registered, signedCount = null,
                    headName = "", headUnit = lecture.unit, appliedUnitName = lecture.unit,
                )
            }
            override suspend fun fetchMyRegistration(id: String): Result<LectureRegistrationState> =
                Result.success(LectureRegistrationState(registered = id in registeredIds, standby = false))
            override suspend fun register(id: String): LectureActionResult {
                if (DemoCampusData.lectures().none { it.id == id }) return LectureActionResult(false, message = "讲座不存在")
                registeredIds.add(id)
                return LectureActionResult(true, message = "报名成功")
            }
            override suspend fun cancelRegister(id: String): LectureActionResult {
                registeredIds.remove(id)
                return LectureActionResult(true, message = "已取消报名")
            }
        }

        val jwRepo = object : JwRepository {
            private val examState = MutableStateFlow<ListState<JwRawPage>>(
                ListState.Content(
                    listOf(
                        JwRawPage(
                            feature = JwFeature.EXAM,
                            root = buildJsonObject {
                                put("items", buildJsonArray {
                                    add(buildJsonObject {
                                        put("kcmc", AppI18n.s(R.string.i18n_demo_0149))
                                        put("kssj", AppI18n.s(R.string.i18n_demo_0156))
                                        put("cdmc", AppI18n.s(R.string.i18n_demo_0157))
                                        put("zwh", "18")
                                    })
                                    add(buildJsonObject {
                                        put("kcmc", AppI18n.s(R.string.i18n_demo_0158))
                                        put("kssj", AppI18n.s(R.string.i18n_demo_0159))
                                        put("cdmc", AppI18n.s(R.string.i18n_demo_0160))
                                        put("zwh", "07")
                                    })
                                })
                            },
                            rawLength = 256,
                            looksLikeHtml = false,
                        ),
                    ),
                    meta,
                ),
            )
            private val scoreState = MutableStateFlow<ListState<JwRawPage>>(
                ListState.Content(
                    listOf(
                        JwRawPage(
                            feature = JwFeature.SCORE,
                            root = buildJsonObject {
                                put("items", buildJsonArray {
                                    add(buildJsonObject {
                                        put("kcmc", AppI18n.s(R.string.i18n_demo_0161))
                                        put("cj", "92")
                                        put("xf", "4.0")
                                        put("jd", "4.2")
                                    })
                                    add(buildJsonObject {
                                        put("kcmc", AppI18n.s(R.string.i18n_demo_0162))
                                        put("cj", "89")
                                        put("xf", "3.5")
                                        put("jd", "3.9")
                                    })
                                })
                            },
                            rawLength = 256,
                            looksLikeHtml = false,
                        ),
                    ),
                    meta,
                ),
            )
            private val emptyState = MutableStateFlow<ListState<JwRawPage>>(ListState.Empty(meta))

            override fun state(feature: JwFeature): StateFlow<ListState<JwRawPage>> = when (feature) {
                JwFeature.EXAM -> examState.asStateFlow()
                JwFeature.SCORE -> scoreState.asStateFlow()
                else -> emptyState.asStateFlow()
            }

            override suspend fun load(feature: JwFeature, force: Boolean) {}
        }

        val jwTimetableRepo = object : JwTimetableRepository {
            private val _state = MutableStateFlow<ListState<JwTimetableResult>>(
                ListState.Content(listOf(DemoCampusData.jwTimetable()), meta),
            )
            override val state: StateFlow<ListState<JwTimetableResult>> = _state.asStateFlow()
            override val isCrawling: State<Boolean> = mutableStateOf(false)
            override suspend fun refresh() {}
        }

        val zyRepo = object : ZyRepository {
            private val _week = MutableStateFlow<ListState<ZyScheduleItem>>(
                ListState.Content(DemoCampusData.zySchedule(), meta),
            )
            override val week: StateFlow<ListState<ZyScheduleItem>> = _week.asStateFlow()
            override suspend fun load(force: Boolean) {}
            override suspend fun liveInfo(item: ZyScheduleItem): ZyLiveInfo = DemoCampusData.zyLiveInfo(item)
        }

        val sztyRepo = object : SztyRepository {
            private val _state = MutableStateFlow<ListState<SztySnapshot>>(
                ListState.Content(listOf(DemoCampusData.sztySnapshot()), meta),
            )
            override val state: StateFlow<ListState<SztySnapshot>> = _state.asStateFlow()
            override suspend fun refresh() {}
        }

        return AppGraph(
            appContext = base.appContext,
            client = base.client,
            portalSession = portalSession,
            tronclassSession = tronSession,
            cjh52Session = cjh52Session,
            casService = base.casService,
            api = base.api,
            cjh52 = base.cjh52,
            cjh52Recovery = base.cjh52Recovery,
            tronclass = base.tronclass,
            httpCache = demoCache,
            tronHome = tronHomeRepo,
            rollcall = rollcallRepo,
            homework = homeworkRepo,
            homeworkDetail = homeworkDetailRepo,
            tronFeed = tronFeedRepo,
            tronMe = tronMeRepo,
            courseDetail = courseDetailRepo,
            tronMembers = tronMembersRepo,
            tronResources = tronResourcesRepo,
            schedule = scheduleRepo,
            catalog = catalogRepo,
            frequent = frequentRepo,
            unread = unreadRepo,
            todo = todoCountsRepo,
            news = newsRepo,
            messages = messageRepo,
            broadcasts = broadcastRepo,
            search = searchRepo,
            courses = courseRepo,
            bills = billRepo,
            notices = noticeRepo,
            exams = examRepo,
            growth = growthRepo,
            clazz = clazzRepo,
            todoBoard = todoBoardRepo,
            lectures = lectureRepo,
            zhgySession = zhgySession,
            jwSession = jwSession,
            jwEngine = JwEngine(),
            jw = jwRepo,
            jwTimetable = jwTimetableRepo,
            zyEngine = ZyEngine(),
            zy = zyRepo,
            sztySession = sztySession,
            szty = sztyRepo,
            accountEpoch = demoEpoch,
            diagnostics = base.diagnostics,
            sessions = demoTx,
            isDemo = true,
        )
    }
}
