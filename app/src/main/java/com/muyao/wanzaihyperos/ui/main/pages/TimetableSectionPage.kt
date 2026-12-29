package com.muyao.wanzaihyperos.ui.main.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.muyao.wanzaihyperos.ui.home.collectAsVisibleStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import com.muyao.wanzaihyperos.ui.design.liquid.rememberPageChromePilot
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.border
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.muyao.wanzaihyperos.R
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.muyao.wanzaihyperos.nav.HomeMorphState
import com.muyao.wanzaihyperos.nav.homeMorphSource
import com.muyao.wanzaihyperos.app.AppGraph
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.data.schedule.PeriodClock
import com.muyao.wanzaihyperos.data.schedule.JwVerdict
import com.muyao.wanzaihyperos.data.tronclass.TronScheduleSlot
import com.muyao.wanzaihyperos.data.schedule.jwVerdictOf
import com.muyao.wanzaihyperos.data.schedule.pickSlots
import com.muyao.wanzaihyperos.net.isCredentialRejected
import com.muyao.wanzaihyperos.ui.AppUiState
import com.muyao.wanzaihyperos.ui.design.AppCard
import com.muyao.wanzaihyperos.ui.design.Chip
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.PeriodTimeEditor
import com.muyao.wanzaihyperos.ui.design.Tone
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.springPress
import com.muyao.wanzaihyperos.ui.design.retrievalGlow
import com.muyao.wanzaihyperos.ui.design.liquid.LargeTitle
import com.muyao.wanzaihyperos.ui.design.liquid.LocalLargeTitle
import com.muyao.wanzaihyperos.ui.design.liquid.LocalNavBarVisible
import com.muyao.wanzaihyperos.ui.design.liquid.LocalPageActive
import com.muyao.wanzaihyperos.ui.design.liquid.LocalPageChrome
import com.muyao.wanzaihyperos.ui.design.liquid.iosHeaderInset
import com.muyao.wanzaihyperos.ui.design.liquid.pageBottomInsetDp
import com.muyao.wanzaihyperos.ui.design.liquid.statusBarTopPadding
import top.yukonga.miuix.kmp.basic.Text
import com.muyao.wanzaihyperos.ui.components.WanzaiOverlayDialog as OverlayDialog
import com.muyao.wanzaihyperos.ui.components.WanzaiPaperPrimaryButton
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import io.github.neoruaa.glasmio.core.GlasmioTheme
import java.time.LocalDate
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * **課程表板塊**：完整一週 + 可切週 + **兩種排版可切換**。
 *
 * ## 資料來源（真實 API，不是猜的）
 *
 * 教务系统 `AppGraph.jwTimetable` 是唯一课表来源。
 *
 * 所以「切週」**不需要重新請求** —— 資料本來就含整學期。
 * 這一點很重要：切週若每次都打介面，滾一下就會撞限流。
 *
 * ## 為什麼用不透明卡而不是玻璃卡
 *
 * 規範 §14 的性能預算：「同屏實時折射的面積要預算；長列表裡的玻璃一律降級」。
 * 課表是密集格子，全開玻璃會很燙很卡。所以**只有頂部週切換條是玻璃**。
 *
 * ## 兩種排版（業主 2026-10-18 點名要 WakeUp 那一類）
 *
 * - **網格**：左一列節次 + 七（或五）列星期，課程塊按 `periodStart..periodEnd`
 *   **豎向合併**、左緣色脊按 `courseId` 從十枚手選色裡輪轉（見 [CourseChip] 的配色段）。
 *   版式照 WakeUp / [Sleepy](https://github.com/lingion/sleepy) 那一類**自己寫**
 *   —— Sleepy 是 GPL-3.0，**一行代碼都不搬**，只参照它的版面結構。
 * - **列表**：按天分段的**時間線**（左邊節次、右邊課名/老師/教室，趕時間時看得更快）。
 *
 * ⚠️ 節次**不顯示幾點幾分**：學校沒有「節次→時間」表（見 `TronScheduleSlot` 檔頭），
 * 猜一個時間就是編造。WakeUp 那個版式裡的時分列，我們只能放「第 N 節」。
 *
 * ⚠️ 選了哪種排畫存在 [AppUiState]（進程內），**沒有落盤** ——
 * 這個工程的界面偏好目前一律如此（`themeMode` 也没落盘），要落盘应该单开一张卡统一做，
 * 不要在这一页偷偷加第一个 SharedPreferences。
 */
@Composable
fun TimetableSectionPage(
    graph: AppGraph,
    uiState: AppUiState,
    /** 「去教务系统」那一頁（要在那裡輸一次帳號密碼，課表才爬得動）。 */
    onOpenJw: () -> Unit = {},
    /** 頁尾「學在城院 · 本週 / 全部」：進原生 TronClass（我的課 + 待交作業）。 */
    onOpenTron: () -> Unit = {},
    modifier: Modifier = Modifier,
    morphState: HomeMorphState? = null,
) {
    val windowLayout = com.muyao.wanzaihyperos.ui.design.LocalWanzaiWindowLayout.current
    val contentInsets = com.muyao.wanzaihyperos.ui.design.LocalWanzaiContentInsets.current
    val colors = MiuixTheme.colorScheme
    val jwState by graph.jwTimetable.state.collectAsVisibleStateWithLifecycle()

    val today = LocalDate.now()
    val todayEpochDay = today.toEpochDay()
    val mondayEpochDay = com.muyao.wanzaihyperos.data.schedule.SchoolCalendar.mondayEpochDayOf(today)
    var showWeekCalibration by remember { mutableStateOf(false) }
    var demoWeekOverride by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Int?>(null) }

    // 优先级：手动校准 > 学在城院同步锚点 > 已核验校历参考 > null（演示模式默认内置第 14 周，支持会话内临时校准不写盘）。
    val baseWeek = if (graph.isDemo) {
        demoWeekOverride ?: com.muyao.wanzaihyperos.data.demo.DemoCampusData.DEMO_CURRENT_WEEK
    } else {
        UiPrefs.weekFromAnchor(todayEpochDay)
            ?: com.muyao.wanzaihyperos.data.schedule.SchoolCalendar.estimateWeek(today)
    }
    val jwResult = (jwState as? ListState.Content)?.items?.firstOrNull()
    val termLabel = jwResult?.termLabel.orEmpty()
    var weekOffset by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    /** 日程模式下看的是哪一天（1=周一…7=周日）。默认今天。 */
    // ★ 2026-10-31：初值**不再夹进 1..5**。以前夹的理由是「周条只到周五，6/7 进来无高亮」，
    //   代价是周六周日打开课表看到的是**周五的课表**：左边写着「周五」，而右边那颗
    //   「今天」药丸按下去切的却是周六 —— 字和事对不上。
    //   空的一天也是一条信息（见 `WeekLayout.columns`：「週三沒課」不能因為沒課就消失），
    //   周六就该说「周六没有课。」。周条的高亮另治（见 `WeekDateStrip` 里 `isSelected`）。
    var selectedDay by androidx.compose.runtime.saveable.rememberSaveable {
        mutableIntStateOf(LocalDate.now().dayOfWeek.value)
    }
    var picked by remember { mutableStateOf<TronScheduleSlot?>(null) }
    // 2026-10-28 业主「我想要那种点击放大的动画」：详情不再插进列表，而是从**被点那一格**
    // 长到页面中央。所以点的时候要把那一格的位置记下来（root 坐标），并减掉页面自身原点。
    var pickedAnchor by remember { mutableStateOf<Rect?>(null) }
    /** 正在播退场动画。播完（onClosed）才真正把 picked 清掉，否则整层会一帧消失。 */
    var zoomClosing by remember { mutableStateOf(false) }
    var pageOrigin by remember { mutableStateOf(Offset.Zero) }
    /** 整周板正文顶端在 root 里的 y（量出来的，用来把板子压进一屏）。 */
    var boardTopPx by remember { mutableStateOf(0f) }
    /** 这一页的真实高度（root 像素）；0 = 还没量到。 */
    var pageHeightPx by remember { mutableStateOf(0f) }
    /** 「節次時間」就地编辑（填完课表上每块课立刻显示几点到几点）。 */
    var showClockEditor by remember { mutableStateOf(false) }

    // ---- 頂部一週點陣的資料 ------------------------------------------------
    //
    // 點陣畫在週切換條旁邊，而「目標週 / 用哪一份資料」的推導在下面的內容分支裡。
    // 這裡用的是**同一份 state、同一個 WeekLayout.forWeek**，不重新請求、不改狀態機。
    // 刻意不呼叫 UiPrefs.noteWeek：它會把週錨點寫盤，而點陣在載入態也會畫，
    // 一條只讀的裝飾條不該去改持久化狀態。
    val pageActive = com.muyao.wanzaihyperos.ui.design.liquid.LocalPageActive.current
    val entryOwner = com.muyao.wanzaihyperos.ui.main.LocalPageEntryOwner.current
    val jwWillFetch = remember(entryOwner) { androidx.compose.runtime.mutableStateOf(false) }
    val jwCrawling by graph.jwTimetable.isCrawling
    val jwSlots = jwResult?.slots.orEmpty()
    val jwVerdict = jwVerdictOf(jwState, jwCrawling || jwWillFetch.value, jwSlots.isNotEmpty())
    val stripAllSlots = pickSlots(jwSlots, jwVerdict).slots
    val stripTargetWeek = baseWeek?.plus(weekOffset)
    // 週次不知道時 forWeek 會原樣回傳全學期 —— 那點會按「整學期」亮，不是「這週」。
    // 所以不知道週次就一個點都不畫（空清單），也不編一個週次出來。
    val stripSlots = if (stripTargetWeek == null) {
        emptyList()
    } else {
        com.muyao.wanzaihyperos.data.schedule.WeekLayout.forWeek(stripAllSlots, stripTargetWeek)
    }

    var jwCredRev by remember { mutableStateOf(graph.jwSession.credentialRevision()) }
    androidx.compose.runtime.DisposableEffect(graph.jwSession) {
        val listener = { jwCredRev = graph.jwSession.credentialRevision() }
        graph.jwSession.addListener(listener)
        onDispose { graph.jwSession.removeListener(listener) }
    }
    LaunchedEffect(pageActive, entryOwner, jwCredRev) {
        if (!pageActive) return@LaunchedEffect
        do {
            if (com.muyao.wanzaihyperos.data.schedule.shouldRefreshTimetable(graph.jwTimetable.state.value, System.currentTimeMillis())) {
                jwWillFetch.value = true
                graph.fetch {
                    try { graph.jwTimetable.refresh() }
                    finally { jwWillFetch.value = false }
                }.also { job -> job.invokeOnCompletion { jwWillFetch.value = false } }.join()
            }
            kotlinx.coroutines.delay(15 * 60 * 1000L)
        } while (true)
    }
    LaunchedEffect(pageActive, entryOwner, graph) {
        if (pageActive) {
            graph.fetch { runCatching { graph.syncTeachingWeekAnchor(force = false) } }
        }
    }

    // ── 顶栏试点接线（T53）────────────────────────────────────────────
    //
    // 大标题不再由本页自己画，而是照参考那份 `ui/screen/Page.kt`：
    // **标题是列表的第 0 项**，跟着内容一起滚；滚到顶就由 `IosTopBar` 接手小标题。
    // 折叠度 = 标题被滚出去的比例，只用 `firstVisibleItem` 的信息，
    // 不接嵌套滚动 —— 参考原话，也是它不会和底栏抢手势的原因。
    // 頂欄接線抽到 `rememberPageChromePilot()`（T53 的試點代碼）——
    // 現在有五個板塊要接，抄五遍遲早分叉。
    val pilot = rememberPageChromePilot()
    val largeTitle = LocalLargeTitle.current
    val barVisible = LocalNavBarVisible.current
    val listState = pilot.listState
    // ★ 第 9 轮审计必修 4：滚动状态报给玻璃层（滚动期降采样）。见 `PageChrome.scrolling`。
    androidx.compose.runtime.SideEffect { pilot.onScroll(listState.isScrollInProgress) }

    // ★ 2026-11-07：这一页**不再挂小球**。
    //
    // 业主 2026-10-25 说过「每个页面最好都设计一套」，于是五页标题左边各挂一只球。
    // 但 v2.1 稿的课表页第 1 行只有三件东西（`第 N 周` / `‹` / `回到今天` / `›`），
    // 「第」字起笔就在页边距上 —— 前面塞一只 36dp 的球会把整行右移 40dp，
    // 与 `screens/timetable.png` 对不上。用户 2026-11-07 的口径是「其余页面一比一复刻」，
    // 这一页的数据密度也最高，球在这里只是噪音。
    // `AiBallStates.ofTimetable` 本身没删（纯函数，`AiBallStatesTest` 仍在验它），
    // 哪天课表页要回一只球，接回去是一行的事。

    Box(
        modifier = Modifier
            .fillMaxSize()
            // 放大的起點要用「格子在 root 裡的座標」減掉「頁面在 root 裡的原點」，
            // 這樣不管主殼把這一頁放在哪（狀態欄下方、有無側欄）算出來的落點都對。
            .onGloballyPositioned {
                pageOrigin = it.boundsInRoot().topLeft
                pageHeightPx = it.size.height.toFloat()
            },
    ) {
    // ── 教務課表要的「看不見的登入器」────────────────────────────────────
    //
    // ★ 為什麼必須放在這裡（而不是只在「教务系统」那一頁才有）：
    //   教務的登入**只能靠 WebView 走它自己的表單**（`docs/B18-WALKTHROUGH.md` §4），
    //   而爬課表的是**這一頁**。沒有這個 1dp 的 WebView，
    //   `JwEngine.awaitAttached()` 等 5 秒就會回「页面还没准备好」——
    //   那一句話我在真機上還沒跑就已經從程式碼裡看見了。
    //
    val pageVisible = com.muyao.wanzaihyperos.ui.main.LocalPageVisible.current
    var jwHostRequested by remember { mutableStateOf(false) }
    LaunchedEffect(pageVisible) {
        if (pageVisible) jwHostRequested = true
    }
    // Pager 预取不创建 WebView；首次可见后保留宿主，避免覆盖层或离场取消教务请求。
    if (jwHostRequested) {
        JwHiddenEngine(graph.jwEngine, visible = pageVisible)
    }

    val timetableEndInset = if (windowLayout.navigation == com.muyao.wanzaihyperos.ui.design.NavigationPlacement.FLOATING_END) {
        windowLayout.railWidthDp + 14.dp
    } else {
        contentInsets.primary.end
    }
    val dualPaneReady = windowLayout.isDualPane && jwState is ListState.Content && stripTargetWeek != null && stripSlots.isNotEmpty()
    val secondaryListState = androidx.compose.foundation.lazy.rememberLazyListState()
    if (dualPaneReady) {
        val targetWeek = stripTargetWeek!!
        val slots = stripSlots
        val columns = com.muyao.wanzaihyperos.data.schedule.WeekLayout.columns(slots)
        val courseCount = com.muyao.wanzaihyperos.data.schedule.WeekLayout.courseCount(slots)
        val periodCount = slots.sumOf { (it.periodEnd - it.periodStart + 1).coerceAtLeast(1) }
        val source = com.muyao.wanzaihyperos.data.tronclass.ScheduleSource.JIAOWU
        val today = LocalDate.now()
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong()).plusWeeks(weekOffset.toLong())
        val selectedDate = monday.plusDays((selectedDay - 1).toLong())
        val daySlots = slots.filter { it.dayOfWeek == selectedDay }.sortedBy { it.periodStart }
        val dayCourses = daySlots.map { if (it.courseId != 0) "id:${it.courseId}" else "name:${it.courseName}" }.distinct().size
        val isToday = weekOffset == 0 && selectedDay == today.dayOfWeek.value
        com.muyao.wanzaihyperos.ui.design.AdaptiveTwoPane(
            modifier = Modifier.fillMaxSize(),
            layout = windowLayout,
            primary = {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Dims.screenH + contentInsets.primary.start,
                        end = Dims.screenH + contentInsets.primary.end,
                        bottom = pageBottomInsetDp(barVisible) + 12.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Dims.cardGap),
                ) {
                    item(key = "dual-header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { if (it.height > 0) pilot.titleHeightPx = it.height.toFloat() }
                                .padding(top = statusBarTopPadding() + 4.dp, bottom = 6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = AppI18n.f(R.string.i18n_data_sched_0018, targetWeek),
                                    style = TextStyle(fontFeatureSettings = Type.tabular),
                                    fontSize = Type.body,
                                    fontWeight = Type.weightTitle,
                                    letterSpacing = (-0.02).em,
                                    color = colors.onBackground,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .scheduleNoticeClick(onClickLabel = AppI18n.s(R.string.i18n_main_0380)) {
                                            showWeekCalibration = true
                                        }
                                        .padding(vertical = 8.dp),
                                )
                                WeekNavButton("‹", desc = AppI18n.s(R.string.i18n_main_0381), backwards = true) { weekOffset -= 1 }
                                Text(
                                    text = AppI18n.s(R.string.i18n_main_0382),
                                    fontSize = Type.caption,
                                    fontWeight = Type.weightBody,
                                    color = colors.primary,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .scheduleNoticeClick(onClickLabel = AppI18n.s(R.string.i18n_main_0382)) {
                                            weekOffset = 0
                                            selectedDay = LocalDate.now().dayOfWeek.value
                                        }
                                        .padding(horizontal = 10.dp, vertical = 12.dp),
                                )
                                WeekNavButton("›", desc = AppI18n.s(R.string.i18n_main_0383)) { weekOffset += 1 }
                            }
                            com.muyao.wanzaihyperos.ui.design.InlineRefreshToast()
                        }
                    }
                    item(key = "dual-week-strip") {
                        WeekDateStrip(
                            monday = monday,
                            selected = selectedDay,
                            today = if (weekOffset == 0) today.dayOfWeek.value else 0,
                            dotsFor = { day -> slots.count { it.dayOfWeek == day }.coerceAtMost(3) },
                            onSelect = { day -> selectedDay = day },
                        )
                    }
                    item(key = "dual-day-heading") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = DAY_WEEK[selectedDay - 1],
                                fontSize = Type.title,
                                fontWeight = Type.weightTitle,
                                color = colors.onBackground,
                            )
                            Text(
                                text = buildString {
                                    append(AppI18n.f(R.string.i18n_main_0169, selectedDate.monthValue, selectedDate.dayOfMonth))
                                    if (daySlots.isNotEmpty()) append(AppI18n.f(R.string.i18n_main_0387, dayCourses))
                                },
                                style = TextStyle(fontFeatureSettings = Type.tabular),
                                fontSize = Type.caption,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                    item(key = "dual-day-agenda") {
                        if (daySlots.isEmpty()) {
                            TimetableEmpty(AppI18n.f(R.string.i18n_main_0398, DAY_WEEK[selectedDay - 1]))
                        } else {
                            Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                daySlots.forEachIndexed { idx, slot ->
                                    if (idx > 0) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(colors.onBackground.copy(alpha = 0.07f)),
                                        )
                                    }
                                    CourseCell(
                                        slot = slot,
                                        isToday = isToday,
                                        onOpen = { s, r ->
                                            picked = s
                                            pickedAnchor = r
                                        },
                                    )
                                }
                            }
                        }
                    }
                    item(key = "dual-footer") {
                        Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = termLabel,
                                style = TextStyle(fontFeatureSettings = Type.tabular),
                                fontSize = Type.micro,
                                color = colors.onSurfaceVariantSummary.copy(alpha = 0.8f),
                            )
                            FreshnessLine(jwState, now = System.currentTimeMillis(), onOpenJw = onOpenJw) {
                                graph.fetch { graph.jwTimetable.refresh() }
                            }
                        }
                    }
                }
            },
            secondary = {
                LazyColumn(
                    state = secondaryListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Dims.screenH + (contentInsets.secondary?.start ?: 0.dp),
                        end = Dims.screenH + (contentInsets.secondary?.end ?: 0.dp),
                        top = statusBarTopPadding() + 8.dp,
                        bottom = pageBottomInsetDp(barVisible) + 12.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "dual-board-head") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = buildString {
                                    append(if (weekOffset == 0) AppI18n.s(R.string.i18n_main_0384) else AppI18n.f(R.string.i18n_data_sched_0018, targetWeek))
                                    append(" · ")
                                    append(AppI18n.f(R.string.i18n_main_0169, monday.monthValue, monday.dayOfMonth))
                                    val sun = monday.plusDays(6)
                                    append(" – ")
                                    if (sun.monthValue != monday.monthValue) append(AppI18n.f(R.string.i18n_main_0385, sun.monthValue))
                                    append(AppI18n.f(R.string.i18n_main_0386, sun.dayOfMonth))
                                },
                                style = TextStyle(fontFeatureSettings = Type.tabular),
                                fontSize = Type.summary,
                                fontWeight = Type.weightTitle,
                                color = colors.onBackground,
                                maxLines = 1,
                            )
                            Text(
                                text = AppI18n.f(R.string.i18n_main_0399, periodCount, courseCount),
                                style = TextStyle(fontFeatureSettings = Type.tabular),
                                fontSize = Type.caption,
                                color = colors.onSurfaceVariantSummary,
                                maxLines = 1,
                            )
                        }
                    }
                    item(key = "dual-week-board") {
                        WeekBoard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { co ->
                                    val y = co.positionInRoot().y
                                    if (kotlin.math.abs(y - boardTopPx) > 0.5f) boardTopPx = y
                                },
                            boardHeightPx = if (pageHeightPx > 0f && boardTopPx > 0f) {
                                val reserve = with(LocalDensity.current) { 24.dp.toPx() }
                                (pageHeightPx - boardTopPx - reserve).coerceAtLeast(0f)
                            } else {
                                0f
                            },
                            columns = columns,
                            today = if (weekOffset == 0) today.dayOfWeek.value else 0,
                            week = targetWeek,
                            courseCount = courseCount,
                            source = source,
                            dayDate = { dow -> monday.plusDays((dow - 1).toLong()).dayOfMonth },
                            onPickDay = { dow -> selectedDay = dow },
                            onPick = { s, b ->
                                picked = s
                                pickedAnchor = b
                            },
                        )
                    }
                }
            },
        )
    } else {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = Dims.screenH + contentInsets.primary.start,
            end = Dims.screenH + timetableEndInset,
            // 标题自己带 inset，这里不再留 56dp 顶白
            // ★ #58 第 6 条：这里原来是写死的 132.dp —— 全工程第二个「底栏内距」真值。
            //   132 是「悬浮胶囊那会儿」拍的数：它等于共享公式 94dp（= 64 条高 + 24 inset + 2 + 4）
            //   再多加 38dp。多出来的那段是底栏覆盖不到的空白，但那是**已经上线的观感**，
            //   所以这里不悄悄减少它，只把「底栏实占」那部分换成同一份 pageBottomInsetDp()，
            //   于是底栏高度一改，这一页跟着动，不再各猜一个数。
            bottom = pageBottomInsetDp(barVisible) + 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(Dims.cardGap),
    ) {
        // ---- 周次 + 回到今天 + 翻周（设计稿 v2.1 课表页第 1 行）-------------------
        //
        // 2026-11-07 按 `screens/timetable.png` 复刻：这一行**只有三件东西** ——
        //   左「第 11 周」黑粗、右「‹ 回到今天 ›」。三个都是**裸元素**：
        //   `‹`/`›` 在稿上宽 7~8px、颜色 (81,86,98)，**没有描边圆**（旧版是 23dp 的圆环）；
        //   「回到今天」是主色文字按钮，没有底色也没有边框。
        // 原来这一行是「球 + 『课表』主色小胶囊 + ‹ › 两个圆环」——球挪走后整行才和稿对齐。
        item(key = "large_title") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { if (it.height > 0) pilot.titleHeightPx = it.height.toFloat() }
                    .padding(start = 0.dp, end = 0.dp, top = statusBarTopPadding() + 4.dp, bottom = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        // 稿上写「第 11 周」。点击可打开当前教学周校准；周次取不到时说「这一周」，不编造周次。
                        text = stripTargetWeek?.let { AppI18n.f(R.string.i18n_data_sched_0018, it) } ?: AppI18n.s(R.string.i18n_main_0379),
                        style = TextStyle(fontFeatureSettings = Type.tabular),
                        fontSize = Type.body,
                        fontWeight = Type.weightTitle,
                        letterSpacing = (-0.02).em,
                        color = colors.onBackground,
                        maxLines = 1,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .scheduleNoticeClick(onClickLabel = AppI18n.s(R.string.i18n_main_0380)) {
                                showWeekCalibration = true
                            }
                            .padding(vertical = 8.dp),
                    )
                    WeekNavButton("‹", desc = AppI18n.s(R.string.i18n_main_0381), backwards = true) { weekOffset -= 1 }
                    // 「回到今天」= 周次归零 + 选中日回到今天那一格，两件事一起做。
                    // 只归零周次会停在「本周的周三」上，而顶栏写着第 N 周 —— 与按钮字面不符。
                    Text(
                        text = AppI18n.s(R.string.i18n_main_0382),
                        fontSize = Type.caption,
                        fontWeight = Type.weightBody,
                        color = colors.primary,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .scheduleNoticeClick(onClickLabel = AppI18n.s(R.string.i18n_main_0382)) {
                                weekOffset = 0
                                selectedDay = LocalDate.now().dayOfWeek.value
                            }
                            // 视觉上一颗文字按钮，但触区要够大：左右 10dp、上下 12dp
                            // ⇒ 落在 ≥44dp 的命中带里（§4.2「视觉与触区分开」）。
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                    )
                    WeekNavButton("›", desc = AppI18n.s(R.string.i18n_main_0383)) { weekOffset += 1 }
                }
                com.muyao.wanzaihyperos.ui.design.InlineRefreshToast()
            }
        }
        // ---- 日期条（板子：7 个数字 + 有课小圆点；点一天就切到那天）----------
        //
        // ★ 2026-10-30 业主：「课表侧边的 ui 也有点丑，包括顶部的日期」。
        //   真机帧上这条周条和下面的整周板表头**是同一行字**（都是一26 二27 … 五30），
        //   一屏里把同一件事写两遍，还占掉 160px —— 而那 160px 正是板子要的行高。
        //   当时整周模式（板子在场）里就不画周条了。
        //
        // ★ 2026-11-07 改回来：v2.1 稿（`screens/timetable.png`）与实施手册 §4.1 的**固定顺序**
        //   是「52dp 顶栏 → 第N周 + 前/回到今天/后 → **七天条** → 左侧日期 + 右侧日/周胶囊 →
        //   议程或网格 → 来源」—— 七天条是这一屏的固定一层，不随模式隐藏。
        //   两处日期字确实会同时出现，但职责不同：周条是**可点的一天胶囊**（带选中态、有课点），
        //   板表头是**列标签**（点它切到日程）。业主当时嫌的是「同样一行字写两遍」，
        //   现在周条有主色竖胶囊、板表头是两行小字，视觉上不再是同一件东西。
        //   高度代价：周条 7 格 × padding 10dp + 三行字 ≈ 78dp，板表头 40dp，
        //   板体按 `boardHeightPx` 自己算行高，不会溢出（见 WeekBoard 的 overhead 计算）。
        item(key = "week-strip") {
            val today = LocalDate.now()
            val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
                .plusWeeks(weekOffset.toLong())
            WeekDateStrip(
                monday = monday,
                selected = selectedDay,
                today = if (weekOffset == 0) today.dayOfWeek.value else 0,
                dotsFor = { day -> stripSlots.count { it.dayOfWeek == day }.coerceAtMost(3) },
                onSelect = { day ->
                    selectedDay = day
                    // 点某一天 = 回到日程；「整周」是另一颗按钮。
                    if (uiState.timetableGrid) {
                        uiState.timetableGrid = false
                        UiPrefs.saveTimetableGrid(false)
                    }
                },
            )
        }

        // ---- 今天 / 整周（板子：左边日期与门数，右边两颗小胶囊）----------------
        item(key = "view-switch") {
            val today = LocalDate.now()
            val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
                .plusWeeks(weekOffset.toLong())
            val date = monday.plusDays((selectedDay - 1).toLong())
            val daySlots = stripSlots.filter { it.dayOfWeek == selectedDay }
            val dayCourses = daySlots
                .map { if (it.courseId != 0) "id:${it.courseId}" else "name:${it.courseName}" }
                .distinct().size
            DayModeSwitch(
                // 板 `.dayhead`：`h3{font-size:17px;font-weight:740}` + `.n{font-size:10.5px;color:var(--sub)}`
                // × 0.886 ⇒ **周几 15sp 粗 + 日期与节数 9.3sp 淡**，两档。
                // 原来三者串成同一句、同一档 10sp —— 周几是这一屏的主语，被降级成
                // 和元数据同级，列表首行就没有层级了（复评 2026-10-21）。
                // 整周模式下左边必须说「这一周」，不能说「周三」——
                // 2026-10-30 真机抓到的缺陷：点表头周三看日程、再点回「整周」，
                // 左边仍写着「周三 10 月 28 日 · 1 门课」，而板上画的是整周 8 门课。
                // 同一屏两种主语，读的人第一眼就分不清板上那五列是"这周"还是"周三"。
                label = if (uiState.timetableGrid) {
                    if (weekOffset == 0) AppI18n.s(R.string.i18n_main_0384) else stripTargetWeek?.let { AppI18n.f(R.string.i18n_data_sched_0018, it) } ?: AppI18n.s(R.string.i18n_main_0379)
                } else {
                    DAY_WEEK[selectedDay - 1]
                },
                // 整周模式这行只写日期区间：门数板子底下已经有一句「本周 8 门课」，
                // 再说一遍既啰嗦又把这行挤到截断（2026-10-30 真机帧上正是「· 8 …」）。
                meta = if (uiState.timetableGrid) {
                    buildString {
                        append(AppI18n.f(R.string.i18n_main_0169, monday.monthValue, monday.dayOfMonth))
                        val sun = monday.plusDays(6)
                        append(" – ")
                        if (sun.monthValue != monday.monthValue) append(AppI18n.f(R.string.i18n_main_0385, sun.monthValue))
                        append(AppI18n.f(R.string.i18n_main_0386, sun.dayOfMonth))
                    }
                } else {
                    buildString {
                        append(AppI18n.f(R.string.i18n_main_0169, date.monthValue, date.dayOfMonth))
                        if (daySlots.isNotEmpty()) append(AppI18n.f(R.string.i18n_main_0387, dayCourses))
                    }
                },
                // 药丸上的字**必须等于按下去会看到的那一天**：`onFirst` 把 `selectedDay`
                // 设成**今天**，不是设成当前选中的那天。周六进这一页时以前写「周五」、
                // 按下去却切到周六 —— 见 [dayPillLabel]。
                firstLabel = dayPillLabel(today.dayOfWeek.value, weekOffset),
                weekMode = uiState.timetableGrid,
                onFirst = {
                    selectedDay = today.dayOfWeek.value
                    if (uiState.timetableGrid) {
                        uiState.timetableGrid = false
                        UiPrefs.saveTimetableGrid(false)
                    }
                },
                onWeek = {
                    uiState.timetableGrid = true
                    UiPrefs.saveTimetableGrid(true)
                },
            )
        }
         // 有教务缓存时先显示已取回的课程。
         if (jwVerdict == JwVerdict.IN_FLIGHT) {
            item(key = "jw-pending") {
                // 这张卡本身就是「正在从教务系统取课表」那句话（只有 pending 时才挂），
                // 所以 active 恒为真：会走到这一支，就说明真有一趟爬取在路上。
                AppCard(
                    modifier = Modifier.retrievalGlow(
                        active = true,
                        cornerRadius = Dims.cardCorner,
                        color = colors.primary,
                    ),
                ) {
                    Column(Modifier.padding(Dims.cardPadding)) {
                        Text(
                            text = AppI18n.s(R.string.i18n_main_0388),
                            fontSize = Type.body,
                            fontWeight = Type.weightBody,
                            color = colors.onBackground,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            // 不藏「這一次會慢」：它要走一次網頁登入 + 等它自己把表格填完。
                            text = AppI18n.s(R.string.i18n_main_0389),
                            fontSize = Type.caption,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        } else when {
             jwState is ListState.Empty -> item(key = "confirmed-empty") {
                 TimetableEmpty(AppI18n.s(R.string.i18n_main_0390))
                 FreshnessLine(jwState, now = System.currentTimeMillis(), onOpenJw = onOpenJw) {
                     graph.fetch { graph.jwTimetable.refresh() }
                 }
             }
             jwVerdict == JwVerdict.NO_CONCLUSION || jwVerdict == JwVerdict.NOT_STARTED -> item(key = "jw-unavailable") {
                AppCard {
                    Column(Modifier.padding(Dims.cardPadding)) {
                        Text(
                             if (jwVerdict == JwVerdict.NOT_STARTED) AppI18n.s(R.string.i18n_main_0391) else AppI18n.s(R.string.i18n_main_0392),
                            fontSize = Type.body,
                            fontWeight = Type.weightBody,
                            color = colors.error,
                        )
                        Spacer(Modifier.height(4.dp))
                         Text(
                             (jwState as? ListState.Failed)?.error?.userText ?: AppI18n.s(R.string.i18n_main_0393),
                             fontSize = Type.caption,
                             color = colors.onSurfaceVariantSummary,
                         )
                         Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                             WanzaiTextButton(
                                 AppI18n.s(R.string.i18n_main_0394),
                                 onClick = onOpenJw,
                                 modifier = Modifier.homeMorphSource("tt-jw", morphState, armOnPress = true, corners = com.muyao.wanzaihyperos.nav.HomeMorphCorners(capsule = true)),
                             )
                             WanzaiTextButton(AppI18n.s(R.string.action_retry), onClick = { graph.fetch { graph.jwTimetable.refresh() } })
                         }
                    }
                }
            }

             jwState is ListState.Content -> {
                 val targetWeek = stripTargetWeek

                if (targetWeek == null) {
                    item(key = "no-week") {
                        Column(
                            modifier = Modifier.padding(Dims.cardPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                AppI18n.s(R.string.i18n_main_0395),
                                fontSize = Type.secondary,
                                color = colors.onSurfaceVariantSummary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WanzaiTextButton(AppI18n.s(R.string.i18n_main_0380), onClick = { showWeekCalibration = true })
                                if (!graph.isDemo) {
                                    WanzaiTextButton(AppI18n.s(R.string.i18n_main_0396), onClick = {
                                        graph.fetch { runCatching { graph.syncTeachingWeekAnchor(force = true) } }
                                    })
                                }
                            }
                        }
                    }
                } else {
                     val slots = stripSlots
                    val columns = com.muyao.wanzaihyperos.data.schedule.WeekLayout.columns(slots)
                    val courseCount =
                        com.muyao.wanzaihyperos.data.schedule.WeekLayout.courseCount(slots)
                    val periodCount = slots.sumOf {
                        (it.periodEnd - it.periodStart + 1).coerceAtLeast(1)
                    }
                     val source = com.muyao.wanzaihyperos.data.tronclass.ScheduleSource.JIAOWU

                    // 「有的课还不知道几点」这句话要在**课表上**能解决，
                    // 不是让他自己去設定里翻（业主：「你课表和时间对不上」）。

                    if (slots.isEmpty()) {
                        item(key = "empty") {
                            TimetableEmpty(AppI18n.f(R.string.i18n_main_0397, targetWeek))
                        }
                    } else {
                        // Stable item identity keeps the same scroll anchor across both layouts.
                        item(key = "timetable-mode-content") {
                            Column(Modifier.fillMaxWidth()) {
                                TimetableModeContentTransition(weekMode = uiState.timetableGrid) { showWeek ->
                                    Column(
                                        Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(Dims.cardGap),
                                    ) {
                                        if (showWeek) {
                                            // ---- 本週課表板（五天全顯示、單層）--------------------
                                            val boardMonday = LocalDate.now()
                                                .minusDays((LocalDate.now().dayOfWeek.value - 1).toLong())
                                                .plusWeeks(weekOffset.toLong())
                                                // 业主第 ⑤ 条「课表的占地面积可以大一点」：这一页的 LazyColumn 左右各有
                                                // screenH=16dp 边距，别的 item 需要它，板子不需要 —— 板子越宽，一行能放的
                                                // 课名越全。fullBleedHorizontal 把子项按「两边各多 16dp」测量，再按原宽
                                                // 上报、横向外扩半个出血位画出去：父级只认上报的宽度，多出来的部分
                                                // 落在 LazyColumn 自己的边界内（它只裁自己的边，不裁 16dp 边距区）。
                                                // 五栏各宽 220.8px，比加边距时每栏宽 12.8px（3.7dp）。
                                                // 2026-10-28 业主：「把课表的那个背景去掉」。
                                                // 原来这层 AppCard 给了板子一个实色卡底 + 1dp 描边 + 7dp 投影，
                                                // 代价是横向吃掉 cardPadding×2 = 28dp、纵向再多一层卡边距 ——
                                                // 列宽从 45.49dp 掉到 45.49dp 的同一行里再挤 28dp 分给五列。
                                                // 去掉之后板子直接坐在纸面上，五列各宽 51.49dp（+13%）。
                                                WeekBoard(
                                                            // 2026-10-29 业主：「看完整个页面得上下滑动了…我要他刚好铺满
                                                            // 不用翻页」。行高不能写死，得由「这块板子真正拿到多少高度」算：
                                                            // 这里顺手量出正文顶端的 root y，页面根节点量出整页高度，
                                                            // 两者相减再扣掉底栏预留，就是留给整周板的那一段。
                                                            modifier = Modifier
                                                                .let {
                                                                    if (windowLayout.useNavigationRail || windowLayout.isDualPane) it
                                                                    else it.fullBleedHorizontal(5.dp, Dims.screenH - 5.dp)
                                                                }
                                                                .onGloballyPositioned { co ->
                                                                    val y = co.positionInRoot().y
                                                                    if (kotlin.math.abs(y - boardTopPx) > 0.5f) boardTopPx = y
                                                                },
                                                            boardHeightPx = if (pageHeightPx > 0f && boardTopPx > 0f) {
                                                                val reserve = with(LocalDensity.current) { BoardBottomReserve.toPx() }
                                                                (pageHeightPx - boardTopPx - reserve).coerceAtLeast(0f)
                                                            } else {
                                                                0f
                                                            },
                                                            columns = columns,
                                                            // 只有看本週時才高亮今天；翻到別的週還標「今天」
                                                            // 是把上週的課說成今天有課（列表視圖早就這麼判了）。
                                                            today = if (weekOffset == 0) {
                                                                LocalDate.now().dayOfWeek.value
                                                            } else {
                                                                0
                                                            },
                                                            week = targetWeek,
                                                            courseCount = courseCount,
                                                            source = source,
                                                            // 表头要带日期数字（业主「包括顶部的日期」）：
                                                            // monday 在这一分支里由 targetWeek 反推不出来，直接用本周一。
                                                            dayDate = { dow -> boardMonday.plusDays((dow - 1).toLong()).dayOfMonth },
                                            onPickDay = { dow ->
                                                selectedDay = dow
                                                uiState.timetableGrid = false
                                                UiPrefs.saveTimetableGrid(false)
                                            },
                                                            onPick = { s, b ->
                                                                picked = s
                                                                pickedAnchor = b
                                                            },
                                                )
                                        } else {
                                            // ---- 单日日程（板子：先把今天读清楚，再给整周）----------
                                            val todayDow = LocalDate.now().dayOfWeek.value
                                            val isToday = weekOffset == 0 && selectedDay == todayDow
                                            val daySlots = slots
                                                .filter { it.dayOfWeek == selectedDay }
                                                .sortedBy { it.periodStart }
                                            if (daySlots.isEmpty()) {
                                                    TimetableEmpty(AppI18n.f(R.string.i18n_main_0398, DAY_WEEK[selectedDay - 1]))
                                            } else {
                                                // 一天的课装进**一张纸面卡**，行与行之间只留一条细线 ——
                                                // 板子的日程是一行一节课，不是一节课一张卡（七张卡要滚三屏）。
                                                    // 板子的日程直接落在纸面上，没有「一张大卡把一天装起来」。
                                                    // 这里只保留行与行之间的发丝线，边界交给页面的左右留白。
                                                    Column(
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 2.dp),
                                                    ) {
                                                        daySlots.forEachIndexed { idx, slot ->
                                                            if (idx > 0) {
                                                                Box(
                                                                    Modifier
                                                                        .fillMaxWidth()
                                                                        .height(1.dp)
                                                                        .background(colors.onBackground.copy(alpha = 0.07f)),
                                                                )
                                                            }
                                                            CourseCell(
                                                                slot = slot,
                                                                isToday = isToday,
                                                                onOpen = { s, r ->
                                                                    picked = s
                                                                    pickedAnchor = r
                                                                },
                                                            )
                                                        }
                                                    }
                                            }
                                                Column(Modifier.fillMaxWidth().padding(start = 0.dp, top = 10.dp)) {
                                                    // 板 `.weekfoot{display:flex;justify-content:space-between;
                                                    // align-items:center;font-size:9.5px;color:var(--faint)}` + `b{--sub/650}`
                                                    // ⇒ **左右两栏**，不是把三段用「·」串成一行：
                                                    // 串起来那一行会自己折行，右边就空了（复评 2026-10-21）。
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(
                                                            text = AppI18n.f(R.string.i18n_main_0399, periodCount, courseCount),
                                                            style = TextStyle(fontFeatureSettings = Type.tabular),
                                                            fontSize = Type.caption,
                                                            fontWeight = Type.weightBody,
                                                            color = colors.onSurfaceVariantSummary,
                                                        )
                                                        if (slots.none { it.dayOfWeek >= 6 }) {
                                                            Text(
                                                                text = AppI18n.s(R.string.i18n_main_0400),
                                                                fontSize = Type.caption,
                                                                color = colors.onSurfaceVariantSummary.copy(alpha = 0.8f),
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = termLabel,
                                                        style = TextStyle(fontFeatureSettings = Type.tabular),
                                                        fontSize = Type.micro,
                                                        color = colors.onSurfaceVariantSummary.copy(alpha = 0.8f),
                                                    )
                                                }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(Dims.cardGap))
                                // One refresh control remains outside the overlapping mode content.
                                 FreshnessLine(jwState, now = System.currentTimeMillis(), onOpenJw = onOpenJw) {
                                     graph.fetch { graph.jwTimetable.refresh() }
                                }
                            }
                        }
                    }

                     val unknown = jwResult?.unparsed.orEmpty().map { AppI18n.s(R.string.i18n_data_0066) to it }
                    if (unknown.isNotEmpty()) {
                        item(key = "unparsed") {
                            AppCard {
                                Column(Modifier.padding(Dims.cardPadding)) {
                                    Text(
                                        AppI18n.f(R.string.i18n_main_0401, unknown.size),
                                        style = TextStyle(fontFeatureSettings = Type.tabular),
                                        fontSize = Type.summary,
                                        color = colors.error,
                                    )
                                    Text(
                                        AppI18n.s(R.string.i18n_main_0402),
                                        fontSize = Type.caption,
                                        color = colors.onSurfaceVariantSummary,
                                    )
                                    unknown.forEach { (courseName, raw) ->
                                        Text(
                                            "$courseName：$raw",
                                            fontSize = Type.caption,
                                            color = colors.onSurfaceVariantSummary,
                                            maxLines = 3,
                                            modifier = Modifier.padding(top = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

        }
    }
    }
    }
    // 節次時間就地编辑：**存一次就落盘**（PeriodTimeEditor 每改一格就 save），
    // 所以这里不需要「保存」钮，也不会有「改了但忘了存」那种状态。
    // ── 点格子就地放大 ────────────────────────────────────────────────
    // 业主 2026-10-28：「我不喜欢这种生硬的在底下显示」「我想要那种点击放大的动画」。
    // 以前是往列表里插一张 SlotDetailCard —— 内容在下面凭空长出来，手指点的那一格
    // 和详情之间没有任何视觉联系。现在详情浮在同一页上，并从**那一格的实际矩形**
    // 长大到最终位置：起点来自 onGloballyPositioned 量出的真实坐标，不写死。
    val zoomSlot = picked
    if (zoomSlot != null) {
        SlotZoomOverlay(
            slot = zoomSlot,
            anchor = pickedAnchor,
            pageOrigin = pageOrigin,
            closing = zoomClosing,
            onClose = { zoomClosing = true },
            onClosed = {
                picked = null
                pickedAnchor = null
                zoomClosing = false
            },
            backEnabled = pageActive && !showClockEditor && !showWeekCalibration,
            onEditClock = { showClockEditor = true },
        )
    }
    OverlayDialog(
        show = showClockEditor,
        onDismissRequest = { showClockEditor = false },
        title = AppI18n.s(R.string.i18n_main_0338),
        summary = AppI18n.s(R.string.i18n_main_0403),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            PeriodTimeEditor(rows = UiPrefs.periodTimes) { rows ->
                UiPrefs.savePeriodTimes(rows)
            }
        }
    }
    if (showWeekCalibration) {
        val manualActive = if (graph.isDemo) demoWeekOverride != null else UiPrefs.weekAnchorManual
        var selectedWeek by remember(baseWeek) {
            mutableIntStateOf((baseWeek ?: 1).coerceIn(1, 25))
        }
        OverlayDialog(
            show = true,
            onDismissRequest = { showWeekCalibration = false },
            title = AppI18n.s(R.string.i18n_main_0380),
            summary = AppI18n.s(R.string.i18n_main_0404),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WanzaiTextButton("−", onClick = { selectedWeek = (selectedWeek - 1).coerceAtLeast(1) })
                    Text(
                        text = AppI18n.f(R.string.i18n_data_sched_0018, selectedWeek),
                        style = TextStyle(fontFeatureSettings = Type.tabular),
                        fontSize = Type.title,
                        fontWeight = Type.weightTitle,
                        color = colors.onSurface,
                    )
                    WanzaiTextButton("+", onClick = { selectedWeek = (selectedWeek + 1).coerceAtMost(25) })
                }
                Text(
                    text = com.muyao.wanzaihyperos.data.schedule.SchoolCalendar.REFERENCE_NOTICE,
                    fontSize = Type.caption,
                    color = colors.onSurfaceVariantSummary,
                )
                WanzaiPaperPrimaryButton(
                    text = AppI18n.s(R.string.i18n_main_0405),
                    onClick = {
                        if (graph.isDemo) {
                            demoWeekOverride = selectedWeek
                        } else {
                            UiPrefs.calibrateWeek(mondayEpochDay, selectedWeek, todayEpochDay)
                        }
                        weekOffset = 0
                        showWeekCalibration = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (manualActive) {
                    WanzaiTextButton(
                        text = AppI18n.s(R.string.i18n_main_0406),
                        onClick = {
                            if (graph.isDemo) {
                                demoWeekOverride = null
                            } else {
                                UiPrefs.restoreAutomaticWeek()
                                graph.fetch { runCatching { graph.syncTeachingWeekAnchor(force = true) } }
                            }
                            weekOffset = 0
                            showWeekCalibration = false
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
            }
        }
    }
    }
}

/**
 * 教務系統那個 **1×1 透明 WebView**（登入器兼同源 fetch 的宿主）。
 *
 * 尺寸 1dp、alpha 0：**不能用 `GONE`** —— 那不執行 JS，登入會靜靜失敗
 *（`JwPage` 的檔頭記著這條實測）。
 *
 * `update` 裡再 attach 一次：這個引擎是**全域共用**的，
 * 他去「教务系统」那一頁再回來時，那邊 `onDispose` 會把引擎-detach 成 null，
 * 而這一頁的 AndroidView 不會重建 —— 不重新 attach 的話，
 * 之後每次刷課表都會報「页面还没准备好」。
 */
@Composable
private fun JwHiddenEngine(engine: com.muyao.wanzaihyperos.data.jw.JwEngine, visible: Boolean) {
    AndroidView(
        modifier = Modifier.size(1.dp),
        factory = { ctx ->
            android.webkit.WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                layoutParams = android.view.ViewGroup.LayoutParams(1, 1)
                alpha = 0.01f
                importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                if (visible) engine.attach(this)
            }
        },
        update = { if (visible) engine.attach(it) },
        onRelease = { engine.release(it) },
    )
}

/**
 * 本週課表板：**左側一條時間軸 + 一天一欄、單層、五天全顯示、課塊按節次對齊行**。
 *
 * ## 為什麼長這樣（业主 2026-10-20：「你别标时间啊，跟其他课表软件一样
 * 侧边写个时间课程对齐时间不行吗」）
 *
 * 時間本來就該在**軸**上 —— 每塊課自己背一行「第3-4节 10:00-11:40」既佔地方又難讀，
 * 而且課名越長越擠。現在：行高 = 一節，軸上寫第幾節與幾點上課，課塊落在自己那幾行上。
 * 「單層」（一欄一道，不橫向切）照舊保住。
 *
 * 排布全部交給 [WeekLayout.lane]（純函式 + 單測）：它保證每一欄**恰好佔滿同樣的行數**，
 * 所以各欄在同一條水平線上。對齊要是交給界面自己湊，就會出現
 * 「週四的課比週二低半格」那種他一眼看得出、我在程式裡很難發現的錯。
 */
@Composable
internal fun WeekBoard(
    modifier: Modifier = Modifier,
    /** 正文可用高度（root 像素）。<=0 = 还没量到，退回写死的 48dp。 */
    boardHeightPx: Float = 0f,
    columns: List<com.muyao.wanzaihyperos.data.schedule.DayColumn>,
    today: Int,
    week: Int,
    courseCount: Int,
    source: com.muyao.wanzaihyperos.data.tronclass.ScheduleSource,
    /** 给表头的日期数字：dayOfWeek(1..7) -> dayOfMonth；返回 0 就不画（预览页没传日期）。 */
    dayDate: (Int) -> Int = { 0 },
    /**
     * 点表头某一天 = 切到那一天的日程。
     *
     * ★ 为什么要这个回调（2026-10-30）：整周模式下我撤掉了上面那条周条（它和表头是同一行字，
     *   还占掉 160px 行高）。撤掉之后「点一天看一天」这个动作就没有入口了 ——
     *   而表头本来就是那五颗日期，让它自己可点，比再多一行控件省一层。
     */
    onPickDay: (Int) -> Unit = {},
    onPick: (TronScheduleSlot, Rect) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    // 暗档的轴字要换色：[Tone.quiet] 对纸面 4.77:1，但对暗卡片只有 3.05:1；[Tone.ink]
    // 在暗卡片上更是只有 1.14:1 —— 2026-10-27 模拟器深色档里节次号几乎看不见。
    val isDark = colors.background.luminance() < 0.5f
    val times = UiPrefs.periodTimes
    val maxPeriod = com.muyao.wanzaihyperos.data.schedule.WeekLayout.rowsNeeded(columns)
    if (maxPeriod <= 0) return
    // 2026-10-27 业主「课表的占地面积可以大一点」：行高 34 -> 48dp。
    // 9 行共 432dp + 表头 28dp = 460dp，仍落在 474.9dp 的可见视口内（余 14.9dp）。
    val density = LocalDensity.current
    val rowH = remember(boardHeightPx, maxPeriod, density) {
        if (boardHeightPx <= 0f) {
            // 没量到就只能用旧值：48dp 是 10-27「课表占地大一点」那版的高度。
            48.dp
        } else {
            // 表头也是一份固定开销：漏掉它，整块板就会比预算高出 28dp，
            // 页脚被底栏压住、页面还得再滚 70px —— 实测就是这么溢出的。
            val overhead = with(density) { HeaderHeight.toPx() + WeekBoardFooterHeight.toPx() }
            with(density) { ((boardHeightPx - overhead) / maxPeriod).toDp() }
                .coerceIn(WeekBoardMinRowHeight, 48.dp)
        }
    }

    // 轴上一行文字的**钉死行高**：两行各 12sp（≈13.8dp @font_scale 1.15），
    // 让「时刻在上、节次号在下」在任何行高下都排得下，空行也占同样的高。
    val axisLine = with(density) { Type.lineTight.toDp() }

    // ---- 表頭：軸位空一格，後面一天一格 --------------------------------
    // 两行：周几（micro）+ 日期数字（summary）。2026-10-30 加日期数字是因为整周模式下
    // 上面那条周条撤掉了，表头得自己说清「这几列是哪几天」——表头高度因此 28 → 40dp。
    // 今天那一格只做三件事 —— 换强调色、两行都加粗、底下一条 2dp 短线（线画在表头里面，
    // 不额外占高）。列底不铺 6% 淡底（对卡只有 1.09:1，等于没标），也不画竖线
    // （会和课块色脊并排成两条）。
    Row(modifier = Modifier.fillMaxWidth().height(HeaderHeight)) {
        Spacer(Modifier.width(AxisWidth))
        columns.forEach { col ->
            val isToday = col.dayOfWeek == today
            val dom = dayDate(col.dayOfWeek)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClickLabel = AppI18n.s(R.string.i18n_main_0407) + DAY_WEEK[col.dayOfWeek - 1] + AppI18n.s(R.string.i18n_main_0408)) {
                        onPickDay(col.dayOfWeek)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = DAY_LABELS[col.dayOfWeek - 1],
                        fontSize = Type.micro,
                        fontWeight = if (isToday) Type.weightTitle else Type.weightBody,
                        color = if (isToday) colors.primary else colors.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                    if (dom > 0) {
                        Text(
                            text = "$dom",
                            fontSize = Type.summary,
                            fontWeight = if (isToday) Type.weightTitle else Type.weightBody,
                            color = if (isToday) colors.primary else colors.onBackground,
                            textAlign = TextAlign.Center,
                            style = TextStyle(fontFeatureSettings = Type.tabular),
                            maxLines = 1,
                        )
                    }
                }
                if (isToday) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                            .width(20.dp)
                            .height(2.dp)
                            .background(colors.primary),
                    )
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        // ---- 左側時間軸 ---------------------------------------------------
        // 一条等距的尺子：节次号 1..N 永远钉在同一相对位置，时刻只在真有开始时间的
        // 那几行出现（学校时间表里第 2/4/11 节只有结束时间，缺的就空着，不编造）。
        //
        // 2026-10-26 踩过：旧的「节次号居中 + 时刻绝对定位贴顶」两段各自定位，
        //   34dp 行里 10sp 行盒 + 11sp 行盒 = 29.4dp 只余 4.6dp，帧上已经交叠 2px。
        // 2026-10-29 踩过：改成「时刻槽 + 节次号」一列居中后，有时刻的行节次号被顶到
        //   下半、没时刻的行孤零零悬在中间 ⇒ 11 行数字看着不在一条线上（业主：「时间不均匀」）。
        // 2026-10-30 踩过：把时刻叠回节次号上面但**没钉行高**，font_scale 1.15 下两行
        //   行盒加起来超过行高，Compose 不裁只叠，「11:30」直接压住「5」。
        // 定案：两行竖排、两行都写 lineHeight = Type.lineTight（各 13.8dp，共 27.6dp），
        //   空行也占同样高的一格 ⇒ 任何行高下都不叠，且节次号始终等距。
        Column(modifier = Modifier.width(AxisWidth)) {
            (1..maxPeriod).forEach { n ->
                Column(
                    modifier = Modifier.height(rowH).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier.height(axisLine),
                        contentAlignment = Alignment.Center,
                    ) {
                        PeriodClock.startOf(times, n)?.let { t ->
                            Text(
                                text = t,
                                fontSize = Type.micro,
                                lineHeight = Type.lineTight,
                                color = if (isDark) Tone.quietDark else Tone.quiet,
                                style = TextStyle(fontFeatureSettings = Type.tabular),
                                maxLines = 1,
                            )
                        }
                    }
                    Text(
                        text = "$n",
                        fontSize = Type.micro,
                        lineHeight = Type.lineTight,
                        fontWeight = Type.weightTitle,
                        color = if (isDark) Tone.inkDark else Tone.ink,
                        style = TextStyle(fontFeatureSettings = Type.tabular),
                        maxLines = 1,
                    )
                }
            }
        }

        // ---- 每一天一欄 ---------------------------------------------------
        columns.forEach { col ->
            // B4-04 v4 §5：今天那一栏**不铺底色、不画竖线**。原来那层 6% 淡底对卡只有 1.09:1，
            // 等于什么也没标；竖线又会和课块左缘那条色脊并排成两条。今天的位置由表头那 2dp 短线负责。
            // B4-04 v4 §1：这一栏**不挂横向 padding**。原来 2dp×2 会和课块自己的 1dp
            // 叠成 6dp 的缝，实测把块宽压到 42.49dp（稿是 47.49dp，少 5dp）。
            // 列与列之间的缝由课块那层 1dp 外边距负责，与稿的 margin:1px 一一对应。
            Column(modifier = Modifier.weight(1f)) {
                if (col.isEmpty) {
                    // 空格子也要佔滿这一栏的高度，否则下一栏的格子会跟它对不齐
                    Spacer(Modifier.height(rowH * maxPeriod))
                } else {
                    com.muyao.wanzaihyperos.data.schedule.WeekLayout.lane(col, maxPeriod)
                        .forEach { cell ->
                            when (cell) {
                                is com.muyao.wanzaihyperos.data.schedule.WeekLayout.LaneCell.Free ->
                                    Spacer(Modifier.height(rowH * cell.rows))

                                is com.muyao.wanzaihyperos.data.schedule.WeekLayout.LaneCell.Placed ->
                                    CourseChip(
                                        slot = cell.slot,
                                        rows = cell.rows,
                                        rowH = rowH,
                                        misaligned = cell.misaligned,
                                        conflicts = col.conflictsOf(cell.slot),
                                        onPick = onPick,
                                    )
                            }
                        }
                }
            }
        }
    }

    // 这一行是**取数回执**：这一周真取到几门课、来自哪一份，一眼能核对，不用去数格子。
    // 2026-10-28 业主：「底下的提示词也太明显了，淡化它的存在」。
    // 原来它是 primary 12% 淡底 + primary 11sp 字，读起来像一句操作提示、跟顶栏强调色抢。
    // 现在没有底、字降一档（micro）、颜色走次墨：留下「取到几门课、哪一份」，不再教人点格子
    //（点格子会就地放大，那句话已经过时了）。
    Box(modifier = Modifier.padding(top = 6.dp, start = 1.dp)) {
        Text(
            text = AppI18n.f(R.string.i18n_main_0409, week, courseCount) + source.label,
            style = TextStyle(fontFeatureSettings = Type.tabular),
            fontSize = Type.micro,
            color = if (isDark) Tone.quietDark else Tone.quiet,
        )
    }
    }
}

/**
 * 让一个子项比父级给的宽度更宽地画出来，但只上报原来的宽度。
 *
 * 用途只有一个：课表板。它所在的 LazyColumn 左右各有 Dims.screenH = 16dp 的
 * contentPadding（这一页别的 item 都要它），而板子**越宽一行能放的课名越全**。
 * 这层 modifier 把子项按「左右各多 bleed」测量、按原宽上报、再往外挪 bleed 画，
 * 于是父级布局不变，板子却一直吃到屏幕边缘。多出来的 16dp 落在 LazyColumn
 * 自己的边界以内（它只裁自己的视口），不会被切掉。
 */
internal fun Modifier.fullBleedHorizontal(startBleed: Dp, endBleed: Dp): Modifier =
    this.layout { measurable, constraints ->
        val a = startBleed.roundToPx()
        val b = endBleed.roundToPx()
        val widened = constraints.copy(
            minWidth = constraints.maxWidth + a + b,
            maxWidth = constraints.maxWidth + a + b,
        )
        val placeable = measurable.measure(widened)
        layout(placeable.width - a - b, placeable.height) {
            placeable.place(-a, 0)
        }
    }

/**
 * 「这份课表是几点存的」+ 一个重取的出口。
 *
 * 只在**教务那份是拿本地快照先画出来的**（stale）时才显眼；
 * 刚取过的也留一行，因为「为什么这次没转圈」他也需要一句解释。
 */
@Composable
private fun FreshnessLine(
    jwState: ListState<*>,
    now: Long,
    // 顺序有意：尾随 lambda 是「刷新」，与旧调用点一致；新增的教务入口必须显式传名。
    onOpenJw: () -> Unit,
    onReload: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    // ★ 第 4 轮必修 3（N5）：只 cast Content ⇒ 教务落进 Empty（真给了空表）时这一行退成
    //   「更新时间未知」，可 `ListState.Empty` 自己带着**真的** `updatedAtMillis`（ListState.kt:154-163）。
    val meta = (jwState as? ListState.Content)?.meta ?: (jwState as? ListState.Empty)?.meta
    val stale = meta?.stale == true
    // ★ 2026-11-22 真机：凭据被服务器拒绝时，这一行现在会说「账号或密码不对，去教务那页重新登录」，
    //   **但只有这句话、没有去那页的入口** —— 横幅里那个「去教务系统登录 ›」只在
    //   `!jwUsable`（没有任何旧内容）时出现，而凭据失效最常见的现场恰恰是「有旧内容」。
    //   于是提示指了一个走不到的地方。这里补一个同类出口。
    val rejected = meta?.lastRefreshError.isCredentialRejected
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            // ★ 独立审计（v3 #4 第 2 轮第 5 条）：「正在重新取」以前挂在 `stale` 上。
            //   `stale` 是"这份是上次存下来的"的意思（播种出来的快照天生就是 stale），
            //   而真在跑的只有 `meta.refreshing` —— 于是这一行长期对他说"正在取"，
            //   而那一刻**没有任何请求在跑**。界面不许说数据证明不了的话。
            text = com.muyao.wanzaihyperos.data.dataFreshnessLabel(meta ?: com.muyao.wanzaihyperos.data.ListMeta()),
            fontSize = Type.caption,
            color = colors.onSurfaceVariantSummary,
            modifier = Modifier.weight(1f),
        )
        // ★ 只有**凭据被拒**才多出这一颗：其余失败（网络、解析、服务端 5xx）用户没有
        //   任何要「去教务那页」的理由，多给一颗按钮只是多一个走错门的机会。
        if (rejected) {
            Text(
                text = AppI18n.s(R.string.i18n_main_0410),
                fontSize = Type.caption,
                color = colors.primary,
                modifier = Modifier
                    .clickable(onClickLabel = AppI18n.s(R.string.i18n_main_0411)) { onOpenJw() }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Text(
            text = AppI18n.s(R.string.action_refresh),
            fontSize = Type.caption,
            color = colors.primary,
            modifier = Modifier
                .clickable(onClickLabel = AppI18n.s(R.string.i18n_main_0412)) { onReload() }
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * 轴宽。
 *
 * 2026-10-30 定案 36dp：轴上是**两行竖排**（时刻在上、节次号在下）。
 * 实测 font_scale 1.15 下时刻「08:00」的墨迹宽 112px = 32.0dp —— 32dp 那一版
 * 最后一个字符被裁成「08:0」（帧上抓到的），所以两侧各留 2dp ⇒ 36dp。
 * 横排那版要 46dp（时刻与节次号并排），竖排只要 36dp。
 */
private val AxisWidth = 36.dp

/** 表頭高度（B4-04 v4 §2：34×9 + 28 = 334dp，這一格必須真的是 28dp 才算得对）。 */
private val HeaderHeight = 40.dp

/** 「今天 / 整周」那颗药丸的高度：两颗一样高，也不许被触摸目标最小尺寸撑大。 */
private val ModePillHeight = 26.dp

/**
 * 药丸的**命中带**高度（视觉只有 [ModePillHeight]）。
 *
 * `DEEPSEEK-IMPLEMENTATION.md §4.2`：可见胶囊 24–28dp，但**单项可点区域至少 44×44dp**，
 * 「视觉与触区分开」；并且明确禁止「在 24dp 按钮上只改 clickable 就宣称 44dp」——
 * 所以这里真的把外层盒子撑到 44dp，透明命中空间只在竖直方向，
 * 左右两颗各自独立节点、不覆盖左边的日期文字。
 */
private val ModePillTouch = 44.dp

/** 板子底下那行「第 N 周 · 本周 M 门课 · 来源」占的高度（含 6dp 上边距）。 */
private val WeekBoardFooterHeight = 22.dp

/** 一屏塞满时行高的下限：再矮连两行课名都放不下了。 */
private val WeekBoardMinRowHeight = 32.dp

/**
 * 板子底下要让出多高，才能让它"刚好铺满一屏"。
 *
 * 这个数不是拍出来的，是解出来的：滚动余量 = 板下内容 + 列表底 padding − 本预留。
 * 2026-10-30 真机实测（1216x2640 / density 560）：板下内容（"N 分钟前更新 / 重取"那行）
 * + 列表底 padding（pageBottomInsetDp + 38dp = 108dp）合计 406px，而当时预留 76dp(266px)
 * ⇒ 还多出正好 140px，也就是板子明明"铺满"了、手指一滑还能再滚一小段（业主口径里的
 * "刚好铺满不用翻页"没达成）。406px = 116dp，往下取整到 120dp 保证一定不剩。
 */
private val BoardBottomReserve = 48.dp

/**
 * 一格課（時間網格裡的一塊）。
 *
 * ## 為什麼塊上不再寫「第 N-M 節 / 幾點」
 *
 * 业主 2026-10-20：「**你别标时间啊，跟其他课表软件一样侧边写个时间课程对齐时间不行吗**」。
 * 節次和時間現在由**左側那條軸**負責（[WeekBoard]），塊的位置本身就是時間。
 * 塊上再寫一遍只是把課名該佔的地方吃掉。
 * （詳情卡沒有軸，所以那邊照舊寫 [clockLine]。）
 *
 * ## 內容随占幾行而變
 *
 * 一節課只有 34dp，硬塞「課名+老師+教室」會截成看不懂的半截字 ——
 * 所以單節的塊只給課名，兩節以上才加老師/教室。
 * **宁可少给一行字，也不给一行被裁掉的字**（那种"看着有其实没了"的坑今天已经踩过一次）。
 *
 * ## 配色（照参照站那套，不照它代碼）
 *
 * 底色 = 一塊實色 `Chip.face`；左緣一條 3dp 色脊，顏色由 `Chip.spineOf(courseId)` 從
 * **十枚手選色**裡按課程序號輪轉（同一門課恆同色，且不依賴接口回傳顏色）。
 *
 * 舊寫法是 `hsl(courseId × 137.5°)` 全色相輪轉 —— 同一排課的色脊明度差到 2.3 倍
 * （青綠 174° 對塊底 4.09，紫 264° 9.57），看着就是「有的重有的輕」。
 * 手選十枚把明度壓進同一段：淺檔最壞 5.13、深檔 5.62。
 * 文字 = 主題 `onBackground`（**不寫死白色**，否則淺色主題下看不清）。
 */
@Composable
private fun CourseChip(
    slot: TronScheduleSlot,
    /** 這一塊佔幾行（= 幾節）。 */
    rows: Int,
    rowH: Dp,
    /** true = 它被前面撞課的塊擠下了自己的行 ⇒ 必須標出來，否則他會以為這是連堂。 */
    misaligned: Boolean,
    conflicts: List<TronScheduleSlot>,
    onPick: (TronScheduleSlot, Rect) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    // B4-04 v4 §3：颜色只剩左缘那条 3dp 色脊，块本身是一块实色浅底。
    // 旧写法是「同色相低饱和高明度 + 55% alpha」，对纸面最坏 1.09:1 —— 块和底几乎同色。
    val spine = Chip.spineOf(slot.courseId, isDark)
    val face = if (isDark) Chip.faceDark else Chip.face
    val edge = if (isDark) Chip.edgeDark else Chip.edge
    val ink2 = if (isDark) Chip.ink2Dark else Chip.ink2
    val ink3 = if (isDark) Chip.ink3Dark else Chip.ink3
    val badgeFace = if (isDark) Chip.badgeFaceDark else Chip.badgeFace
    val badgeInk = if (isDark) Chip.badgeInkDark else Chip.badgeInk
    val shape = RoundedCornerShape(Chip.corner)
    val tight = rows <= 1
    // 行高 48dp：块内可用高度 = 48*rows - 2(外距) - 4(内距) ⇒ 单节 42dp、两节 90dp。
    // 一行 = Type.caption(11sp) + Type.lineTight(12sp) = 13.8dp（本机 font_scale 1.15）。
    //   单节 2 行课名 + 教室 = 41.4dp 塞满 42dp；两节 3 行课名 + 教室 = 55.2dp 仍宽松。
    // 业主 2026-10-28 拍板：教室每一块都给，老师那一行删掉（详情卡里仍有全称）。
    val showDetail = true
    // 徽标上的 N = 「同格还有几门」。misaligned 只会发生在被撞课挤下来时，那时 conflicts 必然非空；
    // 这里仍取一次 max，免得哪天 lane() 的语义变了徽标静悄悄变成 +0。
    val extra = maxOf(conflicts.size, if (misaligned) 1 else 0)
    // 这一格在屏幕上的真实矩形 —— 点开时放大的起点。随撞课/翻周/字号自己变，不写死。
    var cellRect by remember { mutableStateOf<Rect?>(null) }

    // 外層**恰好佔 rows 行**：塊與塊之間的縫走內層 padding，
    // 這樣每一欄加起來的高度一樣，格子才對得齊。
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowH * rows)
            // 1dp，与稿的 .chip{margin:1px} 对齐：两块之间 2dp 缝，块宽 47.49dp。
            .padding(1.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(face)
                .drawBehind {
                    // 描邊自己畫：`Modifier.border` 會算進內容尺寸，1dp 的邊會把三行的塊擠掉一行。
                    drawRect(
                        color = edge,
                        style = Stroke(width = 1.dp.toPx()),
                        topLeft = Offset(0.5f.dp.toPx(), 0.5f.dp.toPx()),
                        size = Size(size.width - 1.dp.toPx(), size.height - 1.dp.toPx()),
                    )
                    // 左緣色脊：絕對定位畫出來，**不佔排版寬度**（所以文字那 35.49dp 已經把它扣掉了）。
                    drawRect(
                        color = spine,
                        topLeft = Offset.Zero,
                        size = Size(Chip.SPINE_DP.dp.toPx(), size.height),
                    )
                }
                .onGloballyPositioned { c ->
                    cellRect = Rect(
                        offset = c.positionInRoot(),
                        size = Size(c.size.width.toFloat(), c.size.height.toFloat()),
                    )
                }
                .clickable { onPick(slot, cellRect ?: Rect.Zero) },
        ) {
            // 2026-10-26 真机三轮取证（这台设备的 font_scale = 1.15，每字比设计稿再宽 15%）：
            //   列宽 45.49dp，可用文字宽 = 45.49 − 左右内边距。
            //   第一轮 4+3dp 剩 38.49dp、13sp ⇒ 2.73 字/行，这门课显示成「B/S / 架…」。
            //   第二轮 3+2dp + 12sp 剩 40.49dp ⇒ 2.93 字/行，仍是「B/S架 / 构应用…」。
            //   第三轮 3+1dp + 11sp（Type.caption）剩 41.49dp ⇒ 3.41 字/行，能显示 7 个字。
            //   2026-10-30 真机量：色脊占 0..10px（3dp×3.5），文字起笔在 59px ⇒ 只隔 5px（1.4dp），
            //   看着像字贴着色条长出来。start 3dp → 5dp，缝变成 ~2.4dp；代价是每行少 0.2 字，换「不贴边」值得。
            Column(Modifier.padding(start = 5.dp, end = 0.dp, top = 2.dp, bottom = 2.dp)) {
                Text(
                    text = slot.courseName.ifBlank { AppI18n.s(R.string.i18n_data_sched_0026) },
                    // ★ 清单 #11（业主「字太小」）：这一栏是他看课表格子必读的课名。以前 tight 档
                    //   压到 8.5sp，低于 Type.micro(10sp) 这条地板，也不读令牌。
                    //   2026-10-26 真机三轮之后两档统一走 Type.caption(11sp)：13sp / 12sp 在这台
                    //   font_scale 1.15 的设备上把课名截成「B/S架 / 构应用…」，认不出是哪门课；
                    //   11sp 一行 3.41 字，同一门课能显示到 7 个字。字更小但认得出 —— 这是
                    //   「看得清是哪门课」优先于「字号好看」的取舍，不是随手缩字。
                    fontSize = Type.caption,
                    fontWeight = Type.weightTitle,
                    color = colors.onBackground,
                    // 行距收到 12sp（字号 11sp）：默认 1.448 倍行距一行实占 18.3dp，
                    //   两节的块只剩 62dp，3 行课名 + 1 行教室要 73dp ⇒ 只能给 2 行课名。
                    //   收到 12sp 后一行 13.8dp，3 行课名 + 教室 = 55.2dp，加内距 4dp 共 59.2dp ≤ 62dp ⇒ 两节的块也能给 3 行课名（实测 13sp 时 63.8dp 溢出 1.8dp，教室行被切掉下半）。
                    //   这不是「为了塞字把行距压到看不清」：11sp 字 + 13.8dp 行距仍是 1.25 倍，
                    //   CJK 宋黑系的字面高度约 0.88em，不会上下相碰。
                    lineHeight = Type.lineTight,
                    // 行数按块高给，不是越多越好：这台设备 font_scale = 1.15，CJK 字体一行实占
                    //   11sp×1.15×1.448 ≈ 18.3dp。两节的块 68dp 减去外距 1×2 与内距 2×2 只剩 62dp，
                    //   3 行课名 + 1 行教室 = 4×18.3 = 73dp ⇒ 教室那行会被切在底边上（2026-10-26
                    //   真机实测：两节的块里「教六…」正好被截在底边）。所以两节仍只给 2 行课名；
                    //   三节的块 102dp 剩 96dp，够 3 行课名 + 教室 + 老师，那一档才给 3 行。
                    // 截断有 TextOverflow.Ellipsis 兜着，点开还有详情卡的完整课名。
                    maxLines = if (rows >= 3) 3 else 2,
                    overflow = TextOverflow.Ellipsis,
                    // ★ 有 +N 徽标时**课名一个字都不让**：实测把课名 end 内边距设成 14dp 后，
                    //   这一格的课名只剩「数 …」（35.49 − 14 = 21.49dp ÷ 13sp ≈ 1.6 字）。
                    //   而「课名是什么」永远比「同格还有几门」要紧 ⇒ 让位的是下面那两行细节。
                    modifier = Modifier,
                )
                // ★ 撞课那一格（有 +N 徽标）**不写教室/老师**：徽标就落在右下角那一行，
                //   两样东西抢同一块 78×34dp 的地方谁都看不清。地点/老师在点开的详情卡里有全称，
                //   一条都没丢（SlotDetailCard 有 时间/周次/状态/教师/地点/来源/原文）。
                if (showDetail && extra == 0) {
                    // ★ 真机截图证实：把「老师·教室」拼成一行会被裁成
                    //   「陈明·文」（文1-103 少了后半）、「周勇·」（教室整个没了）——
                    //   而这一栏最要紧的信息恰恰是**去哪间教室**。
                    //   所以拆成两行、各自一行一截，并**优先给教室**。
                    //   业主 2026-10-28：「要显示教室和课程，可以不显示老师」⇒ 教室每一块都给，老师整行删掉。
                    if (slot.room.isNotBlank()) {
                        Text(
                            text = slot.room,
                            fontSize = Type.caption,   // 清单 #11：原 8.5sp，低于地板，改走令牌
                            lineHeight = Type.lineTight,        // 与课名同一条紧行距，见上面的注释
                            fontWeight = Type.weightBody,
                            color = ink2,   // v4：实色 #5F5A50 对块底 5.76:1，不用 80% 透明造灰
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,   // 截了要看得出来，不能静悄悄少字
                        )
                    }
                }
                // 学校标的「待筛选」（红字斜体那种）。不标出来，他会把一门还没确认的课当成今天要去的课。
                if (slot.statusLabel.isNotBlank()) {
                    Text(
                        text = slot.statusLabel,
                        fontSize = Type.micro,   // 清单 #11：原 8sp，低于地板
                        fontWeight = Type.weightTitle,
                        color = colors.error,
                        maxLines = 1,
                    )
                }
                // 撞课不再在块里堆字（旧写法「同时 +N」在 ~78dp 的窄栏里被截成「同时 +」）：
                // v4 §6 改成右上角一枚 +N 徽标，画在下面 Column 之外，不占正文行高。
            }
            // 右上角「+N」：同格还有几门。底色是块底上再压一层极浅赭，字色 #A9522F 对它 4.53:1。
            // 绝对定位，不动正文布局；课名那一侧靠 end 内边距让出 13dp（见上一段的 maxLines 注释）。
            if (extra > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 2.dp, end = 2.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(badgeFace)
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "+$extra",
                        fontSize = Type.micro,   // 稿里的 8px 低于 10sp 地板，这里必须走令牌
                        color = badgeInk,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * 點格子後的詳情。
 *
 * ⚠️ **刻意不做底部彈出卡**：Miuix 的 `OverlayBottomSheet` 要 `Scaffold` 祖先才画得出來
 *（`miuix-skill/references/SKILL.md`：overlay 渲染在 Scaffold 的弹层里），
 * 而這個工程的主壳是自定义 Box + AnimatedContent，沒有 Miuix Scaffold。
 * 要用真·底部卡得走 `WindowBottomSheet` 或补一个 Scaffold 层，那是单独一张卡。
 * 现在把信息放在格子上方，**一条都不少**（课名/星期/节次/周次/原文）。
 */
@Composable
private fun SlotDetailCard(
    slot: TronScheduleSlot?,
    onClose: () -> Unit,
    onEditClock: () -> Unit,
) {
    if (slot == null) return
    val colors = MiuixTheme.colorScheme
    val times = UiPrefs.periodTimes
    val clock = PeriodClock.label(times, slot.periodStart, slot.periodEnd)
    val tabular = MiuixTheme.textStyles.main.copy(fontFeatureSettings = Type.tabular)
    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.width(5.dp).height(34.dp).clip(CircleShape).background(colors.primary))
            Text(
                text = slot.courseName.ifBlank { AppI18n.s(R.string.i18n_main_0413) },
                fontSize = Type.displayTitle,
                fontWeight = Type.weightTitle,
                color = colors.onBackground,
                maxLines = 2,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(colors.onBackground.copy(alpha = 0.06f))
                    .clickable(onClickLabel = AppI18n.s(R.string.i18n_main_0414), onClick = onClose)
                    .semantics { contentDescription = AppI18n.s(R.string.i18n_main_0414) },
                contentAlignment = Alignment.Center,
            ) {
                Text("×", fontSize = Type.title, color = colors.onBackground)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DetailInfo(AppI18n.s(R.string.i18n_main_0415), clock ?: listOf(slot.slotLabel, slot.periodLabel).filter { it.isNotBlank() }.joinToString(" · "), tabular, Modifier.weight(1f))
            DetailInfo(AppI18n.s(R.string.i18n_main_0416), "${slot.dayLabel} · ${slot.periodLabel}", tabular, Modifier.weight(1f))
        }
        if (clock == null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(AppI18n.s(R.string.i18n_main_0417), fontSize = Type.caption, color = colors.onSurfaceVariantSummary, modifier = Modifier.weight(1f))
                Text(AppI18n.s(R.string.i18n_main_0418), fontSize = Type.caption, color = colors.primary,
                    modifier = Modifier.clip(CircleShape).clickable(onClickLabel = AppI18n.s(R.string.i18n_main_0418), onClick = onEditClock).padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }
        if (slot.room.isNotBlank() || slot.teacher.isNotBlank()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (slot.room.isNotBlank()) DetailInfo(AppI18n.s(R.string.i18n_main_0419), slot.room, null, Modifier.weight(1f))
                if (slot.teacher.isNotBlank()) DetailInfo(AppI18n.s(R.string.i18n_main_0420), slot.teacher, null, Modifier.weight(1f))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DetailInfo(AppI18n.s(R.string.i18n_main_0421), slot.weekLabel, tabular, Modifier.weight(1f))
            if (slot.statusLabel.isNotBlank()) DetailInfo(AppI18n.s(R.string.i18n_main_0422), slot.statusLabel, null, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DetailInfo(label: String, value: String, style: TextStyle?, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    Column(modifier) {
        Text(label, fontSize = Type.micro, color = colors.onSurfaceVariantSummary)
        Text(value, fontSize = Type.summary, fontWeight = Type.weightBody, color = colors.onBackground,
            style = style ?: TextStyle.Default, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp))
    }
}

/**
 * 日程 / 整周：板子是「左边今天几号几门课，右边两颗小胶囊」。
 *
 * 不用 Miuix `TabRow`：它帶水平嵌套滚动，會和這頁左右滑切板塊打架。
 */
@Composable
private fun DayModeSwitch(
    label: String,
    /** 第二档：日期 + 节数，板上是 10.5px/--sub。 */
    meta: String,
    firstLabel: String,
    weekMode: Boolean,
    onFirst: () -> Unit,
    onWeek: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 板 `.dayhead .l{display:flex;align-items:baseline;gap:8px}`：
        // 周几与「日期 · N 门课」在**同一行**（基线对齐），不是上下两行 ——
        // 拆成两行会把标题下面撑出 37 CSS 的间隙（板 29），整屏第一块就往下坠。
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                text = label,
                // 板 `.dayhead h3{font-size:17px;font-weight:740;letter-spacing:-.02em}` ⇒ 15sp
                fontSize = Type.body,
                fontWeight = Type.weightTitle,
                letterSpacing = (-0.02).em,
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    // 板 `.dayhead .n{font-size:10.5px;color:var(--sub)}` ⇒ 9.3sp
                    fontSize = Type.caption,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        val selectorWidth = when (maxOf(firstLabel.length, AppI18n.s(R.string.i18n_main_0185).length)) {
            in 0..2 -> 112.dp
            in 3..4 -> 140.dp
            else -> 156.dp
        }
        ScheduleNoticeSelector(
            items = listOf(false to firstLabel, true to AppI18n.s(R.string.i18n_main_0185)),
            selected = weekMode,
            onSelected = { showWeek -> if (showWeek) onWeek() else onFirst() },
            modifier = Modifier.width(selectorWidth),
            selectOnIndicatorTap = true,
        )
    }
}

@Composable
private fun TimetableEmpty(label: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        com.muyao.wanzaihyperos.ui.design.ai.AiBall(
            state = com.muyao.wanzaihyperos.ui.design.ai.AiBallState.Curious,
            diameter = 88.dp, castShadow = false,
            stateDescription = AppI18n.f(R.string.i18n_main_0423, label),
        )
        Text(label, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = Type.secondary)
    }
}

@Composable
private fun WeekNavButton(
    label: String,
    desc: String,
    /** true = 这一枚是「上一周」，箭头要水平翻面。 */
    backwards: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    // 2026-11-07 按 `screens/timetable.png` 复刻：稿上这两枚箭头**没有描边圆**，
    // 就是两颗宽 7~8px、颜色 (81,86,98) 的裸箭头，与「回到今天」同一条水平线居中。
    // 旧版是 23dp 圆环 + 11dp 图标（板 `.week-nav .chev span{26px;border:1px solid}`），
    // 三个元素一起看像一组按钮，比稿重一整档。
    // 视觉是裸箭头，**触区仍有 44dp**（§4.2「视觉与触区分开」）：外层 Box 撑 44dp 高、
    // 左右各 6dp，内层才画 12dp 的箭头。命中空间不与「回到今天」重叠 ——
    // 「回到今天」自己是独立的 clickable 节点、且左右各留 10dp 内衬。
    Box(
        modifier = Modifier
            .height(44.dp)
            .width(28.dp)
            .scheduleNoticeClick(onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // 板上只有一颗 `#i-chev`（朝右）。往左那枚**同一字形水平翻面**，
        // 不另画第二个图标 —— 左右长得不一样是常见的错。
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.ic_board_chev),
            contentDescription = null,
            tint = colors.onSurfaceVariantSummary,
            modifier = Modifier
                .size(12.dp)
                .scale(scaleX = if (backwards) -1f else 1f, scaleY = 1f)
                .semantics { contentDescription = desc },
        )
    }
}

/** 投影时长（秒）：热调键 `wz_fling_ms` 优先，缺省回落到老常量（B4-15②）。 */
internal fun flingSeconds(): Float =
    (com.muyao.wanzaihyperos.ui.design.liquid.GlassTuning.flingProjectionMs / 1000f)
        .coerceIn(0.02f, 0.40f)

/**
 * 抬手速度的取窗（毫秒）：**最近这段窗内首尾差 ÷ dt**，样本不足 3 个 ⇒ 0。
 *
 * ## ★ 为什么不用 `VelocityTracker`（第 3 轮真机审计 Block 头条）
 *
 * Compose 的 Lsq2 估计器有效窗只有 **40ms / 最少 3 个样本**，而且它要求调用方**不要把 UP 喂进去**
 * （UP 的位置 = 最后一次 move 的位置，是个**零位移的重复点**；官方实现里 UP 走
 * `changedToUp` 分支、不 add 数据点，UP 距最后 move 超 40ms 还会整窗作废）。
 * 我上一轮为了"抢到之前的 move 也要进窗"改成自己 `addPosition` 每事件都喂 ⇒ 把这条保护拆了，
 * 真机上的后果是**符号反了**：手指抬手真速度 −1350 px/s（向左），估计器给出 +975 px/s（向右），
 * `projected = −149 + 975×0.11 = −41.8`（阈值 110.4 的 38%）⇒ **一次快甩不翻天**，
 * 而且条子抬手后"被吸回去"而不是"被甩出去"。
 *
 * 换成"最近 80ms 首尾差"之后：符号永远与手指一致（首尾两点都是手指自己的位置）、
 * 稀疏事件下**明确返回 0**（按纯位置判定），而不是被一个病态拟合硬凑出一个数。
 * 60~100ms 这个窗宽是第 3 轮审计给的口径（"放宽到 60–100ms"），取中值 80ms。
 */
internal fun releaseWindow(
    samples: List<Pair<Long, Float>>,
    nowMs: Long,
    windowMs: Long = com.muyao.wanzaihyperos.ui.design.liquid.GlassTuning.stripWindowMs.toLong().coerceIn(20L, 400L),
): List<Pair<Long, Float>> =
    samples.filter {
        // B4-15②：窗宽走热调键 `wz_strip_win_ms`（默认 80ms；测试可传显式值）
        nowMs - it.first <= windowMs
    }

internal fun releaseVelocityOf(
    samples: List<Pair<Long, Float>>,
    nowMs: Long,
    windowMs: Long = com.muyao.wanzaihyperos.ui.design.liquid.GlassTuning.stripWindowMs.toLong().coerceIn(20L, 400L),
): Float {
    val win = releaseWindow(samples, nowMs, windowMs)
    if (win.size < 3) return 0f
    val (t0, x0) = win.first()
    val (t1, x1) = win.last()
    val dtMs = t1 - t0
    if (dtMs <= 0L) return 0f
    return (x1 - x0) / (dtMs / 1000f)
}

/** Seven date tabs preserve the agenda action even when the visible day is selected again. */
@Composable
private fun WeekDateStrip(
    monday: LocalDate,
    selected: Int,
    today: Int,
    dotsFor: (Int) -> Int,
    onSelect: (Int) -> Unit,
) {
    val colors = GlasmioTheme.colors
    val dates = remember(monday) { (1..7).associateWith { monday.plusDays((it - 1).toLong()) } }
    val dotsByDay = dates.keys.associateWith(dotsFor)
    ScheduleNoticeSelector(
        items = dates.map { (day, date) ->
            day to buildString {
                if (day == today) append(AppI18n.s(R.string.i18n_main_0424))
                append(AppI18n.f(R.string.i18n_main_0425, date.monthValue, date.dayOfMonth, DAY_WEEK[day - 1]))
            }
        },
        selected = selected,
        onSelected = onSelect,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        height = 68.dp,
        selectOnIndicatorTap = true,
        itemContent = { day, isSelected ->
            val date = dates.getValue(day)
            val isToday = day == today
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(DAY_LABELS[day - 1], fontSize = Type.micro, color = colors.secondaryContent)
                Spacer(Modifier.height(3.5.dp))
                Text(
                    text = date.dayOfMonth.toString(),
                    fontSize = Type.body,
                    fontWeight = if (isSelected || isToday) Type.weightTitle else Type.weightBody,
                    color = if (isToday && !isSelected) colors.accent else colors.content,
                    style = TextStyle(fontFeatureSettings = Type.tabular),
                    maxLines = 1,
                )
                Spacer(Modifier.height(4.4.dp))
                Row(
                    modifier = Modifier.height(3.5.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.2.dp),
                ) {
                    repeat(dotsByDay.getValue(day)) {
                        Box(Modifier.size(2.6.dp).background(colors.secondaryContent, CircleShape))
                    }
                }
            }
        },
    )
}

/** 日程裡的日標題：一條短豎線 + 星期，和下面的課卡屬於同一組。 */
@Composable
private fun AgendaDayHeader(label: String, isToday: Boolean) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 0.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    if (isToday) colors.primary
                    else colors.onSurfaceVariantSummary.copy(alpha = 0.35f)
                ),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = Type.summary,
            fontWeight = Type.weightTitle,
            color = if (isToday) colors.primary else colors.onBackground,
        )
    }
}

/**
 * 一堂課的一行（「按天日程」排版，v2.1 稿的 `.course-row`）。
 *
 * 版面照稿 `style.css:107-114`：左邊固定一列時刻（上行粗黑、下行淡灰），
 * 中間是課名 + 「教室 · 老師」+ 「01-02 節」三行，右邊一顆 `›`。
 * 課名左邊那條 2dp 的淡紫灰豎線 [AgendaSpine] 是這一行唯一的裝飾。
 *
 * ⚠️ 整行可點（2026-11-07 起）：稿上右側那顆 `›` 不是裝飾，它承諾了「點進去看詳情」。
 * 所以這一行的點擊走的是**和網格版點格子同一條路徑** —— `onOpen(slot, 那一行的真實矩形)`
 * 交給上層的 `picked` + `SlotZoomOverlay`，從手指點的位置放大出來。
 * 以前這裡刻意不給點擊，是因為那時沒有詳情入口；現在有了，`›` 就不是騙人的箭頭。
 *
 * 用不透明的紙面而不是玻璃：這一頁下面沒有可採樣的 backdrop，
 * 玻璃會退化成實底，等於白多一層合成。
 *
 * ⚠️ 時刻只顯示 `PeriodClock.startOf` 算得出來的那一頭，算不出就留白 ——
 * 「現在」也一樣，起止兩頭缺一頭就不標：編一個下課時間會讓他把已下課的課當成還在教室。
 */
@Composable
private fun CourseCell(
    slot: TronScheduleSlot,
    isToday: Boolean,
    onOpen: (TronScheduleSlot, Rect) -> Unit = { _, _ -> },
) {
    val colors = MiuixTheme.colorScheme
    val times = UiPrefs.periodTimes
    val start = PeriodClock.startOf(times, slot.periodStart)
    val end = PeriodClock.endOf(times, slot.periodEnd)
    val ongoing = isToday && isOngoing(start, end)
    // 稿上第三行是「01-02 节」：两位补零 + 短横线，不是「第3-4节」。
    val span = buildString {
        append(AppI18n.s(R.string.i18n_main_0426).format(slot.periodStart, slot.periodEnd))
        // 上午/下午/晚上是来源给的时段，稿上没有它的位置；有就接在后面，没有就不占位
        //（空字段不写「—」冒充「学校说没有」）。
        if (slot.slotLabel.isNotBlank()) append(" · ").append(slot.slotLabel)
    }
    // 稿上第二行是「理二 302 · 陈老师」——**教室在前**。先看在哪间教室，再看谁上。
    val meta = listOf(slot.room, slot.teacher)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    val tabular = MiuixTheme.textStyles.main.copy(fontFeatureSettings = Type.tabular)
    var cellRect by remember { mutableStateOf<Rect?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp)
            // 稿 `.course-info{border-left:2px solid #8894be;padding-left:12px}`：
            // 课名左边这条 **2dp 的淡紫灰竖线**是整行的结构线，不是分隔线 ——
            // 它把「几点」和「上什么」分开，并且跟着文字一起长高（画在 size.height 上）。
            .drawBehind {
                val x = (AgendaPeriodWidth + 7.dp).toPx()
                drawLine(
                    color = AgendaSpine,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 2.dp.toPx(),
                )
            }
            .onGloballyPositioned { c ->
                cellRect = Rect(
                    offset = c.positionInRoot(),
                    size = Size(c.size.width.toFloat(), c.size.height.toFloat()),
                )
            }
            .clickable(onClickLabel = AppI18n.f(R.string.i18n_main_0427, slot.courseName.ifBlank { AppI18n.s(R.string.i18n_main_0428) })) {
                onOpen(slot, cellRect ?: Rect.Zero)
            },
        verticalAlignment = Alignment.Top,
    ) {
        // 稿上左列是「08:00 / 09:35」两行：上课粗黑、下课淡灰。
        Column(modifier = Modifier.width(AgendaPeriodWidth).padding(end = 4.dp)) {
            Text(
                text = start ?: slot.periodLabel,
                fontSize = Type.caption,
                fontWeight = Type.weightTitle,
                color = colors.onBackground,
                style = tabular,
                maxLines = 1,
            )
            if (end != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = end,
                    fontSize = Type.caption,
                    // v4：不用透明度造灰。原来 0.75 合成出 #949087，对卡 3.10:1，10sp 小字不合格。
                    color = if (colors.background.luminance() < 0.5f) Tone.quietDark else Tone.quiet,
                    style = tabular,
                    maxLines = 1,
                )
            }
        }
        // 稿 `.course-info{padding-left:12px}`：竖线到课名 12dp。
        Column(modifier = Modifier.weight(1f).padding(start = 19.dp)) {
            Text(
                text = slot.courseName.ifBlank { AppI18n.s(R.string.i18n_data_sched_0011) },
                fontSize = Type.bodyEmphasis,
                fontWeight = Type.weightTitle,
                color = colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = meta,
                    fontSize = Type.caption,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = span,
                fontSize = Type.caption,
                color = colors.onSurfaceVariantSummary,
                style = tabular,
                maxLines = 1,
            )
        }
        // 稿上右侧是一颗 `›`。这不是装饰：整行真的可以点（点开就是那一格的详情放大层，
        // 与网格版点格子同一条路径），所以这里给箭头是有依据的。
        when {
            ongoing -> {
                Box(
                    modifier = Modifier
                        .padding(start = 8.dp, top = 2.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = AppI18n.s(R.string.i18n_main_0190),
                        fontSize = Type.caption,
                        fontWeight = Type.weightTitle,
                        color = colors.primary,
                        maxLines = 1,
                    )
                }
            }

            slot.statusLabel.isNotBlank() -> Text(
                text = slot.statusLabel,
                fontSize = Type.caption,
                fontWeight = Type.weightBody,
                color = colors.error,
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp, top = 2.dp),
            )

            else -> Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_board_chev),
                contentDescription = null,
                tint = colors.onSurfaceVariantSummary.copy(alpha = 0.7f),
                modifier = Modifier
                    .padding(start = 8.dp, top = 4.dp)
                    .size(10.dp),
            )
        }
    }
}

/**
 * 日程左側節次列的固定寬度。
 *
 * 「第10-11节」在 12sp + tnum 下真机量到 210px（560dpi ⇒ 60dp）；
 * 上一版 66dp − 6dp 留白恰好只剩 60dp，`maxLines=1` 没有省略号 ⇒
 * 「节」被从右边切掉（2026-10-21 真机截图）。
 * 现在 76dp − 4dp = 72dp，留 12dp 余量；课名那一列仍有两百多 dp，不会挤成竖条。
 */
private val AgendaPeriodWidth = 42.dp

/**
 * 日程每行課名左邊那條豎線的顏色（稿 `style.css:111 .course-info{border-left:2px solid #8894be}`）。
 *
 * ⚠️ 這是**結構線**，不是分隔線：它把「幾點」和「上什麼」分開，寬度 2dp，跟著文字長高。
 * 色值直接照稿抄 —— 它不是主題色（比 `primary` 淡得多），換主題時不該跟著變，
 * 所以不從 `colors.primary` 派生。深色模式下這枚偏亮的紫灰仍壓得住暗卡面（對 #222837 約 4:1），
 * 不需要另配一枚暗色值。
 */
private val AgendaSpine = Color(0xFF8894BE)

/**
 * 「現在正在上」= 起止時刻都算得出來，且本地時間落在 [start, end) 裡。
 * 任何一頭未知都回 false（**不知道就不標**，不猜）。
 */
private fun isOngoing(start: String?, end: String?): Boolean {
    val from = start?.let { runCatching { java.time.LocalTime.parse(it) }.getOrNull() } ?: return false
    val to = end?.let { runCatching { java.time.LocalTime.parse(it) }.getOrNull() } ?: return false
    val now = java.time.LocalTime.now()
    return !now.isBefore(from) && now.isBefore(to)
}

private val DAY_LABELS: List<String> get() = listOf(AppI18n.s(R.string.i18n_main_0429), AppI18n.s(R.string.i18n_main_0430), AppI18n.s(R.string.i18n_main_0431), AppI18n.s(R.string.i18n_main_0432), AppI18n.s(R.string.i18n_main_0433), AppI18n.s(R.string.i18n_main_0434), AppI18n.s(R.string.i18n_main_0435))

private val DAY_WEEK: List<String> get() = listOf(AppI18n.s(R.string.i18n_data_sched_0019), AppI18n.s(R.string.i18n_data_sched_0020), AppI18n.s(R.string.i18n_data_sched_0021), AppI18n.s(R.string.i18n_demo_0272), AppI18n.s(R.string.i18n_data_sched_0022), AppI18n.s(R.string.i18n_data_sched_0023), AppI18n.s(R.string.i18n_data_sched_0024))

/**
 * 「回到今天」那颗药丸上的字。
 *
 * 判据只有一条：**药丸上的字必须等于按下去会看到的那一天**。
 * 按下去的动是 `selectedDay = today.dayOfWeek.value`，所以结果永远是
 * 「今天」（还在本周）或「今天这个星期几」（翻到别的周时，看到的是那一周的同一个星期几）。
 *
 * 2026-10-31 真机：周六进课表，`selectedDay` 被夹成 5，药丸上写「周五」，
 * 按下去却切到周六（`today = 6`）—— 字和事对不上。标签跟着**动作**走，不跟着当前选中走。
 */
internal fun dayPillLabel(todayDow: Int, weekOffset: Int): String =
    if (weekOffset == 0) AppI18n.s(R.string.i18n_jw_0042) else DAY_WEEK[todayDow.coerceIn(1, 7) - 1]

/**
 * 一塊課上的「幾點」那行。
 *
 * ★ 三級優先，且**最後一級是空字符串**（业主 2026-10-19：「你课表和时间对不上」）：
 *
 * 1. 他在「設定 → 節次時間」填過的時間（`10:00-11:40`）—— 這是唯一能精確到點的來源；
 * 2. 沒填時退回**學校自己標的時段**（教务表左列的「上午/下午/晚上」，真機取證：
 *    正方那一欄只有時段分組，`docs/B22-JW-CELL-HTML.txt` 裡學校給的 11 個具名欄位
 *    就沒有一個是「幾點」）；
 * 3. 兩個都沒有 ⇒ 這一行不出現。
 *
 * 為什麼寧可不寫也不給個默認時間：**編一個時間就是造數據**，
 * 而學生按編出來的時間去上課是要遲到的。
 */
private fun clockLine(slot: TronScheduleSlot): String {
    val times = UiPrefs.periodTimes
    return PeriodClock.label(times, slot.periodStart, slot.periodEnd) ?: slot.slotLabel
}

/**
 * 「課表上沒有幾點」這件事要**在課表上能解決**，不是讓他自己去設定里找。
 *
 * 判據用「本週visible的課裡，有沒有任何一塊能算出時間」——
 * 不是「填沒填過」：填了 1-4 節但本週有第 8-9 節的課，那一塊仍然不知道幾點，
 * 而那句「已填 4 节」會讓他以為設定了卻還是對不上（這正是這次抱怨的形態）。
 */
@Composable
private fun ClockHint(slots: List<TronScheduleSlot>, onOpen: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val times = UiPrefs.periodTimes
    val noClock = slots.count { slot ->
        PeriodClock.label(times, slot.periodStart, slot.periodEnd) == null
    }
    if (noClock == 0) return
    // 板子上没有这张卡的位置：压成一行，只在真的有课缺时间时出现。
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dims.containerCorner))
            .background(colors.onBackground.copy(alpha = 0.05f))
            .clickable(onClickLabel = AppI18n.s(R.string.i18n_main_0418)) { onOpen() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = AppI18n.f(R.string.i18n_main_0436, noClock),
            style = TextStyle(fontFeatureSettings = Type.tabular),
            fontSize = Type.caption,
            fontWeight = Type.weightBody,
            color = colors.onBackground,
            modifier = Modifier.weight(1f),
        )
        Text(
            // 学校日历那份已经盖住了绝大多数课块（`SchoolPeriods`）；
            // 这里只针对**两头都查不到**的那种（例如第 12 节上的课）。
            text = AppI18n.s(R.string.i18n_main_0437),
            fontSize = Type.caption,
            color = colors.primary,
        )
    }
}


