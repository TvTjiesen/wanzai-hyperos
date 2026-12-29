package com.muyao.wanzaihyperos.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Rect

import com.muyao.wanzaihyperos.app.AppGraph
import com.muyao.wanzaihyperos.ui.AppUiState
import com.muyao.wanzaihyperos.ui.design.AppColors
import com.muyao.wanzaihyperos.ui.design.containerBackground
import com.muyao.wanzaihyperos.ui.home.HomePreviewSnapshotKey
import com.muyao.wanzaihyperos.ui.home.HomePreviewSnapshotStore
import com.muyao.wanzaihyperos.ui.home.colorAt
import com.muyao.wanzaihyperos.ui.design.Motion
import com.muyao.wanzaihyperos.ui.design.glass.GlassTheme
import com.muyao.wanzaihyperos.ui.design.glass.LocalBarMaterial
import com.muyao.wanzaihyperos.ui.design.liquid.GlassNavBar
import com.muyao.wanzaihyperos.ui.design.liquid.GlassNavItem
import com.muyao.wanzaihyperos.ui.design.liquid.GlassNavRail
import com.muyao.wanzaihyperos.ui.design.liquid.GlassTuning
import com.muyao.wanzaihyperos.ui.design.liquid.IosTopBar
import com.muyao.wanzaihyperos.ui.design.liquid.LocalLargeTitle
import com.muyao.wanzaihyperos.ui.design.liquid.LocalNavBarVisible
import com.muyao.wanzaihyperos.ui.design.liquid.LocalPageActive
import com.muyao.wanzaihyperos.ui.design.liquid.LocalPageChrome
import com.muyao.wanzaihyperos.ui.design.liquid.PageChrome
import com.muyao.wanzaihyperos.ui.main.pages.AppearancePage
import com.muyao.wanzaihyperos.ui.main.pages.AppsSectionPage
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.ui.main.pages.HomeSectionPage
import com.muyao.wanzaihyperos.ui.main.pages.NotifySectionPage
import com.muyao.wanzaihyperos.ui.main.pages.SettingsSectionPage
import com.muyao.wanzaihyperos.ui.main.pages.TimetableSectionPage
import io.github.neoruaa.glasmio.glass.render.backdrops.LayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCombinedBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import com.muyao.wanzaihyperos.ui.design.liquid.GlasmioSearchButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import com.muyao.wanzaihyperos.ui.main.pages.homeFreezeWhile

// Only the moving seam is softened. Pixels outside the edge band are unchanged.
private const val PAGE_EDGE_SHADER = """
uniform shader page;
uniform float edge;
uniform float radius;
half4 main(float2 pos) {
    float distanceToEdge = abs(pos.x - edge);
    half4 pixel = page.eval(pos);
    if (distanceToEdge >= 3.0 * radius) return pixel;
    float strength = 1.0 - smoothstep(0.0, 3.0 * radius, distanceToEdge);
    float2 dx = float2(strength * radius * (edge > 0.0 ? -1.0 : 1.0), 0.0);
    float2 dy = float2(0.0, strength * radius * 0.5);
    half4 blur = (pixel * 2.0 + page.eval(pos + dx) + page.eval(pos + dx * 0.5 + dy) + page.eval(pos + dx * 0.5 - dy)) * 0.2;
    return blur * (1.0 - 0.16 * strength);
}
"""

/**
 * 标准 HorizontalPager 统一拖动、底栏与外部选页，顶栏/底栏是固定的单实例兄弟节点。
 * 每个 page key 自有 Glasmio 录制层；只有 currentPage 发布采样源，dispose 按身份清理。
 * 页面业务只在 settled 且无遮挡时 active，邻页预组合不代表进入页面。
 */
