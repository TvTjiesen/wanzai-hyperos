package com.muyao.wanzaihyperos.ui.main.pages

import com.muyao.wanzaihyperos.ui.design.liquid.LocalNavBarVisible
import com.muyao.wanzaihyperos.ui.design.liquid.largeTitleItem
import com.muyao.wanzaihyperos.ui.design.liquid.rememberPageChromePilot
import com.muyao.wanzaihyperos.ui.design.liquid.pageBottomInsetDp
import com.muyao.wanzaihyperos.ui.design.liquid.statusBarTopPadding
import com.muyao.wanzaihyperos.ui.design.ai.AiBall
import com.muyao.wanzaihyperos.ui.design.ai.AiBallStates
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import com.muyao.wanzaihyperos.data.ListMeta
import com.muyao.wanzaihyperos.ui.main.pages.redesign.notifyBroadcastItems
import com.muyao.wanzaihyperos.ui.main.pages.redesign.notifyFreshnessLabel
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import com.muyao.wanzaihyperos.ui.design.BodyMark
import com.muyao.wanzaihyperos.ui.design.MarkIcon
import com.muyao.wanzaihyperos.ui.design.rememberSpringListEntrance
import com.muyao.wanzaihyperos.ui.design.springListEntrance
import com.muyao.wanzaihyperos.ui.design.rememberMotion
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.muyao.wanzaihyperos.ui.home.collectAsVisibleStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.muyao.wanzaihyperos.nav.HomeMorphState
import com.muyao.wanzaihyperos.nav.homeMorphSource
import com.muyao.wanzaihyperos.app.AppGraph
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.cjh52.ActivityDetail
import com.muyao.wanzaihyperos.data.cjh52.Cjh52Notice
import com.muyao.wanzaihyperos.data.cjh52.DirectInfoItem
import com.muyao.wanzaihyperos.data.cjh52.LabourDetail
import com.muyao.wanzaihyperos.data.cjh52.Lecture
import com.muyao.wanzaihyperos.data.portal.PortalNewsItem
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.Type
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Text
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton as TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 消息板塊：消息與新聞分兩段。
 *
 * 為什麼要分開：
 * - 消息是「給你的」（審批結果、通知），常要動作，會過期；
 * - 新聞是「給所有人看的」（校園新聞），通常只看一眼，不會過期。
 *
 * 混在一條時間軸上，使用者分不清「哪條需要我做事」。
 *
 * 資料來源：
 * - notices / lectures（CJH52 日常通知与爱讲座）
 * - news.news（門戶新聞介面）
 *
 * 介面上不寫「數據來自某某介面」那種開發說明 ——
 * 那是開發者要知道的事，不是使用者要看的。
 */