internal object ZoomMotion {
    /** At the source endpoint only the original course cell is visible. */
    const val ENTER_ALPHA_FLOOR = 0f

    /** 退场最后这一段路程把不透明度收到 0（占整段轨迹的比例）。 */
    const val EXIT_FADE_SPAN = 0.25f

    fun scaleAt(s0: Float, t: Float): Float = s0 + (1f - s0) * t

    @Suppress("UNUSED_PARAMETER")
    fun alphaAt(t: Float, closing: Boolean): Float =
        (if (t.isFinite()) t else 0f).coerceIn(0f, 1f).let { p ->
            val phase = (p / EXIT_FADE_SPAN).coerceIn(0f, 1f)
            phase * phase * (3f - 2f * phase)
        }

    /** 退场用的时间曲线：弹簧或者（关掉动效时）一段短淡出，不是零。 */
    fun exitSpec(canMove: Boolean): androidx.compose.animation.core.AnimationSpec<Float> =
        if (canMove) {
            androidx.compose.animation.core.spring(
                dampingRatio = com.muyao.wanzaihyperos.ui.design.Motion.OVERLAY_OUT_DAMPING,
                stiffness = com.muyao.wanzaihyperos.ui.design.Motion.OVERLAY_OUT_STIFFNESS,
            )
        } else {
            androidx.compose.animation.core.tween(com.muyao.wanzaihyperos.ui.design.Motion.FAST_MS)
        }
}

