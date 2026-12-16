package com.muyao.wanzaihyperos.ui.tronclass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.muyao.wanzaihyperos.data.tronclass.HomeworkRepository
import com.muyao.wanzaihyperos.data.tronclass.RollcallRepository
import com.muyao.wanzaihyperos.data.tronclass.TronFeedRepository
import com.muyao.wanzaihyperos.data.tronclass.TronHomeRepository
import com.muyao.wanzaihyperos.data.tronclass.TronMeRepository
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.GlobalPredictiveBack
import com.muyao.wanzaihyperos.ui.design.Motion
import com.muyao.wanzaihyperos.ui.design.SecondaryScaffold
import com.muyao.wanzaihyperos.ui.design.containerBackground
import com.muyao.wanzaihyperos.ui.design.predictiveBackTransform
import com.muyao.wanzaihyperos.ui.design.rememberMotion
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 「學在城院」的**外殼**：頂欄 + 三個板塊（我的課 / 動態 / 我的）。
 *
 * ## 2026-12-16 返回閃爍與佈局跳位修復（本輪）
 *
 * 舊版在 `sub != None` 時**整塊 `SecondaryScaffold` 提前 return 掉**，只留一條
 * 全屏 `homeContent`：於是「我的課」列表、標籤列、底部殼全部被卸載，返回時再
 * 重新掛載 —— 真機表現就是「閃一下回到上層 / 標籤列出現、列表整體跳位」。
 *
 * 現在改成兩層：
 * 1. **底層**：`SecondaryScaffold` + 標籤 + 列表**永遠在組合裡**，滾動位置、
 *    標籤選中、`SaveableStateProvider` 都原地保留；
 * 2. **上層**：二級頁（課程詳情 / 作業 / 簽到 / 課表 / 成員 / 資源 / 掃碼）作為
 *    **覆蓋層**壓在上面，用**單一進度**（[backProgress]）同時驅動進場與返回：
 *    頂欄返回鈕和系統預測返回都走同一條路徑，提交後不重播、取消可恢復。
 *
 * 覆蓋層自帶不透明底（`containerBackground`）「不露底」；返回動畫期間底層被
 * `hideFromAccessibility()` 隱藏、且有一層全屏 `clickable` 擋觸控，讀屏與手勢
 * 都不會漏到底層。
 *
 * ## 不可破壞
 * - `TronBackStack` 仍是唯一子頁狀態源；`SaveableStateProvider` 仍按 [TronSub.savedStateKey]
 *   保存每個子頁；
 * - 全域轉場（`RouteTransitions`）與業務層（各 Repository）本輪**未動**。
 */
