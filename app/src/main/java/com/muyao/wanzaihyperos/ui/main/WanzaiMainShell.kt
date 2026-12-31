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
    val initialSection = MainSection.entries[uiState.selectedTab.coerceIn(0, maxIdx)]
    val pagerState = rememberPagerState(initialPage = initialSection.ordinal) { MainSection.entries.size }
    val selectionScope = rememberCoroutineScope()
    var navState by remember { mutableStateOf(SectionNavigationState(settled = initialSection)) }
    var programmaticJob by remember { mutableStateOf<Job?>(null) }
    var lastObservedExternalRev by remember { mutableStateOf(uiState.tabRequestRevision) }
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

    fun dispatchNavigation(event: SectionNavigationEvent) {
        val transition = reduceSectionNavigation(navState, event)
        navState = transition.state
        transition.committedChange?.let { committed ->
            if (uiState.publishSettledTab(committed.ordinal, lastObservedExternalRev)) {
                onOpenSection(committed)
            } else {
                onOpenSection(committed)
            }
        }
        val req = transition.startProgrammatic
        if (req != null) {
            programmaticJob?.cancel()
            programmaticJob = selectionScope.launch {
                try {
                    if (motion.canMove) {
                        val distance = kotlin.math.abs(pagerState.currentPage - req.target.ordinal)
                        if (distance > 1) {
                            pagerState.scrollToPage(req.target.ordinal)
                        } else {
                            pagerState.animateScrollToPage(
                                req.target.ordinal,
                                animationSpec = spring(
                                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                                    stiffness = 420f,
                                ),
                            )
                        }
                    } else {
                        pagerState.scrollToPage(req.target.ordinal)
                    }
                    withContext(NonCancellable) {
                        val landed = MainSection.entries[pagerState.settledPage.coerceIn(0, maxIdx)]
                        dispatchNavigation(SectionNavigationEvent.ProgrammaticSettled(req.id, landed))
                    }
                } catch (_: kotlinx.coroutines.CancellationException) {
                    withContext(NonCancellable) {
                        dispatchNavigation(SectionNavigationEvent.ProgrammaticCancelled(req.id))
                    }
                }
            }
        }
    }
    DisposableEffect(Unit) { onDispose { programmaticJob?.cancel() } }

    // External navigation requests (Home shortcuts, global search, deep links)
    LaunchedEffect(uiState) {
        snapshotFlow { uiState.tabRequestRevision to uiState.selectedTab.coerceIn(0, maxIdx) }
            .collect { (revision, targetIdx) ->
                if (revision != lastObservedExternalRev) {
                    lastObservedExternalRev = revision
                    dispatchNavigation(
                        SectionNavigationEvent.Request(
                            target = MainSection.entries[targetIdx],
                            origin = NavigationOrigin.EXTERNAL,
                        ),
                    )
                }
            }
    }

    // Manual swipe gesture lifecycle (never steals ownership from active programmatic transitions)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress to pagerState.settledPage }
            .collect { (scrolling, settledIdx) ->
                if (scrolling && navState.phase == NavigationPhase.IDLE) {
                    dispatchNavigation(SectionNavigationEvent.GestureStarted)
                } else if (!scrolling && navState.phase == NavigationPhase.DRAGGING) {
                    dispatchNavigation(
                        SectionNavigationEvent.GestureSettled(
                            MainSection.entries[settledIdx.coerceIn(0, maxIdx)],
                        ),
                    )
                }
            }
    }

    // Preserve settled/pending tab smoothly across fold/unfold/rotation geometry changes
    LaunchedEffect(windowLayout.geometryRevision) {
        if (windowLayout.geometryRevision > 0L) {
            dispatchNavigation(SectionNavigationEvent.GeometryChanged)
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
    val committedSection = navState.settled
    val chrome = pageChromes[committedSection.ordinal]
    val baseOverlaysVisible = ShellChromePolicy.hasBlockingOverlay(
        secondaryStackNotEmpty = secondaryStack.isNotEmpty(),
        embedSecondaryInDetailPane = false,
        navDepth = navDepth,
        navTransitionRunning = navTransitionRunning,
    )
    val overlaysVisible = baseOverlaysVisible || searchActive
    BackHandler(enabled = navDepth == 1 && !overlaysVisible && committedSection != MainSection.Home) {
        dispatchNavigation(SectionNavigationEvent.Request(MainSection.Home, NavigationOrigin.BACK))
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
        // Single full-bleed shell LayerBackdrop shared by top bar, search button, bottom bar, and side rail.
        val shellBackdrop = rememberLayerBackdrop()
        val glassAppearance = io.github.neoruaa.glasmio.core.LocalGlassAppearance.current
        val returnFrameReady = searchActive &&
            com.muyao.wanzaihyperos.ui.search.LocalSearchMotion.current?.expanded == false
        val shellRecordEnabled = ShellChromePolicy.shouldRecordShellBackdrop(
            usesBackdrop = glassAppearance.usesBackdrop || motion.glassIsTranslucent,
            recorderOff = recorderOff,
        ) && (!searchActive || returnFrameReady)
        var shellSampleReady by remember(shellBackdrop, shellRecordEnabled) { mutableStateOf(false) }
        LaunchedEffect(shellBackdrop, shellRecordEnabled, windowLayout.geometryRevision) {
            shellSampleReady = false
            if (shellRecordEnabled) {
                withFrameNanos { }
                withFrameNanos { }
                shellSampleReady = true
            } else {
                shellSampleReady = false
            }
        }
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
        val combinedChromeBackdrop = shellBackdrop.takeIf { shellRecordEnabled && shellSampleReady }
            ?.let { rememberCombinedBackdrop(pageBaseBackdrop, it) }
        val shellFreezeKey = Triple(committedSection.ordinal, UiPrefs.wallpaperRev, Triple(UiPrefs.glassMode, isDark, UiPrefs.containerStyle))
        val homeSnapshotLayer = rememberGraphicsLayer()
        val wallpaperReadyRev = HomePreviewSnapshotStore.wallpaperReadyRev.value
        val wallpaperReady = UiPrefs.wallpaperPreset != com.muyao.wanzaihyperos.ui.home.SkyPreset.ALBUM.id ||
            UiPrefs.themeCustomization.useSystemWallpaper ||
            com.muyao.wanzaihyperos.ui.home.cachedWallpaper(com.muyao.wanzaihyperos.ui.home.wallpaperFile(context)) != null
        val snapshotKey = HomePreviewSnapshotKey(
            appearance = UiPrefs.appearanceSnapshot(),
            wallpaperRevision = UiPrefs.wallpaperRev,
            wallpaperReadyRevision = wallpaperReadyRev,
            viewportWidthPx = windowLayout.windowPx.width,
            viewportHeightPx = windowLayout.windowPx.height,
            layoutSignature = "${windowLayout.formFactor.name}:${windowLayout.arrangement.name}",
        )
        var snapshotInFlightKey by remember { mutableStateOf<HomePreviewSnapshotKey?>(null) }
        val homeSnapshotMissing = HomePreviewSnapshotStore.bitmap.value == null ||
            HomePreviewSnapshotStore.key.value != snapshotKey
        val canCaptureHomeSnapshot = committedSection == MainSection.Home &&
            !navState.isTransitioning &&
            !pagerState.isScrollInProgress &&
            !chrome.scrolling &&
            !overlaysVisible &&
            !freezeShellUnderOverlay &&
            wallpaperReady &&
            homeSnapshotMissing
        LaunchedEffect(snapshotKey, canCaptureHomeSnapshot) {
            if (!canCaptureHomeSnapshot || snapshotInFlightKey == snapshotKey) return@LaunchedEffect
            kotlinx.coroutines.delay(350L)
            snapshotInFlightKey = snapshotKey
            try {
                val captured = runCatching {
                    if (homeSnapshotLayer.size.width > 0 && homeSnapshotLayer.size.height > 0) {
                        homeSnapshotLayer.toImageBitmap()
                    } else null
                }.getOrNull()
                if (captured != null && captured.width > 0 && captured.height > 0) {
                    HomePreviewSnapshotStore.update(captured, snapshotKey)
                }
            } finally {
                if (snapshotInFlightKey == snapshotKey) snapshotInFlightKey = null
            }
        }
        fun captureHomeSnapshotIfNeeded() {
            if (!canCaptureHomeSnapshot || snapshotInFlightKey == snapshotKey) return
            if (HomePreviewSnapshotStore.bitmap.value != null && HomePreviewSnapshotStore.key.value == snapshotKey) return
            val keyAtTap = snapshotKey
            snapshotInFlightKey = keyAtTap
            selectionScope.launch {
                try {
                    val captured = runCatching {
                        if (homeSnapshotLayer.size.width > 0 && homeSnapshotLayer.size.height > 0) {
                            homeSnapshotLayer.toImageBitmap()
                        } else null
                    }.getOrNull()
                    if (captured != null && captured.width > 0 && captured.height > 0) {
                        HomePreviewSnapshotStore.update(captured, keyAtTap)
                    }
                } finally {
                    if (snapshotInFlightKey == keyAtTap) snapshotInFlightKey = null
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
                LocalNavBarVisible provides !windowLayout.useNavigationRail,
            ) {
                val customization = UiPrefs.themeCustomization
                val swipeEnabled = !overlaysVisible && customization.swipePages
                val crossAxis = customization.pagerGestureMode == com.muyao.wanzaihyperos.data.PagerGestureMode.CrossAxis
                val iosLike = customization.pagerGestureMode == com.muyao.wanzaihyperos.data.PagerGestureMode.IosLike
                val onSwipeStep by androidx.compose.runtime.rememberUpdatedState<(Int) -> Unit> { step ->
                    if (!navState.isTransitioning && !pagerState.isScrollInProgress) {
                        val target = (navState.settledIndex + step).coerceIn(0, maxIdx)
                        if (target != navState.settledIndex) {
                            dispatchNavigation(
                                SectionNavigationEvent.Request(
                                    target = MainSection.entries[target],
                                    origin = NavigationOrigin.CROSS_AXIS,
                                ),
                            )
                        }
                    }
                }
                val crossAxisStep = remember { { step: Int -> onSwipeStep(step) } }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (shellRecordEnabled) {
                                Modifier
                                    .layerBackdrop(shellBackdrop, reuseContent = true)
                                    .trackBackdropPosition(shellBackdrop)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                HorizontalPager(
                    state = pagerState,
                    key = { MainSection.entries[it] },
                    beyondViewportPageCount = 0,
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
                        .crossAxisPageSwipe(swipeEnabled && crossAxis, crossAxisStep),
                ) { s ->
                val pageSection = MainSection.entries[s]
                val pagerScrolling by remember(pagerState) {
                    androidx.compose.runtime.derivedStateOf {
                        pagerState.isScrollInProgress
                    }
                }
                val pagerOffsetForComposition by remember(pagerState) {
                    androidx.compose.runtime.derivedStateOf {
                        if (pagerState.isScrollInProgress) pagerState.currentPageOffsetFraction else 0f
                    }
                }
                val presentation = ShellChromePolicy.pagePresentation(
                    section = pageSection,
                    navigation = navState,
                    isPagerScrolling = pagerScrolling,
                    overlaysVisible = overlaysVisible,
                    returnFrameReady = returnFrameReady,
                    currentPagerPage = pagerState.currentPage,
                    pagerOffsetFraction = pagerOffsetForComposition,
                )

                CompositionLocalProvider(
                    LocalPageActive provides presentation.active,
                    LocalPageVisible provides presentation.active,
                    LocalPageChrome provides pageChromes[s],
                    LocalLargeTitle provides pageSection.label,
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
                        // 背景在唯一主壳录制层内全画幅铺开，保证侧栏/顶栏/底栏均有真实像素采样。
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
                }
            }   // CompositionLocalProvider(LocalPageEntryGate …)

            // ── 固定顶栏：全画幅渐进模糊，标题与按钮避让侧栏 ──
            IosTopBar(
                title = if (committedSection == MainSection.Home) UiPrefs.themeCustomization.homeTitle.ifBlank { committedSection.label } else committedSection.label,
                chrome = chrome,
                canGoBack = false,
                onBack = {},
                backdrop = combinedChromeBackdrop,
                backdropColor = if (committedSection == MainSection.Home) {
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
                contentStartPadding = if (windowLayout.navigation == com.muyao.wanzaihyperos.ui.design.NavigationPlacement.FLOATING_START) windowLayout.railWidthDp + 16.dp else 0.dp,
                modifier = Modifier.fillMaxWidth(),
                actions = {
                    if (committedSection == MainSection.Home ||
                        committedSection == MainSection.Notify ||
                        committedSection == MainSection.Settings
                    ) {
                    GlasmioSearchButton(
                        onClick = {
                            chrome.expandBottomBar()
                            onOpenSearch()
                        },
                        backdrop = combinedChromeBackdrop.takeIf { motion.glassIsTranslucent }
                            ?: io.github.neoruaa.glasmio.glass.LocalGlassBackdrop.current,
                    )
                    }
                },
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
                    .fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    LaunchedEffect(committedSection) {
                        chrome.expandBottomBar()
                    }
                    GlassNavBar(
                        items = barItems,
                        selected = navState.selectedIndex,
                        onSelect = { idx ->
                            val target = MainSection.entries[idx.coerceIn(0, maxIdx)]
                            if (target != navState.selected) navHaptics.tick()
                            chrome.expandBottomBar()
                            dispatchNavigation(SectionNavigationEvent.Request(target, NavigationOrigin.BAR))
                        },
                        backdrop = combinedChromeBackdrop.takeIf { motion.glassIsTranslucent },
                        modifier = Modifier.widthIn(max = windowLayout.dockMaxWidthDp),
                        compact = com.muyao.wanzaihyperos.ui.design.liquid.shouldCompactBottomBar(
                            useNavigationRail = windowLayout.useNavigationRail,
                            canMove = motion.canMove,
                            bottomBarCompact = chrome.bottomBarCompact,
                            isSettingsSelected = navState.selected == MainSection.Settings,
                        ),
                        onExpand = { chrome.expandBottomBar() },
                        pagerBridgeProgress = {
                            if (navState.pending != null || !pagerState.isScrollInProgress) return@GlassNavBar 0f
                            val splitEdge = (MainSection.entries.size - 1).toFloat()
                            val pos = pagerState.currentPage + pagerState.currentPageOffsetFraction
                            if (pos > splitEdge - 1f && pos < splitEdge) {
                                (1f - kotlin.math.abs((pos - (splitEdge - 0.5f)) * 2f)).coerceIn(0f, 1f)
                            } else 0f
                        },
                    )
                }
            }
            if (windowLayout.useNavigationRail) {
                val railAlign = if (windowLayout.navigation == com.muyao.wanzaihyperos.ui.design.NavigationPlacement.FLOATING_END) {
                    Alignment.CenterEnd
                } else {
                    Alignment.CenterStart
                }
                GlassNavRail(
                    items = barItems,
                    selected = navState.selectedIndex,
                    onSelect = { idx ->
                        val target = MainSection.entries[idx.coerceIn(0, maxIdx)]
                        if (target != navState.selected) navHaptics.tick()
                        dispatchNavigation(SectionNavigationEvent.Request(target, NavigationOrigin.RAIL))
                    },
                    backdrop = combinedChromeBackdrop.takeIf { motion.glassIsTranslucent },
                    compact = windowLayout.isCompactRail,
                    sampleReady = shellSampleReady,
                    modifier = Modifier
                        .align(railAlign)
                        .padding(
                            start = if (railAlign == Alignment.CenterStart) 12.dp else 0.dp,
                            end = if (railAlign == Alignment.CenterEnd) 12.dp else 0.dp,
                        ),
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