/**
 * 点格子后就地放大的详情层。
 *
 * 三条硬要求（都来自实测，不是审美偏好）：
 * 1. 起点必须是**那一格的真实矩形**。写死一个比例的话，撞课那一列、翻到别的周、
 *    真机 font_scale 1.15 之后都对不上，看起来像从屏幕中间弹出来（业主原话「生硬」）。
 * 2. 只能缩放 + 位移，不能改布局：把 content 换成另一套排版会在动画中途跳一下。
 * 3. 关掉动效时降级为一次短淡入，**不是零**（动效标准第 3 条：减少动效 ≠ 没有动效）。
 */
@Composable
internal fun SlotZoomOverlay(
    slot: TronScheduleSlot,
    anchor: Rect?,
    pageOrigin: Offset,
    closing: Boolean = false,
    onClose: () -> Unit,
    onClosed: () -> Unit = {},
    modifier: Modifier = Modifier,
    backEnabled: Boolean = true,
    onEditClock: () -> Unit = {},
) {
    val motion = com.muyao.wanzaihyperos.ui.design.rememberMotion()
    val haptics = com.muyao.wanzaihyperos.ui.design.rememberHaptics(
        enabled = com.muyao.wanzaihyperos.ui.design.rememberHapticsEnabled(
            androidx.compose.ui.platform.LocalContext.current,
        ),
    )
    val progress = com.muyao.wanzaihyperos.ui.design.rememberLocalReveal(
        expanded = !closing,
        enabled = backEnabled,
        predictive = UiPrefs.themeCustomization.predictiveBack,
        onClose = onClose,
        onClosed = onClosed,
    )
    var panelRect by remember { mutableStateOf<Rect?>(null) }
    val surfaceColor = MiuixTheme.colorScheme.surface
    LaunchedEffect(slot) { haptics.tick() }
    val revealPath = remember { Path() }
    Box(modifier.fillMaxSize().semantics { paneTitle = AppI18n.s(R.string.i18n_net_0050) }) {
        // 中部加深、上下渐隐，避免状态栏和底栏处出现硬切分界。
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val p = progress.value.coerceIn(0f, 1f)
                    drawRect(Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.5f to Color.Black.copy(alpha = 0.26f * p),
                        1f to Color.Transparent,
                        startY = 0f,
                        endY = size.height,
                    ))
                }
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                )
                .clearAndSetSemantics {},
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dims.screenH)
                .align(Alignment.Center)
                .onGloballyPositioned { c ->
                    panelRect = Rect(
                        offset = c.positionInRoot() - pageOrigin,
                        size = Size(c.size.width.toFloat(), c.size.height.toFloat()),
                    )
                }
                .drawWithContent {
                    val target = panelRect
                    val from = anchor
                    val t = progress.value
                    // 载体 + 裁切（共享过渡只动外框，**文字保持原排版**）：
                    // graphicsLayer scaleX/Y 会把整卡连字一起拉伸，动画途中字号忽大忽小（实测）。
                    val frame =
                        if (motion.canMove && target != null && from != null && from.width > 1f && target.width > 1f)
                            motionRevealRect(
                                from.translate(-pageOrigin.x, -pageOrigin.y).translate(-target.left, -target.top),
                                Rect(0f, 0f, size.width, size.height),
                                t,
                            )
                        else null
                    val radius = if (motion.canMove && frame != null) {
                        (12f + 14f * t.coerceIn(0f, 1f)).dp
                    } else 26.dp
                    val rect = frame ?: Rect(0f, 0f, size.width, size.height)
                    val outline = com.kyant.capsule.ContinuousRoundedRectangle(radius)
                        .createOutline(Size(rect.width, rect.height), LayoutDirection.Ltr, this)
                    val outlinePath = Path().apply {
                        when (outline) {
                            is Outline.Rectangle -> addRect(outline.rect)
                            is Outline.Rounded -> addRoundRect(outline.roundRect)
                            is Outline.Generic -> addPath(outline.path)
                        }
                    }
                    revealPath.rewind()
                    revealPath.addPath(outlinePath, Offset(rect.left, rect.top))
                    // 同一条连续圆角轮廓承载底色、正文裁切及柔和细描边。
                    translate(rect.left, rect.top) { drawOutline(outline, surfaceColor) }
                    clipPath(revealPath) { this@drawWithContent.drawContent() }
                    translate(rect.left, rect.top) {
                        drawOutline(
                            outline,
                            surfaceColor.copy(alpha = 0.24f),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
                .graphicsLayer { alpha = ZoomMotion.alphaAt(progress.value, closing) },
        ) {
            SlotDetailCard(slot = slot, onClose = onClose, onEditClock = onEditClock)
        }
    }
}

/**
 * 課表頁底部那三顆出口。
 *
 * 為什麼不用 Miuix 的 `TextButton`：它是 36dp 高、沒有描邊，而稿上這三顆是
 * **同寬、44dp、1dp 主色半透明描邊**的整行按钮（触区也要够 44dp）。
 * 改全局 TextButton 令牌会牵动 `DesignTokensTest`，所以就地画一个。
 */
@Composable
private fun TimetableFooterButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WanzaiTextButton(
        text = text,
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(48.dp),
    )
}