@Composable
fun TronShellPage(
    homeRepository: TronHomeRepository,
    feedRepository: TronFeedRepository,
    meRepository: TronMeRepository,
    homeworkRepository: HomeworkRepository,
    homeworkDetailRepository: com.muyao.wanzaihyperos.data.tronclass.HomeworkDetailRepository,
    rollcallRepository: RollcallRepository,
    courseDetailRepository: com.muyao.wanzaihyperos.data.tronclass.CourseDetailRepository,
    scheduleRepository: com.muyao.wanzaihyperos.data.tronclass.ScheduleRepository,
    membersRepository: com.muyao.wanzaihyperos.data.tronclass.TronMembersRepository,
    resourcesRepository: com.muyao.wanzaihyperos.data.tronclass.TronResourcesRepository,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    /** 網頁版出口（學在城院原站）。 */
    onOpenWeb: () -> Unit,
) {
    // 目前選中的板塊。用 Int 而不是枚舉：標籤順序即索引。
    var tab by remember { mutableIntStateOf(TAB_HOME) }

    // 子頁堆疊仍是唯一子頁狀態源（同一個 TronBackStack）。
    var navigation by remember { mutableStateOf(TronBackStack()) }
    val sub = navigation.current

    val motion = rememberMotion()
    val scope = rememberCoroutineScope()

    // 覆蓋層是否在組合裡：sub 變成非 None 時掛上；關閉動畫跑完才卸載，
    // 這樣「提交」那一下不會因為瞬間卸載而重播/閃回。
    var overlayShowing by remember { mutableStateOf(sub != TronSub.None) }
    // 單一進度：0 = 完全打開（貼合），1 = 完全滑出。進場 1→0，返回 0→1。
    // 名稱保持 `backProgress`：既有回歸測試按這個字面量釘住 `predictiveBackTransform`。
    var backProgress by remember { mutableStateOf(0f) }
    var backEdge by remember { mutableIntStateOf(0) }
    val entry = remember { Animatable(1f) }
    var closingJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var isClosing by remember { mutableStateOf(false) }

    // 頁面級狀態保持器：底板塊與每個子頁共用同一個 holder，離開再回來位置不丟。
    val pageStates = androidx.compose.runtime.saveable.rememberSaveableStateHolder()

    /** 預測返回提交 / 一般系統返回：進度已在 1，直接出棧並卸載覆蓋層（不重播）。 */
    fun finishClose() {
        isClosing = false
        closingJob = null
        navigation = navigation.back()
        overlayShowing = false
        backProgress = 0f
    }

    /** 頂欄返回鈕：走同一條進度路徑 —— 動畫滑出後才出棧卸載。 */
    fun requestBack() {
        if (isClosing) return
        if (navigation.entries.size > 1) {
            // 巢狀子頁只回上一層，覆蓋層本身不卸載（不重播進場）。
            navigation = navigation.back()
            return
        }
        if (!motion.canMove) {
            finishClose()
            return
        }
        isClosing = true
        closingJob = scope.launch {
            try {
                entry.snapTo(backProgress)
                entry.animateTo(1f, tween(Motion.NORMAL_MS)) { backProgress = value }
                finishClose()
            } finally {
                isClosing = false
                closingJob = null
            }
        }
    }

    // 只在高亮這一層（棧深 ≤ 1）啟用預測返回；更深由下面的 BackHandler 快速出棧。
    GlobalPredictiveBack(
        enabled = sub != TronSub.None && navigation.entries.size <= 1 && !isClosing,
        onProgress = { progress, edge -> backProgress = progress; backEdge = edge },
        onBack = { finishClose() },
    )
    BackHandler(enabled = navigation.entries.size > 1) {
        navigation = navigation.back()
    }

    // 進場：新子頁掛上時把進度從 1 收回 0（滑入）；同層替換（作業→詳情等）保持打開。
    LaunchedEffect(sub) {
        if (sub == TronSub.None) {
            if (overlayShowing) {
                overlayShowing = false
                backProgress = 0f
            }
            return@LaunchedEffect
        }
        closingJob?.cancel()
        closingJob = null
        isClosing = false
        if (!overlayShowing) {
            overlayShowing = true
            if (!motion.canMove) {
                backProgress = 0f
                return@LaunchedEffect
            }
            backProgress = 1f
            entry.snapTo(1f)
            entry.animateTo(0f, tween(Motion.NORMAL_MS)) { backProgress = value }
        } else {
            // 同層替換：不要重播進場。
            backProgress = 0f
        }
    }

    Box(modifier.fillMaxSize()) {
        // ── 底層：永遠在組合裡 ──────────────────────────────────────────────
        Box(
            Modifier
                .fillMaxSize()
                .then(if (overlayShowing) Modifier.semantics { hideFromAccessibility() } else Modifier),
        ) {
            SecondaryScaffold(
                // 頂欄標題用板塊名（我的課 / 動態 / 我的），不是「學在城院」。
                title = TABS[tab].first,
                inlineFeedbackAnchored = tab == TAB_HOME,
                subtitle = TABS[tab].second,
                onBack = onExit,
                modifier = Modifier.fillMaxSize(),
                onRefresh = {
                    scope.launch {
                        runCatching {
                            when (tab) {
                                TAB_HOME -> homeRepository.refresh()
                                TAB_FEED -> feedRepository.refresh()
                                else -> meRepository.refresh()
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding()),
                ) {
                    com.muyao.wanzaihyperos.ui.design.SlidingChoiceRow(
                        labels = TABS.map { it.first },
                        selectedIndex = tab,
                        onSelect = { tab = it; navigation = TronBackStack() },
                        modifier = Modifier.padding(horizontal = Dims.screenH),
                    )

                    val contentModifier = Modifier.fillMaxSize()

                    when (tab) {
                        TAB_HOME -> pageStates.SaveableStateProvider(TAB_KEY_HOME) {
                            TronHomeSection(
                                repository = homeRepository,
                                onOpenRollcall = { navigation = navigation.open(TronSub.Rollcall) },
                                onOpenSchedule = { navigation = navigation.open(TronSub.Schedule) },
                                onOpenCourse = { course -> navigation = navigation.open(TronSub.Course(course)) },
                                onOpenScanner = { navigation = navigation.open(TronSub.Scanner) },
                                onOpenWeb = onOpenWeb,
                                modifier = contentModifier,
                            )
                        }

                        TAB_FEED -> pageStates.SaveableStateProvider(TAB_KEY_FEED) {
                            TronFeedContent(
                                repository = feedRepository,
                                onOpenWeb = onOpenWeb,
                                modifier = contentModifier,
                            )
                        }

                        else -> pageStates.SaveableStateProvider(TAB_KEY_ME) {
                            TronMeContent(
                                repository = meRepository,
                                onOpenResources = { navigation = navigation.open(TronSub.Resources) },
                                onOpenRollcall = { navigation = navigation.open(TronSub.Rollcall) },
                                onOpenWeb = onOpenWeb,
                                modifier = contentModifier,
                            )
                        }
                    }
                }
            }
        }

        // ── 上層：二級頁覆蓋（單一進度 + 擋觸控 + 不露底）──────────────────
        if (overlayShowing) {
            val isDark = MiuixTheme.colorScheme.background.luminance() < .5f
            Box(Modifier.fillMaxSize()) {
                // 固定不動的觸控盾：位移期間底層也不能被點到。
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .predictiveBackTransform({ backProgress }, { backEdge })
                        .containerBackground(isDark),
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.muyao.wanzaihyperos.nav.LocalMorphContentAlpha provides { 1f },
                        com.muyao.wanzaihyperos.nav.LocalMorphContentScale provides { 1f },
                    ) {
                        pageStates.SaveableStateProvider(sub.savedStateKey()) {
                            TronSubContent(
                                sub = sub,
                                homeRepository = homeRepository,
                                homeworkRepository = homeworkRepository,
                                homeworkDetailRepository = homeworkDetailRepository,
                                rollcallRepository = rollcallRepository,
                                courseDetailRepository = courseDetailRepository,
                                scheduleRepository = scheduleRepository,
                                membersRepository = membersRepository,
                                resourcesRepository = resourcesRepository,
                                onBack = { requestBack() },
                                onNavigate = { navigation = navigation.open(it) },
                                onOpenWeb = onOpenWeb,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 標籤：(名稱, 副標題)。順序即索引。 */
private val TABS: List<Pair<String, String>> get() = listOf(
    AppI18n.s(R.string.i18n_net_0049) to AppI18n.s(R.string.i18n_tron_0323),
    AppI18n.s(R.string.i18n_tron_0324) to AppI18n.s(R.string.i18n_tron_0325),
    AppI18n.s(R.string.tab_mine) to AppI18n.s(R.string.i18n_tron_0326),
)

private const val TAB_HOME = 0
private const val TAB_FEED = 1
private const val TAB_ME = 2

private const val TAB_KEY_HOME = "tron-tab-home"
private const val TAB_KEY_FEED = "tron-tab-feed"
private const val TAB_KEY_ME = "tron-tab-me"