@Composable
fun WanzaiMainShell(
    graph: AppGraph,
    uiState: AppUiState,
    onOpenApp: (com.muyao.wanzaihyperos.data.PortalApp) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSection: (MainSection) -> Unit,
    onOpenJw: () -> Unit,
    /** 課表頁頁尾「學在城院 · 本週 / 全部」（稿 v2.1 三顆出口之一）。 */
    onOpenTron: () -> Unit = {},
    onOpenTimetable: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenTodos: () -> Unit,
    onOpenSettings: () -> Unit,
    /** 首頁「簽到」磁貼：直接進簽到頁（掃碼/數字/自助）。 */
    onOpenRollcall: () -> Unit = {},
    /** 應用頁的掃一掃：全局入口，掃到網址開網頁、掃到簽到碼帶去簽到頁。 */
    onOpenScan: () -> Unit = {},
    /** 「設定 → 去重新登入」：真的把使用者送回登入頁。 */
    onOpenLogin: () -> Unit = {},
    /** 设置页「智慧公寓」那一行：跳到它自己的闸门页（只能他自己粘贴入口链接）。 */
    onOpenZhgy: () -> Unit = {},
    /** 设置页「数智体育」那一行：跳到它自己的闸门页（粘 token + 数字 userId）。 */
    onOpenSzty: () -> Unit = {},
    /** 设置页「关于」那一行：关于 + 开源许可页（B4-10）。 */
    onOpenAbout: () -> Unit = {},
    onOpenPreferences: () -> Unit = {},
    /** 设置页「支持开发者」（捐赠页）。 */
    onOpenDonate: () -> Unit = {},
    /** 设置页「问题反馈与诊断」。 */
    onOpenFeedback: () -> Unit = {},
    /** A10：外观页「调整照片取景」→ 取景页（点应用才落盘）。 */
    onOpenCrop: () -> Unit = {},
    /** B4-06：设置页「账号」二级页。 */
    onOpenAccounts: () -> Unit = {},
    /** 消息裡點一條：把它的 openurl 交給根導航開 WebView（Route.Web）。 */
    onOpenUrl: (String) -> Unit = {},
    /**
     * 消息裡點開一條之後標已讀。
     *
     * 不寫在這一行裡，是因為「標已讀」要網路、要重取未讀數，
     * 那是根導航（WanzaiRoot）的職責；頁面只管把 id 報上來。
     */
    onReadMessage: (String) -> Unit = {},
    onReadAllMessage: (String) -> Unit = {},
    /**
     * 首页卡片原位展开到详情路由的运动状态；根导航与首页共用。
     */
    onHomeMorphState: com.muyao.wanzaihyperos.nav.HomeMorphState? = null,
    /** 兼容宿主参数；底栏 badge 固定为 0。 */
    unreadCount: Int = 0,
    /** 返回栈深度：设置页的账号聚合行要按它重算（见 `SettingsSectionPage.refreshKey`）。 */
    navDepth: Int = 0,
    /** 根导航转场是否仍在运行：用于关闭动画收尾前维持底层冻结，避免顶栏模糊提前解冻闪烁。 */
    navTransitionRunning: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val maxIdx = MainSection.entries.size - 1
    val pagerState = rememberPagerState(initialPage = uiState.selectedTab.coerceIn(0, maxIdx)) { MainSection.entries.size }
    val section = pagerState.currentPage
    val selectionScope = rememberCoroutineScope()
    var selectionJob by remember { mutableStateOf<Job?>(null) }
    var selectionGeneration by remember { mutableIntStateOf(0) }
    var requestedPage by remember { mutableStateOf<Int?>(null) }
    var committedPage by remember { mutableIntStateOf(uiState.selectedTab.coerceIn(0, maxIdx)) }
    var consumedRequestRevision by remember { mutableStateOf(uiState.tabRequestRevision) }
    var notifiedPage by remember { mutableIntStateOf(uiState.selectedTab.coerceIn(0, maxIdx)) }
    val entryGate = remember { PageEntryGate() }
    val entryOwner by graph.accountRevision.collectAsState()
    val navHaptics = com.muyao.wanzaihyperos.ui.design.rememberHaptics()
    val windowLayout = com.muyao.wanzaihyperos.ui.design.LocalWanzaiWindowLayout.current

    /**
     * 「外觀」子頁：殼內全屏覆蓋層，**不是新路由**。
     *
     * 它只改這台手機怎麼顯示，不屬於任何板塊；蓋住底欄是刻意的
     * （否則他會以為還在板塊裡、卻點不動）。
     */
    var secondaryStack by rememberSaveable(
        stateSaver = listSaver<List<ShellSecondaryPage>, String>(
            save = { stack -> stack.map { it.name } },
            restore = { names ->
                names.mapNotNull { name -> ShellSecondaryPage.entries.firstOrNull { it.name == name } }
            },
        ),
    ) { mutableStateOf<List<ShellSecondaryPage>>(emptyList()) }
    fun openSecondary(page: ShellSecondaryPage, replaceTop: Boolean = false) {
        secondaryStack = (if (replaceTop) secondaryStack.dropLast(1) else secondaryStack) + page
    }
    fun closeSecondary(page: ShellSecondaryPage) {
        val index = secondaryStack.lastIndexOf(page)
        if (index >= 0) secondaryStack = secondaryStack.take(index)
    }
    var appearanceBackBlocked by remember { mutableStateOf(false) }
    var appearanceMorphOrigin by remember { mutableStateOf<Rect?>(null) }
    val searchActive = com.muyao.wanzaihyperos.ui.search.LocalSearchMotion.current?.origin != null
    LaunchedEffect(uiState.requestedShellOverlay) {
        when (uiState.requestedShellOverlay) {
            "appearance" -> {
                appearanceMorphOrigin = null
                openSecondary(ShellSecondaryPage.Appearance, replaceTop = true)
                uiState.requestedShellOverlay = null
            }
            "font" -> {
                openSecondary(ShellSecondaryPage.Font, replaceTop = true)
                uiState.requestedShellOverlay = null
            }
            "language" -> {
                openSecondary(ShellSecondaryPage.Language, replaceTop = true)
                uiState.requestedShellOverlay = null
            }
            "periods" -> {
                openSecondary(ShellSecondaryPage.Periods, replaceTop = true)
                uiState.requestedShellOverlay = null
            }
            "reminders" -> {
                openSecondary(ShellSecondaryPage.Reminders, replaceTop = true)
                uiState.requestedShellOverlay = null
            }
            else -> Unit
        }
    }
    val motion = com.muyao.wanzaihyperos.ui.design.rememberMotion()

    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val context = LocalContext.current
    val pageBrush = AppColors.pageBrush(isDark)
    val desktopWallpaper = UiPrefs.themeCustomization.useSystemWallpaper
    val pageBaseBackdrop = rememberCanvasBackdrop { if (!desktopWallpaper) drawRect(pageBrush) }

    fun selectPage(target: Int) {
        val page = target.coerceIn(0, maxIdx)
        val generation = ++selectionGeneration
        requestedPage = page
        selectionJob?.cancel()
        selectionJob = selectionScope.launch {
            try {
                if (motion.canMove) {
                    // Keep every tab change on one cancellable motion path. A fast tap from a
                    // non-adjacent tab must not fall through to an instant jump/flash.
                    pagerState.animateScrollToPage(page, animationSpec = spring(dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy, stiffness = 420f))
                } else {
                    pagerState.scrollToPage(page)
                }
            } finally {
                withContext(NonCancellable) {
                    if (generation == selectionGeneration) {
                        requestedPage = null
                    }
                }
            }
        }
    }
    DisposableEffect(Unit) { onDispose { selectionJob?.cancel() } }
    LaunchedEffect(uiState, pagerState, motion.canMove) {
        snapshotFlow { uiState.tabRequestRevision to uiState.selectedTab.coerceIn(0, maxIdx) }.collect { (revision, target) ->
            if (revision == uiState.tabRequestRevision && revision != consumedRequestRevision) {
                consumedRequestRevision = revision
                committedPage = target
                selectPage(target)
            }
        }
    }
    LaunchedEffect(pagerState, uiState) {
        snapshotFlow {
            (Triple(pagerState.settledPage, pagerState.isScrollInProgress, requestedPage) to selectionGeneration) to uiState.tabRequestRevision
        }.collect { (transition, revision) ->
            val (snapshot, generation) = transition
            val (settled, scrolling, pending) = snapshot
            if (!scrolling && pending == null && generation == selectionGeneration &&
                requestedPage == null && !pagerState.isScrollInProgress && pagerState.settledPage == settled &&
                revision == uiState.tabRequestRevision && revision == consumedRequestRevision &&
                uiState.selectedTab.coerceIn(0, maxIdx) == committedPage &&
                uiState.publishSettledTab(settled, revision)
            ) {
                committedPage = settled
                if (notifiedPage != settled) {
                    notifiedPage = settled
                    onOpenSection(MainSection.entries[settled])
                }
            }
        }
    }

    // ── 热调通道：进场读一次，之后靠 ContentObserver ───────────────
    var tuningVersion by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        if (GlassTuning.refresh(context)) tuningVersion++
        val closeable = GlassTuning.startObserving(context) { tuningVersion++ }
        onDispose { closeable.close() }
    }
    val veilBlurDp = remember(tuningVersion) { GlassTuning.veilBlurDp }
    val recorderOff = remember(tuningVersion) { GlassTuning.recorderOff >= 0.5f }

    val pageChromes = remember { MainSection.entries.map { PageChrome() } }
    val chrome = pageChromes[section]
    val baseOverlaysVisible = secondaryStack.isNotEmpty() || navDepth > 1 || navTransitionRunning
    val overlaysVisible = baseOverlaysVisible || searchActive
    BackHandler(enabled = navDepth == 1 && !overlaysVisible && section != 0) {
        uiState.selectedTab = 0
        selectPage(0)
    }

    // 未读角标只挂在「消息」那颗上（MainSection.Notify），其余恒 0。
    val barItems = remember(UiPrefs.themeCustomization.showNavigationBadges) {
        MainSection.entries.map {
            GlassNavItem(
                label = it.label,
                iconRes = it.iconRes,
                badge = 0,
            )
        }
    }

    // ★★★ 独立审计（v3 #12 第 2 轮 P0#1）：这层 `GlassTheme {}` **不传 material**，
    //   而它内部把 `LocalBarMaterial` 交出去时用的是 `material ?: BarMaterial.LIQUID`
    //   （`glass/GlassSurface.kt:255` 那一次 give）⇒ 内层胜出，把外壳以内（顶栏纱 / 四个板块 / 「此刻」卡 / 底栏）
    //   **全部覆写回常量 LIQUID** —— 我上一轮在 `AppTheme.kt` 接的那道线净效果 = 0。
    //   台账还纠正了我写在清单里的**错根因**：真实来路不是「`GlassTheme()` 全工程零调用」
    //   （`git show HEAD` 里它一直在调），而是「被 provide 成常量 LIQUID」。机理写错下一轮还会照错的修。
    //   现在显式把外层那份传进来（`AppTheme.kt` 里按 `UiPrefs.glassMode` 算好的那一份）。
    GlassTheme(material = LocalBarMaterial.current) {
        // 在场页面的采样层；底栏读它的 value（不是直接持有，避免两页抢一份）。
        val activeBackdrop = remember { mutableStateOf<LayerBackdrop?>(null) }
        val freezeShellUnderOverlay = baseOverlaysVisible ||
            (searchActive && com.muyao.wanzaihyperos.ui.search.LocalSearchMotion.current?.expanded == true)
        var luminanceSamplingEnabled by remember { mutableStateOf(!freezeShellUnderOverlay) }
        val chromeScrolling = chrome.scrolling
        val samplingPaused = freezeShellUnderOverlay || chromeScrolling || pagerState.isScrollInProgress
        LaunchedEffect(samplingPaused) {
            if (samplingPaused) {
                luminanceSamplingEnabled = false
            } else {
                kotlinx.coroutines.delay(120L)
                luminanceSamplingEnabled = true
            }
        }
        val combinedChromeBackdrop = activeBackdrop.value.takeIf { !recorderOff }
            ?.let { rememberCombinedBackdrop(pageBaseBackdrop, it) }
        val shellFreezeKey = Triple(section, UiPrefs.wallpaperRev, Triple(UiPrefs.glassMode, isDark, UiPrefs.containerStyle))
        val homeSnapshotLayer = rememberGraphicsLayer()
        val wallpaperReadyRev = HomePreviewSnapshotStore.wallpaperReadyRev.value
        val wallpaperReady = UiPrefs.wallpaperPreset != com.muyao.wanzaihyperos.ui.home.SkyPreset.ALBUM.id ||
            UiPrefs.themeCustomization.useSystemWallpaper ||
            com.muyao.wanzaihyperos.ui.home.cachedWallpaper(com.muyao.wanzaihyperos.ui.home.wallpaperFile(context)) != null
        val snapshotKey = HomePreviewSnapshotKey(
            appearance = UiPrefs.appearanceSnapshot(),
            wallpaperRevision = UiPrefs.wallpaperRev,
            wallpaperReadyRevision = wallpaperReadyRev,
        )
        val homeSnapshotMissing = HomePreviewSnapshotStore.bitmap.value == null ||
            HomePreviewSnapshotStore.key.value != snapshotKey
        val canCaptureHomeSnapshot = section == MainSection.Home.ordinal &&
            pagerState.settledPage == MainSection.Home.ordinal &&
            !pagerState.isScrollInProgress &&
            !chrome.scrolling &&
            requestedPage == null &&
            !overlaysVisible &&
            !freezeShellUnderOverlay &&
            wallpaperReady &&
            homeSnapshotMissing
        LaunchedEffect(snapshotKey, canCaptureHomeSnapshot) {
            if (!canCaptureHomeSnapshot) return@LaunchedEffect
            kotlinx.coroutines.delay(350L)
            val captured = runCatching {
                if (homeSnapshotLayer.size.width > 0 && homeSnapshotLayer.size.height > 0) {
                    homeSnapshotLayer.toImageBitmap()
                } else null
            }.getOrNull()
            if (captured != null && captured.width > 0 && captured.height > 0) {
                HomePreviewSnapshotStore.update(captured, snapshotKey)
            }
        }
        fun captureHomeSnapshotIfNeeded() {
            if (!canCaptureHomeSnapshot) return
            if (HomePreviewSnapshotStore.bitmap.value != null && HomePreviewSnapshotStore.key.value == snapshotKey) return
            val keyAtTap = snapshotKey
            selectionScope.launch {
                val captured = runCatching {
                    if (homeSnapshotLayer.size.width > 0 && homeSnapshotLayer.size.height > 0) {
                        homeSnapshotLayer.toImageBitmap()
                    } else null
                }.getOrNull()
                if (captured != null && captured.width > 0 && captured.height > 0) {
                    HomePreviewSnapshotStore.update(captured, keyAtTap)
                }
            }
        }

        Box(modifier = modifier.fillMaxSize()) {
            CompositionLocalProvider(
                io.github.neoruaa.glasmio.glass.render.LocalBackdropLuminanceSamplingEnabled provides luminanceSamplingEnabled,
            ) {
            Box(Modifier.fillMaxSize().homeFreezeWhile(freezeShellUnderOverlay, shellFreezeKey)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        if (canCaptureHomeSnapshot && size.width >= 1f && size.height >= 1f) {
                            homeSnapshotLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(homeSnapshotLayer)
                        } else {
                            drawContent()
                        }
                    },
            ) {
            // ── 顶栏：参考那份 IosTopBar（大标题 + 渐变纱 + 存活判定）──
            //
            // 折叠进度由页面写进 `chrome.progress`。本工程的页面目前还没接
            // （它们用的是 Miuix SmallTopAppBar），所以 progress 恒为 0 ⇒
            // 顶栏先以「大标题 + 无纱」的静止态呈现，结构先就位。
            // 接线清单见 docs/LOG.md T51。
            CompositionLocalProvider(
                LocalPageEntryGate provides entryGate,
                LocalPageEntryOwner provides entryOwner,
                LocalNavBarVisible provides true,
            ) {
                val customization = UiPrefs.themeCustomization
                val swipeEnabled = !overlaysVisible && customization.swipePages
                val crossAxis = customization.pagerGestureMode == com.muyao.wanzaihyperos.data.PagerGestureMode.CrossAxis
                val iosLike = customization.pagerGestureMode == com.muyao.wanzaihyperos.data.PagerGestureMode.IosLike
                val onSwipeStep by androidx.compose.runtime.rememberUpdatedState<(Int) -> Unit> { step ->
                    if (requestedPage == null && !pagerState.isScrollInProgress) {
                        val target = (pagerState.settledPage + step).coerceIn(0, maxIdx)
                        if (target != pagerState.settledPage) uiState.selectedTab = target
                    }
                }
                val crossAxisStep = remember { { step: Int -> onSwipeStep(step) } }
                HorizontalPager(
                    state = pagerState,
                    key = { MainSection.entries[it] },
                    beyondViewportPageCount = 1,
                    userScrollEnabled = swipeEnabled && !crossAxis,
                    flingBehavior = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapPositionalThreshold = if (iosLike) .35f else .5f,
                        snapAnimationSpec = if (iosLike) androidx.compose.animation.core.spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy, stiffness = Motion.OVERLAY_IN_STIFFNESS,
                        ) else androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
                    ),
                    overscrollEffect = null,
                    modifier = Modifier.fillMaxSize()
                        .padding(start = if (windowLayout.useNavigationRail) 92.dp else 0.dp)
                        .crossAxisPageSwipe(swipeEnabled && crossAxis, crossAxisStep),
                ) { s ->
                // 层与 page key 同寿命，不能让邻页共用录制对象。
                val pageBackdrop = rememberLayerBackdrop()
                val isCurrent = s == pagerState.currentPage
                val returnFrameReady = searchActive &&
                    com.muyao.wanzaihyperos.ui.search.LocalSearchMotion.current?.expanded == false
                // Keep pageBackdrop armed across card/overlay freeze (homeFreezeWhile + NavDisplay
                // already skip drawing Home while covered) so exiting a card never clears activeBackdrop
                // or resets the 2-frame warm-up (zero top-blur disappearance / zero white flash).
                val recordEnabled = !recorderOff && isCurrent && (!searchActive || returnFrameReady)
                val sampleReady = remember(pageBackdrop, recordEnabled) { mutableStateOf(false) }
                LaunchedEffect(pageBackdrop, recordEnabled) {
                    if (recordEnabled) {
                        withFrameNanos { }
                        withFrameNanos { }
                        sampleReady.value = true
                    }
                }
                LaunchedEffect(s, pageBackdrop, isCurrent, recordEnabled, sampleReady.value) {
                    if (isCurrent && recordEnabled && sampleReady.value) activeBackdrop.value = pageBackdrop
                    else if (activeBackdrop.value === pageBackdrop) activeBackdrop.value = null
                }
                DisposableEffect(pageBackdrop) {
                    onDispose {
                        if (activeBackdrop.value === pageBackdrop) activeBackdrop.value = null
                    }
                }

                // 「在场」按**这一份内容自己的板块**判：切换过渡期间，离场页的
                // pilot 必须停写 chrome.progress，否则两页会抢同一根顶栏。
                CompositionLocalProvider(
                    LocalPageActive provides (s == pagerState.settledPage && !pagerState.isScrollInProgress &&
                        (!overlaysVisible || returnFrameReady)),
                    LocalPageVisible provides (s == pagerState.settledPage && !pagerState.isScrollInProgress &&
                        (!overlaysVisible || returnFrameReady)),
                    LocalPageChrome provides pageChromes[s],
                    LocalLargeTitle provides MainSection.entries[s].label,
                ) {
                val softEdges = motion.canMove && !motion.highContrast && motion.glassIsTranslucent &&
                    UiPrefs.glassMode != "off" && customization.glassQuality != "off"
                val edgeShader = remember(softEdges) { if (softEdges) android.graphics.RuntimeShader(PAGE_EDGE_SHADER) else null }
                val edgeEffectCache = remember(edgeShader) {
                    object {
                        var lastEdge = Float.NaN
                        var lastRadiusStep = -1
                        var lastEffect: androidx.compose.ui.graphics.RenderEffect? = null
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = ((pagerState.currentPage - s) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                            val edgeFraction = (2f * kotlin.math.abs(pageOffset)).coerceAtMost(1f)
                            val radiusStep = (edgeFraction * 16f).toInt().coerceIn(0, 16)
                            clip = softEdges && pagerState.isScrollInProgress && edgeFraction > 0.002f
                            shape = if (clip) androidx.compose.foundation.shape.RoundedCornerShape((18f * edgeFraction).dp) else RectangleShape
                            val edgeX = if (pageOffset > 0f) size.width else 0f
                            renderEffect = if (!clip || edgeShader == null || radiusStep == 0) {
                                edgeEffectCache.lastEffect = null
                                null
                            } else {
                                if (radiusStep != edgeEffectCache.lastRadiusStep ||
                                    edgeX != edgeEffectCache.lastEdge || edgeEffectCache.lastEffect == null
                                ) {
                                    edgeShader.setFloatUniform("edge", edgeX)
                                    edgeShader.setFloatUniform("radius", (radiusStep / 16f) * 8f * density)
                                    edgeEffectCache.lastEffect = android.graphics.RenderEffect
                                        .createRuntimeShaderEffect(edgeShader, "page")
                                        .asComposeRenderEffect()
                                    edgeEffectCache.lastEdge = edgeX
                                    edgeEffectCache.lastRadiusStep = radiusStep
                                }
                                edgeEffectCache.lastEffect
                            }
                        }
                        .then(if (recordEnabled)
                            Modifier.layerBackdrop(pageBackdrop).trackBackdropPosition(pageBackdrop)
                        else Modifier)
                        // 背景必须在录制层内；Bare 保持让开，由消费端先铺根背景兜底。
                        .containerBackground(isDark),
                ) {
                    // 内容不留底部内距 —— 让列表一直滚到玻璃底下，否则玻璃背后永远是空白。
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (MainSection.entries[s]) {
                            MainSection.Home -> HomeSectionPage(
                                graph = graph,
                                onOpenJw = { onHomeMorphState?.open("Route.Jw"); onOpenJw() },
                                onOpenTimetable = onOpenTimetable,
                                onOpenTodos = { onHomeMorphState?.open("Route.TodoBoard"); onOpenTodos() },
                                onOpenMessages = onOpenMessages,
                                onOpenRollcall = { onHomeMorphState?.open("Route.Rollcall"); onOpenRollcall() },
                                onOpenAppearance = {
                                    captureHomeSnapshotIfNeeded()
                                    appearanceMorphOrigin = onHomeMorphState?.originBounds("quick-appearance")
                                    onHomeMorphState?.settled()
                                    openSecondary(ShellSecondaryPage.Appearance, replaceTop = true)
                                },
                                onOpenSzty = { onHomeMorphState?.open("Route.Szty"); onOpenSzty() },
                                onOpenScan = { onHomeMorphState?.open("Route.Scanner"); onOpenScan() },
                                onOpenSearch = { onHomeMorphState?.clearPending(); onOpenSearch() },
                                onOpenTron = { onHomeMorphState?.open("Route.TronHome"); onOpenTron() },
                                onOpenZhgy = { onHomeMorphState?.open("Route.Zhgy"); onOpenZhgy() },
                                onOpenApps = { uiState.selectedTab = MainSection.Apps.ordinal },
                                morphState = onHomeMorphState,
                                allowStatusBarIcons = navDepth <= 1,
                            )

                            MainSection.Timetable -> TimetableSectionPage(
                                graph = graph,
                                uiState = uiState,
                                onOpenJw = onOpenJw,
                                onOpenTron = onOpenTron,
                                morphState = onHomeMorphState,
                            )

                            MainSection.Notify -> NotifySectionPage(
                                graph = graph,
                                selectedFilter = uiState.notifyFilter,
                                onFilterChange = { uiState.notifyFilter = it },
                                listState = uiState.notifyListState,
                                listPositions = uiState.notifyListPositions,
                                onOpenRollcall = onOpenRollcall,
                                onOpenTodos = onOpenTodos,
                                onOpenUrl = onOpenUrl,
                                onRead = onReadMessage,
                                onReadAll = onReadAllMessage,
                                onOpenAccounts = onOpenAccounts,
                                morphState = onHomeMorphState,
                            )

                            MainSection.Apps -> AppsSectionPage(
                                graph = graph,
                                onOpenApp = onOpenApp,
                                onOpenSearch = onOpenSearch,
                                onOpenScan = onOpenScan,
                                morphState = onHomeMorphState,
                            )

                            MainSection.Settings -> SettingsSectionPage(
                                graph = graph,
                                uiState = uiState,
                                onOpenSettings = onOpenSettings,
                                onOpenLogin = onOpenLogin,
                                onOpenAppearance = {
                                    appearanceMorphOrigin = null
                                    openSecondary(ShellSecondaryPage.Appearance, replaceTop = true)
                                },
                                onOpenFont = {
                                     openSecondary(ShellSecondaryPage.Font, replaceTop = true)
                                 },
                                onOpenLanguage = {
                                     openSecondary(ShellSecondaryPage.Language, replaceTop = true)
                                 },

                                onOpenPeriods = { openSecondary(ShellSecondaryPage.Periods, replaceTop = true) },
                                onOpenReminders = { openSecondary(ShellSecondaryPage.Reminders, replaceTop = true) },
                                onOpenJw = onOpenJw,
                                onOpenZhgy = onOpenZhgy,
                                onOpenSzty = onOpenSzty,
                                // CJH52 的临时码要「在应用里打开一次网页」才激活，
                                // 所以那一行的「去哪登」就是切到应用板块。
                                onOpenApps = { uiState.selectedTab = MainSection.Apps.ordinal },
                                onOpenAbout = onOpenAbout,
                                onOpenPreferences = onOpenPreferences,
                                onOpenDonate = onOpenDonate,
                                onOpenFeedback = onOpenFeedback,
                                onOpenAccounts = onOpenAccounts,
                                refreshKey = navDepth,
                                morphState = onHomeMorphState,
                            )
                        }
                    }
                }
                }
            }
            }   // CompositionLocalProvider(LocalPageChrome …)

            // ── 固定顶栏：不参与分页位移 ──
            //
            // 搜索入口放在顶栏 `actions`（右上角）：上一版是浮在底栏上方的胶囊，
            // 业主反馈「放你这会误触」—— 它压在列表/课表内容上，滚动时手指正好划过。
            // 右上角那块本来就没有内容手势，折叠态与展开态也都在同一个位置。
            IosTopBar(
                title = if (section == 0) UiPrefs.themeCustomization.homeTitle.ifBlank { MainSection.entries[section].label } else MainSection.entries[section].label,
                chrome = chrome,
                canGoBack = false,
                onBack = {},
                backdrop = combinedChromeBackdrop,
                // 这一屏顶栏后面真正铺的色：首页是天空最上一站（浅色主题 × 夜航时它很暗），
                // 其它页是页面渐变最上一站 —— 都**不是**主题令牌。
                backdropColor = if (section == 0) {
                    com.muyao.wanzaihyperos.ui.home.skyLookOf(
                        com.muyao.wanzaihyperos.ui.home.SkyPreset.of(UiPrefs.wallpaperPreset),
                        java.time.LocalTime.now().hour,
                    ).colorAt(0f)
                } else {
                    com.muyao.wanzaihyperos.ui.design.AppColors.pageTopColor(
                        MiuixTheme.colorScheme.background.luminance() < 0.5f,
                    )
                },
                veilBlurDp = UiPrefs.themeCustomization.topBlur.toFloat(),
                actions = {
                    // 小球不在顶栏：业主 2026-10-25「小球不要单独一个图层，要与其他内容同层、
                    // 并且可以变化位置」⇒ 五页各自把球放进第一个区块标题的左边（[AiBallRow]），
                    // 跟着列表一起滚。顶栏只留搜索钮。
                    // 业主 2026-10-21：课表与应用的右上角不要搜索钮（那两页有页内入口）。
                    // 首页、消息保留。
                    // 业主 2026-10-25：「在设置页面也可以加上」⇒ 设置页也放进这颗。
                    if (MainSection.entries[section] == MainSection.Home ||
                        MainSection.entries[section] == MainSection.Notify ||
                        MainSection.entries[section] == MainSection.Settings
                    ) {
                    GlasmioSearchButton(
                        onClick = onOpenSearch,
                        backdrop = combinedChromeBackdrop.takeIf { motion.glassIsTranslucent }
                            ?: io.github.neoruaa.glasmio.glass.LocalGlassBackdrop.current,
                    )
                    }
                    // 「整理」不在顶栏：板 `.topbar` 只有标题与搜索钮，
                    // 而 `apps.png` 里那颗「整理」是**「常用」标题行右侧**的文字按钮。
                    // 上一版按注释（写的是 `.topbar .meta .tidybtn`）把它放在顶栏，
                    // 真机截图与板面一比就露馅：板面顶栏根本没有这颗。
                },
                modifier = Modifier.padding(start = if (windowLayout.useNavigationRail) 92.dp else 0.dp),
            )

            // ── 固定底栏：Pager 的单实例兄弟节点 ──
            AnimatedVisibility(
                visible = !windowLayout.useNavigationRail,
                enter = (if (com.muyao.wanzaihyperos.ui.design.rememberMotion().canMove)
                        slideInVertically(
                            animationSpec = spring(dampingRatio = Motion.OVERLAY_IN_DAMPING, stiffness = Motion.OVERLAY_IN_STIFFNESS),
                            initialOffsetY = { it },
                        ) else fadeIn()) + fadeIn(tween(160)),
                exit = slideOutVertically(
                    animationSpec = spring(dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy, stiffness = androidx.compose.animation.core.Spring.StiffnessHigh),
                    targetOffsetY = { it },
                ) + fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(if (windowLayout.formFactor == com.muyao.wanzaihyperos.ui.design.WanzaiFormFactor.FOLD_DUO)
                        Modifier.widthIn(max = windowLayout.dockMaxWidthDp) else Modifier),
            ) {
                GlassNavBar(
                    items = barItems,
                    selected = requestedPage ?: section,
                    onSelect = { idx ->
                        if (idx != (requestedPage ?: pagerState.settledPage)) navHaptics.tick()
                        committedPage = idx
                        uiState.selectedTab = idx
                        consumedRequestRevision = uiState.tabRequestRevision
                        selectPage(idx)
                    },
                    backdrop = combinedChromeBackdrop.takeIf { motion.glassIsTranslucent },
                    pagerBridgeProgress = {
                        // Only bridge magnetically during manual user horizontal drags across the 4<->5 split gap,
                        // never during programmatic tab taps (prevents double-bounce on tap).
                        if (requestedPage != null || !pagerState.isScrollInProgress) return@GlassNavBar 0f
                        val splitEdge = (MainSection.entries.size - 1).toFloat()
                        val pos = pagerState.currentPage + pagerState.currentPageOffsetFraction
                        if (pos > splitEdge - 1f && pos < splitEdge) {
                            (1f - kotlin.math.abs((pos - (splitEdge - 0.5f)) * 2f)).coerceIn(0f, 1f)
                        } else 0f
                    },
                )
            }
            if (windowLayout.useNavigationRail) {
                GlassNavRail(
                    items = barItems,
                    selected = requestedPage ?: section,
                    onSelect = { idx ->
                        if (idx != (requestedPage ?: pagerState.settledPage)) navHaptics.tick()
                        committedPage = idx
                        uiState.selectedTab = idx
                        consumedRequestRevision = uiState.tabRequestRevision
                        selectPage(idx)
                    },
                    backdrop = combinedChromeBackdrop.takeIf { motion.glassIsTranslucent },
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp),
                )
            }
            }
            }
            }

            // ── 外观 / 节次 / 提醒子页：外观从首页快捷卡走 Card Morph，从设置页及其余子页走右进左出横滑 ──
            if (ShellSecondaryPage.Appearance in secondaryStack) {
                CompositionLocalProvider(LocalPageActive provides (secondaryStack.lastOrNull() == ShellSecondaryPage.Appearance)) {
                    SettingsMotionPage(
                        enabled = secondaryStack.lastOrNull() == ShellSecondaryPage.Appearance && !appearanceBackBlocked,
                        useHeroContainer = appearanceMorphOrigin != null,
                        onClosed = {
                            appearanceMorphOrigin = null
                            closeSecondary(ShellSecondaryPage.Appearance)
                        },
                    ) { close, settled ->
                        AppearancePage(
                            onClose = close,
                            graph = graph,
                            themeMode = uiState.themeMode,
                            // ★ B4-14（2026-10-23 工单第 13 轮）：改状态 + 写 UiPrefs。
                            onThemeMode = {
                                uiState.themeMode = it
                            },
                            onOpenCrop = onOpenCrop,
                            enterSettled = settled,
                            onBackBlockedChange = { appearanceBackBlocked = it },
                            heroOriginBounds = appearanceMorphOrigin,
                        )
                    }
                }
            }
            if (ShellSecondaryPage.Font in secondaryStack) {
                CompositionLocalProvider(LocalPageActive provides (secondaryStack.lastOrNull() == ShellSecondaryPage.Font)) {
                    SettingsMotionPage(
                        enabled = secondaryStack.lastOrNull() == ShellSecondaryPage.Font,
                        onClosed = { closeSecondary(ShellSecondaryPage.Font) },
                    ) { close, _ ->
                        com.muyao.wanzaihyperos.ui.main.pages.FontSettingsPage(onClose = close)
                    }
                }
            }
            if (ShellSecondaryPage.Language in secondaryStack) {
                CompositionLocalProvider(LocalPageActive provides (secondaryStack.lastOrNull() == ShellSecondaryPage.Language)) {
                    SettingsMotionPage(
                        enabled = secondaryStack.lastOrNull() == ShellSecondaryPage.Language,
                        onClosed = { closeSecondary(ShellSecondaryPage.Language) },
                    ) { close, _ ->
                        com.muyao.wanzaihyperos.ui.main.pages.LanguageSettingsPage(onClose = close)
                    }
                }
            }
            if (ShellSecondaryPage.Periods in secondaryStack) {
                CompositionLocalProvider(LocalPageActive provides (secondaryStack.lastOrNull() == ShellSecondaryPage.Periods)) {
                    SettingsMotionPage(
                        enabled = secondaryStack.lastOrNull() == ShellSecondaryPage.Periods,
                        onClosed = { closeSecondary(ShellSecondaryPage.Periods) },
                    ) { close, _ ->
                        com.muyao.wanzaihyperos.ui.main.pages.PeriodsPage(
                            onClose = close, onSearch = onOpenSearch,
                        )
                    }
                }
            }
            if (ShellSecondaryPage.Reminders in secondaryStack) {
                CompositionLocalProvider(LocalPageActive provides (secondaryStack.lastOrNull() == ShellSecondaryPage.Reminders)) {
                    SettingsMotionPage(
                        enabled = secondaryStack.lastOrNull() == ShellSecondaryPage.Reminders,
                        onClosed = { closeSecondary(ShellSecondaryPage.Reminders) },
                    ) { close, _ ->
                        com.muyao.wanzaihyperos.ui.main.pages.RemindersPage(
                            onClose = close, onSearch = onOpenSearch,
                        )
                    }
                }
            }
        }
    }
}