@Composable
fun NotifySectionPage(
    graph: AppGraph,
    onOpenRollcall: () -> Unit = {},
    onOpenTodos: () -> Unit = {},
    /** 點開一條消息：把它的 openurl 交給外部（真頁面接 Route.Web）。 */
    onOpenUrl: (String) -> Unit = {},
    /** 宿主兼容参数：本页已移除旧门户通知，不再触发已读写操作。 */
    onRead: (String) -> Unit = {},
    onReadAll: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    onOpenAccounts: () -> Unit = {},
    selectedFilter: Int? = null,
    onFilterChange: (Int) -> Unit = {},
    listState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    listPositions: MutableMap<String, Pair<Int, Int>> = remember { mutableMapOf() },
    morphState: HomeMorphState? = null,
) {
    val windowLayout = com.muyao.wanzaihyperos.ui.design.LocalWanzaiWindowLayout.current
    val newsState by graph.news.news.collectAsVisibleStateWithLifecycle()
    val broadcastState by graph.broadcasts.state.collectAsVisibleStateWithLifecycle()
    val broadcastDetail by graph.broadcasts.detail.collectAsVisibleStateWithLifecycle()
    val rollState by graph.rollcall.state.collectAsVisibleStateWithLifecycle()
    val todoState by graph.todoBoard.state.collectAsVisibleStateWithLifecycle()

    // The shell owns selection across detail routes; standalone previews retain a local fallback (2 = 通知 -> 日常通知).
    var localFilter by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(2) }
    val filter = selectedFilter ?: localFilter
    // 当前组刷新已加载页，成功后整体替换；请求期间保留原列表。
    var refreshing by remember { mutableStateOf(false) }
    val broadcastOwner = com.muyao.wanzaihyperos.ui.main.LocalPageEntryOwner.current
    var detailSelection by remember(broadcastOwner) { mutableStateOf<NotifyDetailSelection?>(null) }
    var dualActionSelection by remember(broadcastOwner) { mutableStateOf<NotifyDetailSelection?>(null) }
    var broadcastJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var broadcastsExpanded by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val newsGroupsState by graph.news.groups.collectAsVisibleStateWithLifecycle()
    val newsSelected by graph.news.selectedGroup.collectAsVisibleStateWithLifecycle()
    val pageActive = com.muyao.wanzaihyperos.ui.design.liquid.LocalPageActive.current
    val entryGate = com.muyao.wanzaihyperos.ui.main.LocalPageEntryGate.current
    val entryOwner = com.muyao.wanzaihyperos.ui.main.LocalPageEntryOwner.current
    fun selectDetail(next: NotifyDetailSelection?) {
        val wasBroadcast = detailSelection is NotifyDetailSelection.Broadcast
        val isBroadcast = next is NotifyDetailSelection.Broadcast
        if (wasBroadcast && (!isBroadcast || detailSelection != next)) {
            broadcastJob?.cancel()
            broadcastJob = null
            graph.broadcasts.closeDetail()
        }
        dualActionSelection = null
        detailSelection = selectNotifyDetail(detailSelection, next)
    }
    androidx.compose.runtime.DisposableEffect(graph.broadcasts, broadcastOwner) {
        onDispose {
            broadcastJob?.cancel()
            graph.broadcasts.closeDetail()
        }
    }
    val refreshGate = remember(entryOwner) { com.muyao.wanzaihyperos.data.portal.NoticeRefreshGate() }

    // ══════════ 通知来源的选择 ══════════
    //
    // 默认「全部」把 CJH52 五路实时源（日常 / 直达 / 活动 / 讲座 / 劳动）按时间倒序合并为一页时间流，
    // 对齐钉钉聚合阅读习惯；单选某个标签则只看该来源。
    var noticeSource by androidx.compose.runtime.saveable.rememberSaveable(entryOwner) {
        mutableStateOf(NOTICE_SOURCE_ALL)
    }
    var priorFilter by remember(entryOwner) { mutableStateOf(filter) }
    var priorNoticeSource by remember(entryOwner) { mutableStateOf(noticeSource) }
    LaunchedEffect(filter, noticeSource, entryOwner) {
        if (priorFilter != filter || priorNoticeSource != noticeSource) selectDetail(null)
        priorFilter = filter
        priorNoticeSource = noticeSource
    }
    val noticeState by graph.notices.state.collectAsVisibleStateWithLifecycle()
    val directState by graph.directInfos.state.collectAsVisibleStateWithLifecycle()
    val lectureState by graph.lectures.state.collectAsVisibleStateWithLifecycle()
    val lectureHasMore by graph.lectures.hasMore.collectAsVisibleStateWithLifecycle()
    val activityState by graph.campusActivities.state.collectAsVisibleStateWithLifecycle()
    val labourState by graph.campusLabours.state.collectAsVisibleStateWithLifecycle()
    LaunchedEffect(pageActive, entryOwner, entryGate, refreshGate) {
        if (!pageActive) return@LaunchedEffect
        graph.notices.restoreSnapshot()
        graph.directInfos.restoreSnapshot()
        graph.lectures.restoreSnapshot()
        graph.campusActivities.restoreSnapshot()
        graph.campusLabours.restoreSnapshot()
        graph.broadcasts.restoreSnapshot()
        if (entryGate.claim("notify", entryOwner)) {
            graph.fetch { graph.rollcall.refresh() }
            graph.fetch { graph.todoBoard.refresh() }
        }
        while (true) {
            val now = System.currentTimeMillis()
            if (refreshGate.claim("news-groups", graph.news.groups.value, now)) {
                graph.fetch { graph.news.refreshGroups() }
            }
            graph.news.selectedGroup.value?.let { group ->
                if (group.dataId != null && refreshGate.claim("news:${group.id}", graph.news.news.value, now)) {
                    graph.fetch { graph.news.refreshKeepingContent() }
                }
            }
            if (refreshGate.claim("system-announcements", graph.broadcasts.state.value, now)) {
                graph.fetch { graph.broadcasts.refresh(silent = graph.broadcasts.state.value !is ListState.FirstLoad) }
            }
            when (noticeSource) {
                NOTICE_SOURCE_ALL -> {
                    if (refreshGate.claim("daily-notices", graph.notices.state.value, now)) {
                        graph.fetch { graph.notices.refresh(silent = graph.notices.state.value !is ListState.FirstLoad) }
                    }
                    if (refreshGate.claim("direct-info", graph.directInfos.state.value, now)) {
                        graph.fetch { graph.directInfos.refresh(silent = graph.directInfos.state.value !is ListState.FirstLoad) }
                    }
                    if (refreshGate.claim("lectures", graph.lectures.state.value, now)) {
                        graph.fetch { graph.lectures.refresh(silent = graph.lectures.state.value !is ListState.FirstLoad) }
                    }
                    if (refreshGate.claim("activities", graph.campusActivities.state.value, now)) {
                        graph.fetch { graph.campusActivities.refresh(silent = graph.campusActivities.state.value !is ListState.FirstLoad) }
                    }
                    if (refreshGate.claim("labours", graph.campusLabours.state.value, now)) {
                        graph.fetch { graph.campusLabours.refresh(silent = graph.campusLabours.state.value !is ListState.FirstLoad) }
                    }
                }
                NOTICE_SOURCE_DAILY -> if (refreshGate.claim("daily-notices", graph.notices.state.value, now)) {
                    graph.fetch { graph.notices.refresh(silent = graph.notices.state.value !is ListState.FirstLoad) }
                }
                NOTICE_SOURCE_DIRECT -> if (refreshGate.claim("direct-info", graph.directInfos.state.value, now)) {
                    graph.fetch { graph.directInfos.refresh(silent = graph.directInfos.state.value !is ListState.FirstLoad) }
                }
                NOTICE_SOURCE_LECTURE -> if (refreshGate.claim("lectures", graph.lectures.state.value, now)) {
                    graph.fetch { graph.lectures.refresh(silent = graph.lectures.state.value !is ListState.FirstLoad) }
                }
                NOTICE_SOURCE_ACTIVITY -> if (refreshGate.claim("activities", graph.campusActivities.state.value, now)) {
                    graph.fetch { graph.campusActivities.refresh(silent = graph.campusActivities.state.value !is ListState.FirstLoad) }
                }
                NOTICE_SOURCE_LABOUR -> if (refreshGate.claim("labours", graph.campusLabours.state.value, now)) {
                    graph.fetch { graph.campusLabours.refresh(silent = graph.campusLabours.state.value !is ListState.FirstLoad) }
                }
            }
            kotlinx.coroutines.delay(60_000)
        }
    }

    LaunchedEffect(noticeSource, pageActive, entryOwner) {
        if (!pageActive) return@LaunchedEffect
        val now = System.currentTimeMillis()
        when (noticeSource) {
            NOTICE_SOURCE_ALL -> {
                graph.notices.restoreSnapshot()
                graph.directInfos.restoreSnapshot()
                graph.lectures.restoreSnapshot()
                graph.campusActivities.restoreSnapshot()
                graph.campusLabours.restoreSnapshot()
                if (refreshGate.claim("daily-notices", graph.notices.state.value, now)) {
                    graph.fetch { graph.notices.refresh(silent = graph.notices.state.value !is ListState.FirstLoad) }
                }
                if (refreshGate.claim("direct-info", graph.directInfos.state.value, now)) {
                    graph.fetch { graph.directInfos.refresh(silent = graph.directInfos.state.value !is ListState.FirstLoad) }
                }
                if (refreshGate.claim("lectures", graph.lectures.state.value, now)) {
                    graph.fetch { graph.lectures.refresh(silent = graph.lectures.state.value !is ListState.FirstLoad) }
                }
                if (refreshGate.claim("activities", graph.campusActivities.state.value, now)) {
                    graph.fetch { graph.campusActivities.refresh(silent = graph.campusActivities.state.value !is ListState.FirstLoad) }
                }
                if (refreshGate.claim("labours", graph.campusLabours.state.value, now)) {
                    graph.fetch { graph.campusLabours.refresh(silent = graph.campusLabours.state.value !is ListState.FirstLoad) }
                }
            }
            NOTICE_SOURCE_DAILY -> {
                graph.notices.restoreSnapshot()
                if (refreshGate.claim("daily-notices", graph.notices.state.value, now)) {
                    graph.fetch { graph.notices.refresh(silent = graph.notices.state.value !is ListState.FirstLoad) }
                }
            }
            NOTICE_SOURCE_DIRECT -> {
                graph.directInfos.restoreSnapshot()
                if (refreshGate.claim("direct-info", graph.directInfos.state.value, now)) {
                    graph.fetch { graph.directInfos.refresh(silent = graph.directInfos.state.value !is ListState.FirstLoad) }
                }
            }
            NOTICE_SOURCE_LECTURE -> {
                graph.lectures.restoreSnapshot()
                if (refreshGate.claim("lectures", graph.lectures.state.value, now)) {
                    graph.fetch { graph.lectures.refresh(silent = graph.lectures.state.value !is ListState.FirstLoad) }
                }
            }
            NOTICE_SOURCE_ACTIVITY -> {
                graph.campusActivities.restoreSnapshot()
                if (refreshGate.claim("activities", graph.campusActivities.state.value, now)) {
                    graph.fetch { graph.campusActivities.refresh(silent = graph.campusActivities.state.value !is ListState.FirstLoad) }
                }
            }
            NOTICE_SOURCE_LABOUR -> {
                graph.campusLabours.restoreSnapshot()
                if (refreshGate.claim("labours", graph.campusLabours.state.value, now)) {
                    graph.fetch { graph.campusLabours.refresh(silent = graph.campusLabours.state.value !is ListState.FirstLoad) }
                }
            }
        }
    }

    LaunchedEffect(newsGroupsState, newsSelected, pageActive, entryOwner) {
        if (!pageActive) return@LaunchedEffect
        val groups = (newsGroupsState as? ListState.Content)?.items.orEmpty()
        if (newsSelected == null) {
            groups.firstOrNull()?.let { g -> graph.fetch { graph.news.selectGroup(g) } }
        }
    }

    // 大標題交給頂欄（T53 的試點抽成共用實作）：標題是列表第 0 項，
    // 跟著內容一起滾，滾出去之後由頂欄接手小標題。
    // 原本這一頁自己畫了一個「消息/應用/設定」的大字 —— 那就是雙標題的來源：
    // 頂欄已經會顯示板塊名，頁內再畫一個，兩處的字體/位置遲早不一致。
    val pilot = rememberPageChromePilot(listState)
    val entrance = rememberSpringListEntrance(pilot.listState)
    val positionKey = when (filter) {
        3 -> "news:${newsSelected?.id.orEmpty()}:${newsSelected?.dataId}"
        else -> "section:$filter"
    }
    LaunchedEffect(positionKey, listState, listPositions) {
        val saved = listPositions[positionKey] ?: (0 to 0)
        androidx.compose.runtime.withFrameNanos { }
        listState.scrollToItem(saved.first, saved.second)
        androidx.compose.runtime.snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { listPositions[positionKey] = it }
    }

    val openRollcalls = (rollState as? ListState.Content)
        ?.items?.filter { !it.expired }.orEmpty()
    val todoGroups = (todoState as? ListState.Content)?.items?.firstOrNull()?.groups.orEmpty()
    // 未知不得当成 0（data/ListState.kt 的红线）：只有拿到结论的两种状态才敢给数字。
    // 原来这里把非 Content 一律 `?: 0`，于是「没取到」在筛选条和分组头上都长成「0」。
    // 委托属性（by collectAsState）不能智能转型，所以先落成局部 val 再判。
    val rollNow = rollState
    val todoNow = todoState
    val newsNow = newsState
    val rollCount: Int? = when (rollNow) {
        is ListState.Content -> openRollcalls.size
        is ListState.Empty -> 0
        else -> null
    }
    val todoCount: Int? = when (todoNow) {
        is ListState.Content -> todoNow.items.firstOrNull()?.knownTotal
        is ListState.Empty -> 0
        else -> null
    }
    val newsMeta = (newsNow as? ListState.Content)?.meta
    val newsCount: Int? = when (newsNow) {
        is ListState.Content -> newsNow.items.size
        is ListState.Empty -> 0
        else -> null
    }
    val broadcastCount: Int? = when (val current = broadcastState) {
        is ListState.Content -> current.items.size
        is ListState.Empty -> 0
        else -> null
    }
    val pendingCount: Int? =
        if (rollCount != null && todoCount != null) rollCount + todoCount else null
    val sourceLabel = when (filter) { 1 -> AppI18n.s(R.string.i18n_main_0237); 3, 4 -> AppI18n.s(R.string.i18n_main_0239); else -> AppI18n.s(R.string.i18n_data_0068) }
    val currentStates: List<ListState<*>> = when (filter) {
        1 -> listOf(rollState, todoState)
        3, 4 -> listOf(broadcastState, newsGroupsState, newsState)
        else -> when (noticeSource) {
            NOTICE_SOURCE_ALL -> listOf(noticeState, directState, lectureState, activityState, labourState)
            NOTICE_SOURCE_DAILY -> listOf(noticeState)
            NOTICE_SOURCE_DIRECT -> listOf(directState)
            NOTICE_SOURCE_LECTURE -> listOf(lectureState)
            NOTICE_SOURCE_ACTIVITY -> listOf(activityState)
            else -> listOf(labourState)
        }
    }
    val sourceLoading = refreshing || currentStates.any { it is ListState.FirstLoad || (it as? ListState.Content)?.meta?.refreshing == true }
    val showSilentBar = sourceLoading && !refreshing && currentStates.any { it is ListState.Content || it is ListState.Empty }
    val sourceError = currentStates.any { it is ListState.Failed || it is ListState.SessionExpired ||
        (it as? ListState.Content)?.meta?.hasRefreshProblem == true || (it as? ListState.Empty)?.meta?.hasRefreshProblem == true }
    val ballState = when {
        sourceError -> com.muyao.wanzaihyperos.ui.design.ai.AiBallState.Error
        sourceLoading -> com.muyao.wanzaihyperos.ui.design.ai.AiBallState.Loading
        filter == 1 -> AiBallStates.ofCount(pendingCount)
        else -> com.muyao.wanzaihyperos.ui.design.ai.AiBallState.Idle
    }
    val sourceDescription = when (filter) {
        1 -> com.muyao.wanzaihyperos.ui.common.listStateDescription(AppI18n.s(R.string.i18n_data_0059), rollState) + "\n" +
            com.muyao.wanzaihyperos.ui.common.listStateDescription(AppI18n.s(R.string.i18n_data_0060), todoState)
        3, 4 -> com.muyao.wanzaihyperos.ui.common.listStateDescription(AppI18n.s(R.string.i18n_net_0061), broadcastState) + "\n" +
            com.muyao.wanzaihyperos.ui.common.listStateDescription(AppI18n.s(R.string.i18n_main_0240), newsState)
        else -> when (noticeSource) {
            NOTICE_SOURCE_ALL -> AppI18n.s(R.string.i18n_notify_src_all)
            NOTICE_SOURCE_DAILY -> com.muyao.wanzaihyperos.ui.common.listStateDescription(AppI18n.s(R.string.i18n_demo_0040), noticeState)
            NOTICE_SOURCE_DIRECT -> com.muyao.wanzaihyperos.ui.common.listStateDescription(AppI18n.s(R.string.i18n_notify_direct_title), directState)
            NOTICE_SOURCE_LECTURE -> com.muyao.wanzaihyperos.ui.common.listStateDescription(AppI18n.s(R.string.i18n_app_0019), lectureState)
            NOTICE_SOURCE_ACTIVITY -> com.muyao.wanzaihyperos.ui.common.listStateDescription(AppI18n.s(R.string.i18n_notify_activity_title), activityState)
            else -> com.muyao.wanzaihyperos.ui.common.listStateDescription(AppI18n.s(R.string.i18n_notify_labour_title), labourState)
        }
    }
    fun refreshCurrent() {
        if (refreshing) return
        refreshing = true
        graph.fetch {
            try {
                when (filter) {
                    1 -> { graph.rollcall.refresh(); graph.todoBoard.refresh() }
                    2, 0 -> when (noticeSource) {
                        NOTICE_SOURCE_ALL -> {
                            graph.notices.refresh(silent = false)
                            graph.directInfos.refresh(silent = false)
                            graph.lectures.refresh(silent = false)
                            graph.campusActivities.refresh(silent = false)
                            graph.campusLabours.refresh(silent = false)
                        }
                        NOTICE_SOURCE_DAILY -> graph.notices.refresh(silent = false)
                        NOTICE_SOURCE_DIRECT -> graph.directInfos.refresh(silent = false)
                        NOTICE_SOURCE_LECTURE -> graph.lectures.refresh(silent = false)
                        NOTICE_SOURCE_ACTIVITY -> graph.campusActivities.refresh(silent = false)
                        NOTICE_SOURCE_LABOUR -> graph.campusLabours.refresh(silent = false)
                    }
                    3, 4 -> {
                        graph.broadcasts.refresh(silent = false)
                        graph.news.refreshGroups()
                        if (graph.news.selectedGroup.value != null) graph.news.refreshKeepingContent()
                    }
                    else -> Unit
                }
            } finally { refreshing = false }
        }
    }

    val dailyItems = (noticeState as? ListState.Content)?.items.orEmpty()
    val directItems = (directState as? ListState.Content)?.items.orEmpty()
    val lectureItems = (lectureState as? ListState.Content)?.items.orEmpty()
    val activityItems = (activityState as? ListState.Content)?.items.orEmpty()
    val labourItems = (labourState as? ListState.Content)?.items.orEmpty()
    val mergedFeed = remember(dailyItems, directItems, lectureItems, activityItems, labourItems) {
        buildList {
            dailyItems.forEach { add(UnifiedFeedEntry.Daily(it, it.publishedAt ?: it.createdAt ?: 0L)) }
            directItems.forEach { add(UnifiedFeedEntry.Direct(it, parseFeedTimeMillis(it.publishTime.ifBlank { it.finishTime }))) }
            activityItems.forEach { add(UnifiedFeedEntry.Activity(it, parseFeedTimeMillis(it.startTimeIso))) }
            lectureItems.forEach { add(UnifiedFeedEntry.LectureItem(it, parseFeedTimeMillis(it.startLocal))) }
            labourItems.forEach { add(UnifiedFeedEntry.Labour(it, it.startMillis ?: it.deadlineMillis ?: 0L)) }
        }.sortedByDescending { it.sortMillis }
    }

    val heroSubtitle = ""

    val contentInsets = com.muyao.wanzaihyperos.ui.design.LocalWanzaiContentInsets.current
    LaunchedEffect(pilot.listState, pageActive) {
        if (!pageActive) return@LaunchedEffect
        try {
            androidx.compose.runtime.snapshotFlow { pilot.listState.isScrollInProgress }
                .collect { scrolling -> pilot.onScroll(scrolling) }
        } finally {
            pilot.onScroll(false)
        }
    }

    val primaryPane: @Composable () -> Unit = {
        PullToRefresh(
            isRefreshing = refreshing,
            onRefresh = ::refreshCurrent,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = statusBarTopPadding()),
            refreshTexts = listOf(AppI18n.s(R.string.i18n_main_0161), AppI18n.s(R.string.i18n_main_0162), AppI18n.s(R.string.i18n_main_0163), AppI18n.s(R.string.i18n_main_0164)),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = pilot.listState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = Dims.screenH + contentInsets.primary.start,
                    end = Dims.screenH + contentInsets.primary.end,
                    top = 0.dp,
                    bottom = pageBottomInsetDp(LocalNavBarVisible.current),
                ),
                verticalArrangement = Arrangement.spacedBy(Dims.cardGap),
            ) {
            largeTitleItem(
                pilot = pilot,
                leading = { AiBall(
                    state = ballState, diameter = AiBall.DIAMETER_PAGE, hitSlop = AiBall.INLINE_SLOP,
                    stateDescription = sourceLabel + "。" + sourceDescription,
                    presentation = com.muyao.wanzaihyperos.ui.design.ai.AiBallPresentation.Home,
                    onDoubleTap = ::refreshCurrent,
                    work = com.muyao.wanzaihyperos.ui.design.ai.AiBallWork(
                        phase = when {
                            sourceError -> com.muyao.wanzaihyperos.ui.design.ai.AiBallWorkPhase.Error
                            sourceLoading -> com.muyao.wanzaihyperos.ui.design.ai.AiBallWorkPhase.Reading
                            else -> com.muyao.wanzaihyperos.ui.design.ai.AiBallWorkPhase.Ready
                        },
                    ),
                ) },
                // 2026-11-07 按设计稿 v2.1 复刻首屏英雄区：
                // 「校园消息 / 消息与动态 / 未读 8 · 09:40」三行 + 一条分隔线。
                // 副行是**服务端口径的未读数 + 这一份的时间**，取不到就整行不画（不编）。
                kicker = "",
                heroTitle = AppI18n.s(R.string.i18n_main_0241),
                subtitle = heroSubtitle,
                divider = true,
            )

            item(key = "tabs") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    NotifyFilters(
                        selected = filter,
                        onSelect = {
                            if (it != filter) {
                                localFilter = it
                                onFilterChange(it)
                            }
                        },
                    )
                    if (showSilentBar) {
                        androidx.compose.material3.LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(2.dp).clip(CircleShape),
                            color = MiuixTheme.colorScheme.primary,
                            trackColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.14f),
                        )
                    } else {
                        Spacer(Modifier.height(2.dp))
                    }
                }
            }

            if (filter == 1) {
                item(key = "todo-header") {
                    SectionHeader(text = AppI18n.s(R.string.i18n_main_0242), icon = MarkIcon.Warn, trailing = pendingCount?.toString() ?: "—")
                }
                item(key = "roll-state") {
                    when (val s = rollState) {
                        is ListState.Content -> Column {
                            ListFreshness(s.meta) { graph.fetch { graph.rollcall.refresh() } }
                            if (openRollcalls.isEmpty()) StatusHint(AppI18n.s(R.string.i18n_main_0243))
                            openRollcalls.forEach { r ->
                                PendingRow(
                                    title = r.title.ifBlank { AppI18n.s(R.string.i18n_main_0191) },
                                    subtitle = if (r.endTime.isBlank()) r.sourceLabel else AppI18n.f(R.string.i18n_main_0244, r.endTime, r.sourceLabel),
                                    action = AppI18n.s(R.string.i18n_main_0182),
                                    prominent = true,
                                    onClick = onOpenRollcall,
                                )
                                ThinDivider()
                            }
                        }
                        is ListState.Empty -> Column {
                            ListFreshness(s.meta) { graph.fetch { graph.rollcall.refresh() } }
                            StatusHint(AppI18n.s(R.string.i18n_main_0243))
                        }
                        is ListState.SessionExpired -> StatusError(AppI18n.s(R.string.i18n_main_0245), AppI18n.s(R.string.i18n_main_0246), AppI18n.s(R.string.i18n_main_0247), onOpenAccounts)
                        is ListState.Failed -> StatusError(AppI18n.s(R.string.i18n_main_0248), s.error.userText, AppI18n.s(R.string.i18n_main_0249), onOpenRollcall)
                        is ListState.FirstLoad -> StatusHint(AppI18n.s(R.string.i18n_main_0250))
                    }
                }
                item(key = "todo-card") {
                    when (val s = todoState) {
                        is ListState.Content -> Column(Modifier.fillMaxWidth()) {
                            ListFreshness(s.meta) { graph.fetch { graph.todoBoard.refresh() } }
                            todoGroups.forEach { group ->
                                GroupHead(
                                    name = group.source.label,
                                    count = group.items.size,
                                    note = "",
                                )
                                if (group.failed) {
                                    StatusError(AppI18n.s(R.string.state_error_title), group.error.orEmpty(), AppI18n.s(R.string.i18n_main_0251), onOpenTodos)
                                } else if (group.items.isEmpty()) {
                                    StatusHint(AppI18n.s(R.string.i18n_main_0252))
                                }
                                group.items.take(2).forEachIndexed { idx, t ->
                                    PendingRow(
                                        title = t.title,
                                        subtitle = listOfNotNull(t.subtitle.takeIf { it.isNotBlank() }, t.timeText.takeIf { it.isNotBlank() }).joinToString(" · "),
                                        action = AppI18n.s(R.string.i18n_main_0206),
                                        onClick = onOpenTodos,
                                    )
                                    ThinDivider()
                                }
                                if (group.items.size > 2 || group.hasMore) {
                                    TextButton(AppI18n.s(R.string.i18n_main_0253), onClick = onOpenTodos, modifier = Modifier.heightIn(min = 48.dp))
                                }
                            }
                        }
                        is ListState.Empty -> Column {
                            ListFreshness(s.meta) { graph.fetch { graph.todoBoard.refresh() } }
                            StatusHint(AppI18n.s(R.string.i18n_main_0252))
                        }
                        is ListState.SessionExpired -> StatusError(AppI18n.s(R.string.i18n_main_0207), AppI18n.s(R.string.i18n_main_0254), AppI18n.s(R.string.i18n_main_0247), onOpenAccounts)
                        is ListState.Failed -> StatusError(AppI18n.s(R.string.i18n_main_0255), s.error.userText, AppI18n.s(R.string.i18n_main_0251), onOpenTodos)
                        is ListState.FirstLoad -> StatusHint(AppI18n.s(R.string.i18n_main_0256))
                    }
                }
            }

            if (filter == 2 || filter == 0) {

            // ══════════ 通知来源 ══════════
            //
            // 只在两份 CJH52 通知来源间切换，不再保留门户历史消息。
            item(key = "notice-sources") {
                NoticeSourceChips(
                    selected = noticeSource,
                    onSelect = { source ->
                        noticeSource = source
                    },
                )
            }

            if (noticeSource == NOTICE_SOURCE_ALL) {
                val merged = mergedFeed
                val anySessionExpired = currentStates.any { it is ListState.SessionExpired }
                if (anySessionExpired && merged.isEmpty()) {
                    item(key = "all-expired") {
                        StatusError(AppI18n.s(R.string.i18n_main_0258), AppI18n.s(R.string.i18n_main_0259), AppI18n.s(R.string.i18n_main_0247), onOpenAccounts)
                    }
                } else if (merged.isEmpty() && sourceLoading) {
                    item(key = "all-loading") { StatusHint(AppI18n.s(R.string.i18n_main_0257)) }
                } else if (merged.isEmpty()) {
                    item(key = "all-empty") { StatusHint(AppI18n.s(R.string.i18n_main_0261)) }
                } else {
                    merged.forEach { entry ->
                        item(key = entry.key) {
                            Box(Modifier.springListEntrance(entrance, entry.key)) {
                                when (entry) {
                                    is UnifiedFeedEntry.Daily -> DailyNoticeRow(
                                        notice = entry.item,
                                        sourceTag = AppI18n.s(R.string.i18n_notify_src_daily),
                                        onClick = { selectDetail(NotifyDetailSelection.Notice(entry.item)) },
                                    )
                                    is UnifiedFeedEntry.Direct -> DirectNoticeRow(
                                        item = entry.item,
                                        sourceTag = AppI18n.s(R.string.i18n_notify_src_direct),
                                        onClick = { selectDetail(NotifyDetailSelection.Direct(entry.item)) },
                                    )
                                    is UnifiedFeedEntry.Activity -> ActivityNoticeRow(
                                        activity = entry.item,
                                        sourceTag = AppI18n.s(R.string.i18n_notify_src_activity),
                                        onOpenDetail = { selectDetail(NotifyDetailSelection.Activity(entry.item)) },
                                    )
                                    is UnifiedFeedEntry.LectureItem -> LectureNoticeRow(
                                        lecture = entry.item,
                                        sourceTag = AppI18n.s(R.string.i18n_notify_src_lecture),
                                        onOpenUrl = onOpenUrl,
                                        onOpenDetail = { selectDetail(NotifyDetailSelection.LectureItem(entry.item)) },
                                    )
                                    is UnifiedFeedEntry.Labour -> LabourNoticeRow(
                                        labour = entry.item,
                                        sourceTag = AppI18n.s(R.string.i18n_notify_src_labour),
                                        onOpenDetail = { selectDetail(NotifyDetailSelection.Labour(entry.item)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (noticeSource == NOTICE_SOURCE_DIRECT) {
                item(key = "direct-header") {
                    GroupHead(
                        name = AppI18n.s(R.string.i18n_notify_direct_title),
                        count = (directState as? ListState.Content)?.items?.size,
                        note = "",
                    )
                }
                when (val s = directState) {
                    is ListState.FirstLoad -> item(key = "direct-loading") { StatusHint(AppI18n.s(R.string.i18n_notify_direct_loading)) }
                    is ListState.SessionExpired -> item(key = "direct-expired") {
                        StatusError(AppI18n.s(R.string.i18n_main_0258), AppI18n.s(R.string.i18n_main_0259), AppI18n.s(R.string.i18n_main_0247), onOpenAccounts)
                    }
                    is ListState.Failed -> item(key = "direct-failed") {
                        StatusError(AppI18n.s(R.string.i18n_notify_direct_failed), s.error.userText, AppI18n.s(R.string.action_retry)) {
                            graph.fetch { graph.directInfos.refresh(silent = false) }
                        }
                    }
                    is ListState.Empty -> item(key = "direct-empty") {
                        Column {
                            ListFreshness(s.meta) { graph.fetch { graph.directInfos.refresh(silent = false) } }
                            StatusHint(AppI18n.s(R.string.i18n_notify_direct_empty))
                        }
                    }
                    is ListState.Content -> {
                        item(key = "direct-freshness") {
                            ListFreshness(s.meta) { graph.fetch { graph.directInfos.refresh(silent = false) } }
                        }
                        if (s.items.isEmpty()) {
                            item(key = "direct-none") { StatusHint(AppI18n.s(R.string.i18n_notify_direct_empty)) }
                        } else {
                            s.items.forEachIndexed { index, directItem ->
                                val itemKey = "direct-${directItem.id}"
                                item(key = itemKey) {
                                    Column(Modifier.springListEntrance(entrance, itemKey)) {
                                        DirectNoticeRow(directItem, onClick = { selectDetail(NotifyDetailSelection.Direct(directItem)) })
                                        if (index != s.items.lastIndex) ThinDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (noticeSource == NOTICE_SOURCE_DAILY) {
                // ══════════ 日常通知（CJH52）══════════
                //
                // 与「应用 → 日常通知」同源同仓库（graph.notices），
                // 所以在这里刷新之后进那一页也是新数据，不会两处打架。
                item(key = "daily-header") {
                    GroupHead(
                        name = AppI18n.s(R.string.i18n_demo_0040),
                        count = (noticeState as? ListState.Content)?.items?.size,
                        note = "",
                    )
                }
                when (val s = noticeState) {
                    is ListState.FirstLoad -> item(key = "daily-loading") { StatusHint(AppI18n.s(R.string.i18n_main_0257)) }
                    is ListState.SessionExpired -> item(key = "daily-expired") {
                        StatusError(AppI18n.s(R.string.i18n_main_0258), AppI18n.s(R.string.i18n_main_0259), AppI18n.s(R.string.i18n_main_0247), onOpenAccounts)
                    }
                    is ListState.Failed -> item(key = "daily-failed") {
                        StatusError(AppI18n.s(R.string.i18n_main_0260), s.error.userText, AppI18n.s(R.string.action_retry)) {
                            graph.fetch { graph.notices.refresh(silent = graph.notices.state.value !is ListState.FirstLoad) }
                        }
                    }
                    is ListState.Empty -> item(key = "daily-empty") {
                        Column {
                            ListFreshness(s.meta) { graph.fetch { graph.notices.refresh(silent = graph.notices.state.value !is ListState.FirstLoad) } }
                            StatusHint(AppI18n.s(R.string.i18n_main_0261))
                        }
                    }
                    is ListState.Content -> {
                        item(key = "daily-freshness") {
                            ListFreshness(s.meta) { graph.fetch { graph.notices.refresh(silent = graph.notices.state.value !is ListState.FirstLoad) } }
                        }
                        if (s.items.isEmpty()) {
                            item(key = "daily-none") { StatusHint(AppI18n.s(R.string.i18n_main_0261)) }
                        } else {
                            s.items.forEachIndexed { index, notice ->
                                val itemKey = "daily-${notice.id}"
                                item(key = itemKey) {
                                    Column(Modifier.springListEntrance(entrance, itemKey)) {
                                        DailyNoticeRow(notice, onClick = { selectDetail(NotifyDetailSelection.Notice(notice)) })
                                        if (index != s.items.lastIndex) ThinDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (noticeSource == NOTICE_SOURCE_LECTURE) {
                // ══════════ 爱讲座（CJH52）══════════
                // 报名/取消报名是写操作，这里只读；要报名走「去原站报名」。
                item(key = "lecture-header") {
                    GroupHead(
                        name = AppI18n.s(R.string.i18n_app_0019),
                        count = (lectureState as? ListState.Content)?.items?.size,
                        note = AppI18n.s(R.string.i18n_main_0262),
                    )
                }
                when (val s = lectureState) {
                    is ListState.FirstLoad -> item(key = "lecture-loading") { StatusHint(AppI18n.s(R.string.i18n_main_0263)) }
                    is ListState.SessionExpired -> item(key = "lecture-expired") {
                        StatusError(AppI18n.s(R.string.i18n_main_0258), AppI18n.s(R.string.i18n_main_0259), AppI18n.s(R.string.i18n_main_0247), onOpenAccounts)
                    }
                    is ListState.Failed -> item(key = "lecture-failed") {
                        StatusError(AppI18n.s(R.string.i18n_main_0264), s.error.userText, AppI18n.s(R.string.action_retry)) {
                            graph.fetch { graph.lectures.refresh(silent = graph.lectures.state.value !is ListState.FirstLoad) }
                        }
                    }
                    is ListState.Empty -> item(key = "lecture-empty") {
                        Column {
                            ListFreshness(s.meta) { graph.fetch { graph.lectures.refresh(silent = graph.lectures.state.value !is ListState.FirstLoad) } }
                            StatusHint(AppI18n.s(R.string.i18n_main_0265))
                        }
                    }
                    is ListState.Content -> {
                        item(key = "lecture-freshness") {
                            ListFreshness(s.meta) { graph.fetch { graph.lectures.refresh(silent = graph.lectures.state.value !is ListState.FirstLoad) } }
                        }
                        if (s.items.isEmpty()) {
                            item(key = "lecture-none") { StatusHint(AppI18n.s(R.string.i18n_main_0265)) }
                        } else {
                            s.items.forEachIndexed { index, lecture ->
                                val itemKey = "lecture-${lecture.id}"
                                item(key = itemKey) {
                                    Column(Modifier.springListEntrance(entrance, itemKey)) {
                                        LectureNoticeRow(lecture, onOpenUrl = onOpenUrl, onOpenDetail = { selectDetail(NotifyDetailSelection.LectureItem(lecture)) })
                                        if (index != s.items.lastIndex) ThinDivider()
                                    }
                                }
                            }
                        }
                        if (lectureHasMore) {
                            item(key = "lecture-more") {
                                MoreRow(
                                    loading = s.meta.loadingMore || s.meta.refreshing,
                                    onClick = { graph.fetch { graph.lectures.loadMore() } },
                                )
                            }
                        }
                    }
                }
            }


            if (noticeSource == NOTICE_SOURCE_ACTIVITY) {
                item(key = "activity-header") {
                    GroupHead(
                        name = AppI18n.s(R.string.i18n_notify_activity_title),
                        count = (activityState as? ListState.Content)?.items?.size,
                        note = AppI18n.s(R.string.i18n_main_0262),
                    )
                }
                when (val s = activityState) {
                    is ListState.FirstLoad -> item(key = "activity-loading") { StatusHint(AppI18n.s(R.string.i18n_notify_activity_loading)) }
                    is ListState.SessionExpired -> item(key = "activity-expired") {
                        StatusError(AppI18n.s(R.string.i18n_main_0258), AppI18n.s(R.string.i18n_main_0259), AppI18n.s(R.string.i18n_main_0247), onOpenAccounts)
                    }
                    is ListState.Failed -> item(key = "activity-failed") {
                        StatusError(AppI18n.s(R.string.i18n_notify_activity_failed), s.error.userText, AppI18n.s(R.string.action_retry)) {
                            graph.fetch { graph.campusActivities.refresh(silent = false) }
                        }
                    }
                    is ListState.Empty -> item(key = "activity-empty") {
                        Column {
                            ListFreshness(s.meta) { graph.fetch { graph.campusActivities.refresh(silent = false) } }
                            StatusHint(AppI18n.s(R.string.i18n_notify_activity_empty))
                        }
                    }
                    is ListState.Content -> {
                        item(key = "activity-freshness") {
                            ListFreshness(s.meta) { graph.fetch { graph.campusActivities.refresh(silent = false) } }
                        }
                        if (s.items.isEmpty()) {
                            item(key = "activity-none") { StatusHint(AppI18n.s(R.string.i18n_notify_activity_empty)) }
                        } else {
                            s.items.forEachIndexed { index, activity ->
                                val itemKey = "activity-${activity.id}"
                                item(key = itemKey) {
                                    Column(Modifier.springListEntrance(entrance, itemKey)) {
                                        ActivityNoticeRow(activity, onOpenDetail = { selectDetail(NotifyDetailSelection.Activity(activity)) })
                                        if (index != s.items.lastIndex) ThinDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (noticeSource == NOTICE_SOURCE_LABOUR) {
                item(key = "labour-header") {
                    GroupHead(
                        name = AppI18n.s(R.string.i18n_notify_labour_title),
                        count = (labourState as? ListState.Content)?.items?.size,
                        note = AppI18n.s(R.string.i18n_main_0262),
                    )
                }
                when (val s = labourState) {
                    is ListState.FirstLoad -> item(key = "labour-loading") { StatusHint(AppI18n.s(R.string.i18n_notify_labour_loading)) }
                    is ListState.SessionExpired -> item(key = "labour-expired") {
                        StatusError(AppI18n.s(R.string.i18n_main_0258), AppI18n.s(R.string.i18n_main_0259), AppI18n.s(R.string.i18n_main_0247), onOpenAccounts)
                    }
                    is ListState.Failed -> item(key = "labour-failed") {
                        StatusError(AppI18n.s(R.string.i18n_notify_labour_failed), s.error.userText, AppI18n.s(R.string.action_retry)) {
                            graph.fetch { graph.campusLabours.refresh(silent = false) }
                        }
                    }
                    is ListState.Empty -> item(key = "labour-empty") {
                        Column {
                            ListFreshness(s.meta) { graph.fetch { graph.campusLabours.refresh(silent = false) } }
                            StatusHint(AppI18n.s(R.string.i18n_notify_labour_empty))
                        }
                    }
                    is ListState.Content -> {
                        item(key = "labour-freshness") {
                            ListFreshness(s.meta) { graph.fetch { graph.campusLabours.refresh(silent = false) } }
                        }
                        if (s.items.isEmpty()) {
                            item(key = "labour-none") { StatusHint(AppI18n.s(R.string.i18n_notify_labour_empty)) }
                        } else {
                            s.items.forEachIndexed { index, labour ->
                                val itemKey = "labour-${labour.id}"
                                item(key = itemKey) {
                                    Column(Modifier.springListEntrance(entrance, itemKey)) {
                                        LabourNoticeRow(labour, onOpenDetail = { selectDetail(NotifyDetailSelection.Labour(labour)) })
                                        if (index != s.items.lastIndex) ThinDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            }

            if (filter == 4 || filter == 3) {
                notifyBroadcastItems(
                    state = broadcastState,
                    onRefresh = { graph.fetch { graph.broadcasts.refresh() } },
                    onOpen = { announcement ->
                        broadcastJob?.cancel()
                        selectDetail(NotifyDetailSelection.Broadcast(announcement))
                        broadcastJob = graph.fetch { graph.broadcasts.open(announcement) }
                    },
                    onAccounts = onOpenAccounts,
                    expanded = broadcastsExpanded,
                    onToggleExpanded = { broadcastsExpanded = !broadcastsExpanded },
                )

                // ══════════ 校园新闻（合并至公告页）══════════
                item(key = "news-header") {
                    GroupHead(
                        name = AppI18n.s(R.string.i18n_main_0240),
                        count = newsCount ?: 0,
                        note = when {
                            newsCount == null -> AppI18n.s(R.string.i18n_main_0266)
                            newsMeta?.hasMore == true -> AppI18n.f(R.string.i18n_main_0267, newsCount)
                            else -> AppI18n.f(R.string.i18n_main_0268, newsCount)
                        },
                        prominent = true,
                    )
                }

                when (val s = newsGroupsState) {
                    is ListState.Content -> if (s.items.size > 1) {
                        item(key = "news-group-chips") {
                            val colors = MiuixTheme.colorScheme
                            androidx.compose.foundation.lazy.LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                s.items.forEach { group ->
                                    val active = newsSelected?.id == group.id
                                    item(key = "news-grp-${group.id}") {
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 32.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (active) colors.primary.copy(alpha = 0.16f) else colors.surface.copy(alpha = 0.62f))
                                                .border(
                                                    1.dp,
                                                    if (active) colors.primary.copy(alpha = 0.45f) else colors.dividerLine.copy(alpha = 0.55f),
                                                    RoundedCornerShape(999.dp),
                                                )
                                                .clickable(role = Role.Button) {
                                                    graph.fetch { graph.news.selectGroup(group) }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = group.name,
                                                fontSize = Type.caption,
                                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (active) colors.primary else colors.onSurfaceVariantSummary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }

            when (val s = newsGroupsState) {
                is ListState.SessionExpired -> item(key = "news-groups-expired") {
                    StatusError(AppI18n.s(R.string.i18n_main_0269), AppI18n.s(R.string.i18n_main_0270), AppI18n.s(R.string.i18n_main_0247), onOpenAccounts)
                }
                is ListState.Failed -> item(key = "news-groups-failed") {
                    StatusError(AppI18n.s(R.string.i18n_main_0271), s.error.userText, AppI18n.s(R.string.i18n_main_0272)) {
                        graph.fetch { graph.news.refreshGroups() }
                    }
                }
                is ListState.Empty -> item(key = "news-groups-empty") { StatusHint(AppI18n.s(R.string.i18n_main_0273)) }
                is ListState.Content -> if (s.meta.hasRefreshProblem) item(key = "news-groups-freshness") {
                    ListFreshness(s.meta) { graph.fetch { graph.news.refreshGroups() } }
                }
                else -> Unit
            }
            if (newsSelected != null || newsState is ListState.SessionExpired || newsState is ListState.Failed) when (val s = newsState) {
                is ListState.FirstLoad -> item(key = "news-loading") { StatusHint(AppI18n.s(R.string.i18n_main_0274)) }
                is ListState.SessionExpired -> item(key = "news-expired") {
                    StatusError(AppI18n.s(R.string.i18n_main_0269), AppI18n.s(R.string.i18n_main_0270), AppI18n.s(R.string.i18n_main_0247), onOpenAccounts)
                }
                is ListState.Failed -> item(key = "news-failed") {
                    StatusError(AppI18n.s(R.string.i18n_main_0275), s.error.userText, AppI18n.s(R.string.i18n_main_0276)) {
                        graph.fetch {
                            if (newsSelected == null) graph.news.refreshGroups()
                            else graph.news.refreshKeepingContent()
                        }
                    }
                }
                is ListState.Content -> {
                    item(key = "news-freshness") {
                        ListFreshness(s.meta) { graph.fetch { graph.news.refreshKeepingContent() } }
                    }
                    val items = s.items
                    if (items.isEmpty()) {
                        item(key = "news-empty") { StatusHint(AppI18n.s(R.string.i18n_main_0277)) }
                    } else {
                        items.forEachIndexed { index, news ->
                            val itemKey = "news-${newsSelected?.id}-$index-${news.id}"
                            item(key = itemKey) { Box(Modifier.springListEntrance(entrance, itemKey)) { NewsRow(news, onOpenUrl) } }
                        }
                    }
                    if (newsMeta?.hasMore == true) {
                        item(key = "news-more") {
                            MoreRow(
                                loading = newsMeta.loadingMore,
                                onClick = { graph.fetch { graph.news.loadMore() } },
                            )
                        }
                    }
                }
                is ListState.Empty -> item(key = "news-none") {
                    Column {
                        ListFreshness(s.meta) { graph.fetch { graph.news.refreshKeepingContent() } }
                        StatusHint(AppI18n.s(R.string.i18n_main_0278))
                    }
                }
            } else if (newsGroupsState is ListState.FirstLoad || newsGroupsState is ListState.Content) {
                item(key = "news-await-group") { StatusHint(AppI18n.s(R.string.i18n_main_0279)) }
            }
            }
        }
        }
        }
    }

    com.muyao.wanzaihyperos.ui.design.AdaptiveTwoPane(
        modifier = modifier.fillMaxSize(),
        layout = windowLayout,
        primary = primaryPane,
        secondary = {
            NotifyDualDetailPane(
                selection = detailSelection,
                broadcastDetail = broadcastDetail,
                onOpenActionSheet = { dualActionSelection = it },
                onOpenAccounts = onOpenAccounts,
                onRetryBroadcast = {
                    val item = (detailSelection as? NotifyDetailSelection.Broadcast)?.item
                    if (item != null) {
                        broadcastJob?.cancel()
                        broadcastJob = graph.fetch { graph.broadcasts.open(item) }
                    }
                },
                onClearSelection = {
                    selectDetail(null)
                    broadcastJob?.cancel()
                    broadcastJob = null
                    graph.broadcasts.closeDetail()
                },
            )
        },
    )

    val activeSheetSelection = if (!windowLayout.isDualPane) detailSelection else dualActionSelection
    val dismissActiveSheet: () -> Unit = {
        dualActionSelection = null
        if (!windowLayout.isDualPane) {
            selectDetail(null)
            broadcastJob?.cancel()
            broadcastJob = null
            graph.broadcasts.closeDetail()
        }
    }
    if (!windowLayout.isDualPane) {
        (detailSelection as? NotifyDetailSelection.Broadcast)?.item?.let { announcement ->
            com.muyao.wanzaihyperos.ui.main.pages.redesign.NotifyBroadcastSheet(
                selected = announcement,
                state = broadcastDetail,
                onRetry = {
                    broadcastJob?.cancel()
                    broadcastJob = graph.fetch { graph.broadcasts.open(announcement) }
                },
                onAccounts = onOpenAccounts,
                onDismiss = dismissActiveSheet,
            )
        }
        (detailSelection as? NotifyDetailSelection.Notice)?.item?.let { notice -> DailyNoticeSheet(notice, dismissActiveSheet) }
        (detailSelection as? NotifyDetailSelection.Direct)?.item?.let { directItem ->
            com.muyao.wanzaihyperos.ui.cjh52.DirectInfoDetailSheet(
                item = directItem,
                repository = graph.directInfos,
                onDismiss = dismissActiveSheet,
            )
        }
    }
    (activeSheetSelection as? NotifyDetailSelection.LectureItem)?.item?.let { lecture ->
        com.muyao.wanzaihyperos.ui.cjh52.LectureDetailSheet(
            lecture = lecture,
            repository = graph.lectures,
            onOpenWeb = onOpenUrl,
            onChanged = { graph.fetch { graph.lectures.refresh(silent = true) } },
            onDismiss = dismissActiveSheet,
        )
    }
    (activeSheetSelection as? NotifyDetailSelection.Activity)?.item?.let { activity ->
        com.muyao.wanzaihyperos.ui.cjh52.ActivityDetailSheet(
            activity = activity,
            repository = graph.campusActivities,
            onOpenWeb = onOpenUrl,
            onChanged = { graph.fetch { graph.campusActivities.refresh(silent = true) } },
            onDismiss = dismissActiveSheet,
        )
    }
    (activeSheetSelection as? NotifyDetailSelection.Labour)?.item?.let { labour ->
        com.muyao.wanzaihyperos.ui.cjh52.LabourDetailSheet(
            labour = labour,
            repository = graph.campusLabours,
            onOpenWeb = onOpenUrl,
            onChanged = { graph.fetch { graph.campusLabours.refresh(silent = true) } },
            onDismiss = dismissActiveSheet,
        )
    }
}

@Composable
private fun NotifyDualDetailPane(
    selection: NotifyDetailSelection?,
    broadcastDetail: ListState<com.muyao.wanzaihyperos.data.portal.PortalBroadcastDetail>,
    onOpenActionSheet: (NotifyDetailSelection) -> Unit,
    onOpenAccounts: () -> Unit,
    onRetryBroadcast: () -> Unit,
    onClearSelection: () -> Unit,
) {
    val c = MiuixTheme.colorScheme
    val selectedBroadcast = (selection as? NotifyDetailSelection.Broadcast)?.item
    val selectedNotice = (selection as? NotifyDetailSelection.Notice)?.item
    val selectedDirect = (selection as? NotifyDetailSelection.Direct)?.item
    val selectedLecture = (selection as? NotifyDetailSelection.LectureItem)?.item
    val selectedActivity = (selection as? NotifyDetailSelection.Activity)?.item
    val selectedLabour = (selection as? NotifyDetailSelection.Labour)?.item
    val contentInsets = com.muyao.wanzaihyperos.ui.design.LocalWanzaiContentInsets.current
    val topInset = com.muyao.wanzaihyperos.ui.design.liquid.iosHeaderInset() + 8.dp
    val bottomInset = pageBottomInsetDp(LocalNavBarVisible.current)
    val title: String? = selectedBroadcast?.title
        ?: selectedNotice?.title
        ?: selectedDirect?.title
        ?: selectedLecture?.title
        ?: selectedActivity?.name
        ?: selectedLabour?.name
    val subtitle: String? = selectedBroadcast?.sendTime
        ?: selectedNotice?.publisher
        ?: selectedDirect?.publishTime
        ?: selectedLecture?.startLocal
        ?: selectedActivity?.startTimeIso
        ?: selectedLabour?.address
    val body: String? = when {
        selectedBroadcast != null -> when (broadcastDetail) {
            is ListState.Content -> {
                val matched = broadcastDetail.items.firstOrNull { it.item.id == selectedBroadcast.id }
                if (matched != null) {
                    com.muyao.wanzaihyperos.data.portal.PortalBroadcastParser.plainText(matched.content)
                        .ifBlank { AppI18n.s(R.string.i18n_redesign_0010) }
                } else ""
            }
            is ListState.FirstLoad -> "正在加载公告正文…"
            is ListState.SessionExpired -> AppI18n.s(R.string.i18n_main_0269)
            is ListState.Failed -> broadcastDetail.error.userText
            else -> ""
        }
        selectedNotice != null -> selectedNotice.detail
        selectedDirect != null -> listOfNotNull(
            selectedDirect.collegeName.takeIf { it.isNotBlank() }?.let { "来源：$it" },
            selectedDirect.userName.takeIf { it.isNotBlank() }?.let { "发布人：$it" },
            selectedDirect.memo.takeIf { it.isNotBlank() },
        ).joinToString("\n\n")
        selectedLecture != null -> listOfNotNull(
            selectedLecture.speaker.takeIf { it.isNotBlank() }?.let { "主讲：$it" },
            selectedLecture.unit.takeIf { it.isNotBlank() }?.let { "主办：$it" },
            selectedLecture.address.takeIf { it.isNotBlank() }?.let { "地点：$it" },
            selectedLecture.startLocal.takeIf { it.isNotBlank() }?.let { "时间：$it" },
        ).joinToString("\n")
        selectedActivity != null -> listOfNotNull(
            selectedActivity.address.takeIf { it.isNotBlank() }?.let { "地点：$it" },
            selectedActivity.introduction.takeIf { it.isNotBlank() },
        ).joinToString("\n\n")
        selectedLabour != null -> listOfNotNull(
            selectedLabour.address.takeIf { it.isNotBlank() }?.let { "地点：$it" },
            selectedLabour.content.takeIf { it.isNotBlank() },
        ).joinToString("\n\n")
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = Dims.screenH + (contentInsets.secondary?.start ?: 0.dp),
                end = Dims.screenH + (contentInsets.secondary?.end ?: 0.dp),
                top = topInset,
                bottom = bottomInset,
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (title == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                androidx.compose.foundation.layout.Box(Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.layout.Box(Modifier.size(68.dp).clip(CircleShape).background(c.surface.copy(alpha = 0.72f)))
                    BodyMark(icon = MarkIcon.Message, tint = c.onSurfaceVariantSummary, modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text(AppI18n.s(R.string.i18n_main_0241), fontSize = Type.title, fontWeight = FontWeight.Medium, color = c.onSurface)
                Text(AppI18n.s(R.string.i18n_main_0262), fontSize = Type.summary, color = c.onSurfaceVariantSummary)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.surface.copy(alpha = 0.86f))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        fontSize = Type.title,
                        fontWeight = FontWeight.SemiBold,
                        color = c.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "关闭",
                        fontSize = Type.caption,
                        color = c.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onClearSelection)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(text = subtitle, fontSize = Type.caption, color = c.onSurfaceVariantSummary)
                }
                if (selectedBroadcast != null && broadcastDetail is ListState.SessionExpired) {
                    TextButton(AppI18n.s(R.string.i18n_main_0247), onClick = onOpenAccounts, modifier = Modifier.heightIn(min = 44.dp))
                }
                if (selectedBroadcast != null && broadcastDetail is ListState.Failed) {
                    TextButton(AppI18n.s(R.string.i18n_redesign_0008), onClick = onRetryBroadcast, modifier = Modifier.heightIn(min = 44.dp))
                }
                if (!body.isNullOrBlank()) {
                    SelectionContainer { Text(text = body, fontSize = Type.body, color = c.onSurface) }
                }
                if (selectedActivity != null) {
                    TextButton("报名 / 详情操作", onClick = { onOpenActionSheet(NotifyDetailSelection.Activity(selectedActivity)) }, modifier = Modifier.heightIn(min = 44.dp))
                }
                if (selectedLecture != null) {
                    TextButton("报名 / 讲座操作", onClick = { onOpenActionSheet(NotifyDetailSelection.LectureItem(selectedLecture)) }, modifier = Modifier.heightIn(min = 44.dp))
                }
                if (selectedLabour != null) {
                    TextButton("报名 / 劳动操作", onClick = { onOpenActionSheet(NotifyDetailSelection.Labour(selectedLabour)) }, modifier = Modifier.heightIn(min = 44.dp))
                }
            }
        }
    }
}


@Composable
private fun NotifyFilters(
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val items = listOf(2 to AppI18n.s(R.string.i18n_data_0068), 4 to AppI18n.s(R.string.i18n_net_0061), 1 to AppI18n.s(R.string.i18n_main_0237))
    val active = when (selected) { 0 -> 2; 3 -> 4; else -> selected }
    ScheduleNoticeSelector(
        items = items,
        selected = active,
        onSelected = onSelect,
        modifier = Modifier.fillMaxWidth(),
        itemContent = { id, _ ->
            NotifyFilterLabel(label = items.first { it.first == id }.second)
        },
    )
}

@Composable
private fun NotifyFilterLabel(label: String) {
    Text(text = label, color = androidx.compose.material3.LocalContentColor.current, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

private const val NOTICE_SOURCE_ALL = -1
private const val NOTICE_SOURCE_DAILY = 0
private const val NOTICE_SOURCE_LECTURE = 1
private const val NOTICE_SOURCE_ACTIVITY = 2
private const val NOTICE_SOURCE_LABOUR = 3
private const val NOTICE_SOURCE_DIRECT = 4

@Composable
private fun NoticeSourceChips(selected: Int, onSelect: (Int) -> Unit) {
    val colors = MiuixTheme.colorScheme
    val items = listOf(
        NOTICE_SOURCE_ALL to AppI18n.s(R.string.i18n_notify_src_all),
        NOTICE_SOURCE_DAILY to AppI18n.s(R.string.i18n_notify_src_daily),
        NOTICE_SOURCE_DIRECT to AppI18n.s(R.string.i18n_notify_src_direct),
        NOTICE_SOURCE_ACTIVITY to AppI18n.s(R.string.i18n_notify_src_activity),
        NOTICE_SOURCE_LECTURE to AppI18n.s(R.string.i18n_notify_src_lecture),
        NOTICE_SOURCE_LABOUR to AppI18n.s(R.string.i18n_notify_src_labour),
    )
    val rowState = androidx.compose.foundation.lazy.rememberLazyListState()
    val selectedIndex = items.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    LaunchedEffect(selectedIndex) { rowState.animateScrollToItem(selectedIndex) }
    Box(Modifier.fillMaxWidth()) {
    androidx.compose.foundation.lazy.LazyRow(
        state = rowState,
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (id, label) ->
            val active = selected == id
            item(key = "src-chip-$id") {
                Box(
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) colors.primary.copy(alpha = 0.16f) else colors.surface.copy(alpha = 0.62f))
                        .border(
                            width = 1.dp,
                            color = if (active) colors.primary.copy(alpha = 0.45f) else colors.dividerLine.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(999.dp),
                        )
                        .clickable(role = Role.Button) { onSelect(id) }
                        .padding(horizontal = 13.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = Type.summary,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) colors.primary else colors.onSurfaceVariantSummary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
    Box(
        Modifier.align(Alignment.CenterEnd).width(20.dp).height(38.dp)
            .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, colors.surface.copy(alpha = 0.78f))))
    )
    }
}

private sealed interface UnifiedFeedEntry {
    val key: String
    val sortMillis: Long
    data class Daily(val item: Cjh52Notice, override val sortMillis: Long) : UnifiedFeedEntry {
        override val key: String = "all-daily-${item.id}"
    }
    data class Direct(val item: DirectInfoItem, override val sortMillis: Long) : UnifiedFeedEntry {
        override val key: String = "all-direct-${item.id}"
    }
    data class Activity(val item: ActivityDetail, override val sortMillis: Long) : UnifiedFeedEntry {
        override val key: String = "all-activity-${item.id}"
    }
    data class LectureItem(val item: Lecture, override val sortMillis: Long) : UnifiedFeedEntry {
        override val key: String = "all-lecture-${item.id}"
    }
    data class Labour(val item: LabourDetail, override val sortMillis: Long) : UnifiedFeedEntry {
        override val key: String = "all-labour-${item.id}"
    }
}

private fun parseFeedTimeMillis(raw: String): Long {
    val clean = raw.trim().takeIf { it.isNotBlank() } ?: return 0L
    return runCatching { java.time.OffsetDateTime.parse(clean).toInstant().toEpochMilli() }
        .getOrElse {
            runCatching {
                val norm = clean.replace('T', ' ').take(16)
                val pattern = if (norm.length >= 16) "yyyy-MM-dd HH:mm" else "yyyy-MM-dd"
                if (pattern == "yyyy-MM-dd") {
                    java.time.LocalDate.parse(norm.take(10)).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                } else {
                    java.time.LocalDateTime.parse(norm, java.time.format.DateTimeFormatter.ofPattern(pattern))
                        .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
            }.getOrDefault(0L)
        }
}

@Composable
private fun PendingRow(
    title: String,
    subtitle: String,
    action: String,
    prominent: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scheduleNoticeClick(onClickLabel = action, onClick = onClick)
            .heightIn(min = 48.dp)
            // 板 `.action-row{padding:9px 0}` ⇒ 8dp；
            // 原来 8dp 上下 + 行内间距把整行撑到 53 CSS（板 45.8）。
            .padding(vertical = 6.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                // 板 `.action-row .dot{width:7px;box-shadow:0 0 0 3px var(--accent-soft)}`
                // × 0.886 ⇒ 6.2dp 的点外面再套一圈 2.7dp 的 accent-soft 光环。
                // 原来只画一颗 6dp 实心点，板上那颗是「被高亮过的一颗」—— 这圈光晕
                // 就是「要你处理」和「一条普通消息」的区别。
                .size(12.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.11f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(6.2.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                // 板 `.action-row .t{font-size:12px;font-weight:640}` × 0.886 ⇒ 10.6sp
                fontSize = 16.sp,
                fontWeight = Type.weightBody,
                color = colors.onBackground,
                // 板 `.action-row .t{white-space:nowrap;overflow:hidden;text-overflow:ellipsis}`
                // ⇒ **一行**。折成两行会把右边的按钮顶偏、行高逐行漂移（复评 2026-10-21）。
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.size(8.dp))
        ScheduleNoticeActionCue(text = action, prominent = prominent)
    }
}

@Composable
private fun SectionHeader(
    text: String,
    icon: MarkIcon = MarkIcon.Info,
    trailing: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 頂部 8 加上列表的 10，剛好是分區之間要的 18dp 呼吸；
            // 不用額外的占位 item，避免 key 與高度都要多管一份。
            .padding(top = Dims.sectionGap, start = 0.dp, end = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BodyMark(
            icon = icon,
            tint = MiuixTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 7.dp),
        )
        Text(
            text = text,
            fontSize = Type.body,
            fontWeight = Type.weightTitle,
            color = MiuixTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(
                text = trailing,
                fontSize = Type.caption,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

/**
 * 加載 / 空的共用說明。
 *
 * 以前這些狀態各包一張卡片，空頁面反而比有內容時更重；
 * 統一成一行低調文字，讓「沒有東西」安靜地待著。
 */
@Composable
private fun StatusHint(text: String) {
    Text(
        text = text,
        fontSize = Type.caption,
        lineHeight = Type.caption * 1.45f,
        color = if (rememberMotion().highContrast) MiuixTheme.colorScheme.onBackground else MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(horizontal = Dims.cardPadding, vertical = Dims.tight),
    )
}

/**
 * 日常通知的一行（CJH52 `find_all_for_reader`）。
 *
 * 这里没有未读态（CJH52 不给），
 * 时间来自 `publishedAt`，发布人来自 `publisher`。
 */
@Composable
private fun DirectNoticeRow(item: DirectInfoItem, sourceTag: String? = null, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val unreadColor = androidx.compose.ui.graphics.Color(0xFFC27803)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface.copy(alpha = 0.78f))
            .border(1.dp, if (!item.read) unreadColor.copy(alpha = 0.28f) else colors.dividerLine.copy(alpha = 0.6f), shape)
            .clickable(role = Role.Button, onClickLabel = AppI18n.s(R.string.i18n_redesign_0006), onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = item.title.ifBlank { AppI18n.s(R.string.i18n_ui_0021) },
                fontSize = Type.rowTitle,
                lineHeight = Type.lineRowTitle,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            sourceTag?.let { NoticeStatusPill(text = it, color = colors.onSurfaceVariantSummary) }
            if (!item.read) {
                NoticeStatusPill(text = AppI18n.s(R.string.i18n_notify_direct_unread), color = unreadColor)
            }
        }
        val meta = listOfNotNull(
            formatActivityShortTime(item.publishTime),
            item.collegeName.takeIf { it.isNotBlank() },
            item.noticeTypeName.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(meta, fontSize = Type.caption, color = colors.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DailyNoticeRow(notice: Cjh52Notice, sourceTag: String? = null, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val levelText = noticeLevelLabel(notice.level)
    val isImportant = levelText == "重要"
    val showLevel = levelText.isNotBlank() && levelText != "普通"
    val levelColor = if (isImportant) androidx.compose.ui.graphics.Color(0xFFC27803) else colors.primary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface.copy(alpha = 0.78f))
            .border(1.dp, if (isImportant) levelColor.copy(alpha = 0.28f) else colors.dividerLine.copy(alpha = 0.6f), shape)
            .clickable(role = Role.Button, onClickLabel = AppI18n.s(R.string.i18n_redesign_0006), onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = notice.title.ifBlank { AppI18n.s(R.string.i18n_ui_0021) },
                fontSize = Type.rowTitle,
                lineHeight = Type.lineRowTitle,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            sourceTag?.let { NoticeStatusPill(text = it, color = colors.onSurfaceVariantSummary) }
            if (showLevel) {
                NoticeStatusPill(text = levelText, color = levelColor)
            }
        }
        if (notice.detail.isNotBlank()) {
            Text(
                text = notice.detail,
                fontSize = Type.secondary,
                lineHeight = Type.secondary * 1.4f,
                color = colors.onSurfaceVariantSummary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val meta = listOfNotNull(
            formatNoticeMillis(notice.publishedAt ?: notice.createdAt),
            notice.publisher.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = meta,
                fontSize = Type.caption,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text("›", fontSize = 16.sp, color = colors.onSurfaceVariantSummary.copy(alpha = 0.7f))
        }
    }
}

/**
 * 爱讲座的一行（CJH52 `find_lectures`）。
 *
 * 点击打开原生详情与报名弹窗，原站入口保留在详情弹窗内。
 */
@Composable
private fun LectureNoticeRow(lecture: Lecture, sourceTag: String? = null, modifier: Modifier = Modifier, onOpenUrl: (String) -> Unit = {}, onOpenDetail: () -> Unit = {}) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val pillColor = when {
        lecture.canRegister -> colors.primary
        lecture.registering -> androidx.compose.ui.graphics.Color(0xFFC27803)
        else -> colors.onSurfaceVariantSummary
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface.copy(alpha = 0.78f))
            .border(1.dp, if (lecture.canRegister) colors.primary.copy(alpha = 0.22f) else colors.dividerLine.copy(alpha = 0.6f), shape)
            .then(if (lecture.id.isNotBlank()) Modifier.clickable(role = Role.Button, onClickLabel = AppI18n.s(R.string.i18n_redesign_0006)) {
                onOpenDetail()
            } else Modifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = lecture.title.ifBlank { AppI18n.s(R.string.i18n_ui_0021) },
                fontSize = Type.rowTitle,
                lineHeight = Type.lineRowTitle,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            sourceTag?.let { NoticeStatusPill(text = it, color = colors.onSurfaceVariantSummary) }
            NoticeStatusPill(text = lecture.statusLabel, color = pillColor)
        }
        val meta = listOfNotNull(
            lecture.startLocal.takeIf { it.isNotBlank() },
            lecture.address.takeIf { it.isNotBlank() },
            lecture.speaker.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                fontSize = Type.secondary,
                color = colors.onSurfaceVariantSummary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val extra = listOfNotNull(
            lecture.capacityLabel.takeIf { it.isNotBlank() },
            lecture.deadlineLocal.takeIf { it.isNotBlank() }?.let { AppI18n.f(R.string.i18n_cjh_0057, it) },
        ).joinToString(" · ")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = extra,
                fontSize = Type.caption,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text("›", fontSize = 16.sp, color = colors.onSurfaceVariantSummary.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun ActivityNoticeRow(activity: ActivityDetail, sourceTag: String? = null, modifier: Modifier = Modifier, onOpenDetail: () -> Unit = {}) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val ended = activity.state == "ended" || activity.state == "cancelled"
    val deadlineMs = parseFeedTimeMillis(activity.registrationDeadlineIso)
    val pastDeadline = !ended && deadlineMs in 1 until System.currentTimeMillis()
    val needsForm = !ended && !pastDeadline && !activity.formGroupId.isNullOrBlank()
    val statusText = when {
        ended -> "已结束"
        pastDeadline -> AppI18n.s(R.string.i18n_notify_deadline_passed)
        needsForm -> "需填表"
        else -> "可报名"
    }
    val pillColor = when {
        ended || pastDeadline -> colors.onSurfaceVariantSummary
        needsForm -> androidx.compose.ui.graphics.Color(0xFFC27803)
        else -> colors.primary
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface.copy(alpha = 0.78f))
            .border(1.dp, if (!ended && !pastDeadline) pillColor.copy(alpha = 0.22f) else colors.dividerLine.copy(alpha = 0.6f), shape)
            .clickable(role = Role.Button, onClickLabel = AppI18n.s(R.string.i18n_redesign_0006), onClick = onOpenDetail)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = activity.name.ifBlank { AppI18n.s(R.string.i18n_ui_0021) },
                fontSize = Type.rowTitle,
                lineHeight = Type.lineRowTitle,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            sourceTag?.let { NoticeStatusPill(text = it, color = colors.onSurfaceVariantSummary) }
            NoticeStatusPill(text = statusText, color = pillColor)
        }
        val meta = listOfNotNull(
            formatActivityShortTime(activity.startTimeIso),
            activity.address.takeIf { it.isNotBlank() },
            activity.type.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                fontSize = Type.secondary,
                color = colors.onSurfaceVariantSummary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val registeredText = activity.registeredCount?.toString() ?: "—"
        val capacityText = when {
            activity.unlimitedRegistration -> "不限（已报 $registeredText 人）"
            activity.registrationNumber == null || activity.registrationNumber <= 0 -> "— / —"
            else -> "$registeredText / ${activity.registrationNumber}"
        }
        val extra = listOfNotNull(
            capacityText,
            formatActivityShortTime(activity.registrationDeadlineIso)?.let { AppI18n.f(R.string.i18n_cjh_0057, it) },
        ).joinToString(" · ")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = extra,
                fontSize = Type.caption,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text("›", fontSize = 16.sp, color = colors.onSurfaceVariantSummary.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun LabourNoticeRow(labour: LabourDetail, sourceTag: String? = null, modifier: Modifier = Modifier, onOpenDetail: () -> Unit = {}) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val ended = labour.state == "ended" || labour.state == "cancelled"
    val pastDeadline = !ended && (labour.deadlineMillis?.let { it in 1 until System.currentTimeMillis() } == true)
    val statusText = when {
        ended -> "已结束"
        pastDeadline -> AppI18n.s(R.string.i18n_notify_deadline_passed)
        else -> "可报名"
    }
    val pillColor = if (ended || pastDeadline) colors.onSurfaceVariantSummary else colors.primary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface.copy(alpha = 0.78f))
            .border(1.dp, if (!ended && !pastDeadline) pillColor.copy(alpha = 0.22f) else colors.dividerLine.copy(alpha = 0.6f), shape)
            .clickable(role = Role.Button, onClickLabel = AppI18n.s(R.string.i18n_redesign_0006), onClick = onOpenDetail)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = labour.name.ifBlank { AppI18n.s(R.string.i18n_ui_0021) },
                fontSize = Type.rowTitle,
                lineHeight = Type.lineRowTitle,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            sourceTag?.let { NoticeStatusPill(text = it, color = colors.onSurfaceVariantSummary) }
            NoticeStatusPill(text = statusText, color = pillColor)
        }
        val meta = listOfNotNull(
            formatNoticeMillis(labour.startMillis),
            labour.address.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                fontSize = Type.secondary,
                color = colors.onSurfaceVariantSummary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val extra = listOfNotNull(
            "${labour.registeredCount?.toString() ?: "—"} / ${labour.capacity?.toString() ?: "—"}",
            formatNoticeMillis(labour.deadlineMillis)?.let { AppI18n.f(R.string.i18n_cjh_0057, it) },
        ).joinToString(" · ")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = extra,
                fontSize = Type.caption,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text("›", fontSize = 16.sp, color = colors.onSurfaceVariantSummary.copy(alpha = 0.7f))
        }
    }
}

private fun formatActivityShortTime(iso: String): String? {
    val clean = iso.trim()
        .replace('T', ' ')
        .replace(Regex("\\.000(?:\\+08:00|Z)$"), "")
        .replace(Regex("(?:\\+08:00|Z)$"), "")
        .takeIf { it.isNotBlank() } ?: return null
    val datePart = boardShortDate(clean)
    val timePart = clean.substringAfter(' ', missingDelimiterValue = "").take(5)
    return if (timePart.isNotBlank() && timePart != datePart) "$datePart $timePart" else datePart
}

@Composable
private fun NoticeStatusPill(text: String, color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.13f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            fontSize = Type.caption,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun DailyNoticeSheet(notice: Cjh52Notice, onDismiss: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val levelText = noticeLevelLabel(notice.level)
    val isImportant = levelText == "重要"
    val showLevel = levelText.isNotBlank() && levelText != "普通"
    val levelColor = if (isImportant) androidx.compose.ui.graphics.Color(0xFFC27803) else colors.primary
    val timeText = formatNoticeMillis(notice.publishedAt ?: notice.createdAt).orEmpty()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.88f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(colors.surface).padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = notice.title.ifBlank { AppI18n.s(R.string.i18n_ui_0021) },
                        fontSize = Type.title,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (showLevel) NoticeStatusPill(text = levelText, color = levelColor)
                }
                if (timeText.isNotBlank() || notice.publisher.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (timeText.isNotBlank()) NoticeMetaRow("发布时间", timeText)
                        if (notice.publisher.isNotBlank()) NoticeMetaRow("发布单位", notice.publisher)
                    }
                }
                ThinDivider()
                SelectionContainer(Modifier.weight(1f, fill = false)) {
                    Text(
                        text = notice.detail.ifBlank { AppI18n.s(R.string.i18n_main_0261) },
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        fontSize = Type.body,
                        lineHeight = Type.body * 1.5f,
                        color = colors.onSurface,
                    )
                }
                TextButton(
                    AppI18n.s(R.string.action_close),
                    onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                )
            }
        }
    }
}

private fun noticeLevelLabel(raw: String): String = when (raw.trim().lowercase()) {
    "school" -> "校级"
    "college" -> "院级"
    "class", "clazz" -> "行政班"
    "course" -> "教学班"
    "personal" -> "个人"
    "important" -> "重要"
    "normal" -> "普通"
    else -> raw.trim()
}

@Composable
private fun NoticeMetaRow(label: String, value: String) {
    val colors = MiuixTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(label, fontSize = Type.summary, color = colors.onSurfaceVariantSummary, modifier = Modifier.width(68.dp))
        Text(value, fontSize = Type.body, color = colors.onSurface, modifier = Modifier.weight(1f))
    }
}

/**
 * CJH52 的时间戳 → 与通知行一致的短日期。
 *
 * 复用 [boardShortDate] 的"同一年只写 月/日"口径，但输入是毫秒数，
 * 所以先按本地时区格式化成 `yyyy-MM-dd HH:mm` 再交给它。
 */
private fun formatNoticeMillis(millis: Long?): String? {
    if (millis == null || millis <= 0L) return null
    val formatted = runCatching {
        java.time.Instant.ofEpochMilli(millis)
            .atZone(java.time.ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    }.getOrNull() ?: return null
    return boardShortDate(formatted)
}

/**
 * 失敗說明。
 *
 * 錯誤不能藏：標題保留 error 色，下面照舊給 `userText` 的具體原因。
 */
@Composable
private fun StatusError(
    title: String,
    detail: String,
    action: String,
    onAction: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(Modifier.padding(horizontal = Dims.cardPadding, vertical = Dims.tight)) {
        Text(text = title, fontSize = Type.body, lineHeight = Type.body * 1.4f, color = if (rememberMotion().highContrast) colors.onBackground else colors.error)
        if (detail.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(text = detail, fontSize = Type.caption, lineHeight = Type.caption * 1.45f, color = if (rememberMotion().highContrast) colors.onBackground else colors.onSurfaceVariantSummary)
        }
        TextButton(action, onClick = onAction, modifier = Modifier.heightIn(min = 48.dp))
    }
}

@Composable
private fun ListFreshness(meta: ListMeta, onRetry: () -> Unit) {
    val error = meta.lastRefreshError ?: return
    Column(Modifier.fillMaxWidth()) {
        // 更新时间与手动刷新按钮已移除，刷新状态统一由顶栏小球驱动（双击小球或下拉刷新）。
        StatusError(AppI18n.s(R.string.i18n_main_0280), error.userText, AppI18n.s(R.string.i18n_main_0281), onRetry)
    }
}

/** 板 `.group-head{i,gname,gn,line}` × 0.886 ⇒ 点 5.3dp、名 9sp/700、数 8sp、线 0.3dp。 */
/**
 * 「加载更多」一行。
 *
 * 只在这一组还有下一页时出现（ListMeta.hasMore）；
 * 取的时候显示「正在加载…」，而不是把按钮留在原地让人连点两次。
 */
@Composable
private fun MoreRow(loading: Boolean, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            Text(
                text = AppI18n.s(R.string.state_loading),
                fontSize = Type.caption,
                color = colors.onSurfaceVariantSummary,
            )
        } else {
            TextButton(
                text = AppI18n.s(R.string.i18n_ui_0026),
                onClick = onClick,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
private fun GroupHead(
    name: String,
    /**
     * 已加载条数。**可以不知道**（`null`）：来源还没回来时写「—」而不是 0 ——
     * 把「不知道」印成「0 条」是这条流水线反复犯过的错（见 UnknownCountGuardTest）。
     */
    count: Int?,
    note: String = "",
    trailing: (@Composable () -> Unit)? = null,
    prominent: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(top = if (prominent) 16.dp else 8.dp, bottom = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!prominent) {
                Box(Modifier.size(5.3.dp).clip(CircleShape).background(colors.onSurfaceVariantSummary.copy(alpha = 0.55f)))
            }
            Text(
                text = name,
                fontSize = if (prominent) Type.body else Type.caption,
                fontWeight = if (prominent) FontWeight.SemiBold else Type.weightTitle,
                letterSpacing = 0.02.em,
                color = if (prominent) colors.onBackground else colors.onSurfaceVariantSummary,
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = if (note.isNotBlank()) note else count?.let { AppI18n.f(R.string.i18n_main_0268, it) } ?: AppI18n.s(R.string.i18n_main_0266),
            fontSize = Type.caption,
            color = colors.onSurfaceVariantSummary,
            style = TextStyle(fontFeatureSettings = Type.tabular),
            modifier = Modifier.padding(top = 4.dp),
        )
        trailing?.let { action ->
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { action() }
        }
        ThinDivider()
    }
}

@Composable
private fun NewsRow(n: PortalNewsItem, onOpenUrl: (String) -> Unit) {
    val colors = MiuixTheme.colorScheme
    val openUrl = n.openUrl?.takeIf { it.isNotBlank() }
    val shape = RoundedCornerShape(20.dp)
    Row(Modifier.fillMaxWidth()
        .clip(shape)
        .background(colors.surface.copy(alpha = 0.72f))
        .border(1.dp, colors.dividerLine.copy(alpha = 0.6f), shape)
        .then(if (openUrl == null) Modifier else Modifier.scheduleNoticeClick(onClickLabel = AppI18n.s(R.string.i18n_main_0283)) { onOpenUrl(openUrl) })
        .heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(n.title.ifBlank { AppI18n.s(R.string.i18n_ui_0021) }, fontSize = 16.sp, lineHeight = 23.sp,
                color = colors.onBackground, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (n.createdDate.isNotBlank()) Text(boardShortDate(n.createdDate), fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary)
        }
        if (openUrl != null) Text("›", fontSize = 20.sp, color = colors.onSurfaceVariantSummary)
    }
}

/**
 * 板上的时间列只放**短式**：`.mrow .when` 是「10:05 / 昨天 / 10/20」，不是完整日期时间。
 * 门户给的是「2026-10-21 18:00:00」这种全串，96dp 里放不下（真机上会被截成
 * 「2026-10-21 18:…」）。**只裁格式，不编内容**：今年的写成 MM/DD，
 * 往年的保留年份，解析不出来就原样给回（宁可长一点也不瞎猜）。
 */
internal fun boardShortDate(raw: String): String {
    val date = raw.trim().substringBefore(' ')
    val parts = date.split('-', '.')
    if (parts.size != 3) return raw.trim()
    val year = parts[0].toIntOrNull() ?: return date
    val month = parts[1].toIntOrNull() ?: return date
    val day = parts[2].toIntOrNull() ?: return date
    return if (year == java.time.LocalDate.now().year) "$month/$day" else date
}

/** 分組卡內的分隔線：0.5dp 是髮絲線，1dp 會把列表畫成表格。 */
@Composable
private fun ThinDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(MiuixTheme.colorScheme.dividerLine),
    )
}
