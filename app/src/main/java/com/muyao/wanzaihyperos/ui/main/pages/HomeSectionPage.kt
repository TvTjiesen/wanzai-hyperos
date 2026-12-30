package com.muyao.wanzaihyperos.ui.main.pages

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import com.muyao.wanzaihyperos.nav.homeMorphSource
import com.muyao.wanzaihyperos.ui.home.HomeLayoutEditableBlock
import com.muyao.wanzaihyperos.ui.home.redesign.homeDepthCanvasHeight
import com.muyao.wanzaihyperos.ui.home.redesign.homeStatusDetail
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.muyao.wanzaihyperos.ui.design.OdometerText
import com.muyao.wanzaihyperos.ui.design.pressScaleFeedback
import com.muyao.wanzaihyperos.ui.design.retrievalGlow
import com.muyao.wanzaihyperos.ui.design.springListEntrance
import com.muyao.wanzaihyperos.ui.design.motion.MotionSceneController
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import com.muyao.wanzaihyperos.ui.home.collectAsVisibleStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.State
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.muyao.wanzaihyperos.nav.homeMorphSource
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.muyao.wanzaihyperos.app.AppGraph
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.metaOrNull
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.data.schedule.PeriodClock
import com.muyao.wanzaihyperos.data.schedule.TodayPlan
import com.muyao.wanzaihyperos.data.schedule.JwVerdict
import com.muyao.wanzaihyperos.data.schedule.jwVerdictOf
import com.muyao.wanzaihyperos.data.schedule.pickSlots
import com.muyao.wanzaihyperos.data.szty.SztyRun
import com.muyao.wanzaihyperos.data.szty.SztySnapshot
import com.muyao.wanzaihyperos.data.todo.TodoBoard
import com.muyao.wanzaihyperos.data.todo.TodoNext
import com.muyao.wanzaihyperos.data.tronclass.TronRollcall
import com.muyao.wanzaihyperos.data.tronclass.TronScheduleSlot
import com.muyao.wanzaihyperos.ui.common.kmText
import com.muyao.wanzaihyperos.ui.design.AppCard
import com.muyao.wanzaihyperos.ui.design.BodyMark
import com.muyao.wanzaihyperos.ui.design.ContainerStyle
import com.muyao.wanzaihyperos.ui.design.MarkIcon
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.LocalContainerStyle
import com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization
import com.muyao.wanzaihyperos.ui.design.Motion
import com.muyao.wanzaihyperos.ui.design.rememberMotion
import com.muyao.wanzaihyperos.ui.design.ai.AiBall
import com.muyao.wanzaihyperos.ui.design.ai.AiBallStates
import com.muyao.wanzaihyperos.ui.design.ai.AiBallPresentation
import com.muyao.wanzaihyperos.ui.design.ai.AiBallStatusTipHost
import com.muyao.wanzaihyperos.ui.design.ai.AiBallWork
import com.muyao.wanzaihyperos.ui.design.ai.HomeBallFacts
import com.muyao.wanzaihyperos.ui.design.ai.HomeBallSnapshot
import com.muyao.wanzaihyperos.ui.design.ai.HomeBallObservation
import com.muyao.wanzaihyperos.ui.design.ai.HomeFeedbackState
import com.muyao.wanzaihyperos.ui.design.ai.HomeFeedbackSource
import com.muyao.wanzaihyperos.ui.design.ai.HomeHeroMotion
import com.muyao.wanzaihyperos.ui.design.ai.AiBallResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.glass.BarMaterial
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.InteractiveHighlight
import io.github.neoruaa.glasmio.glass.LiquidMenuMorphMotion
import io.github.neoruaa.glasmio.glass.LiquidMenuMorphSurface
import io.github.neoruaa.glasmio.glass.LiquidMenuShaderPrograms
import io.github.neoruaa.glasmio.glass.render.backdrops.LayerBackdrop
import com.muyao.wanzaihyperos.ui.design.glass.LocalBarMaterial
import com.muyao.wanzaihyperos.ui.design.glass.GlassSurfaceColor
import com.muyao.wanzaihyperos.ui.design.glass.GlassSurfaceStyle
import com.muyao.wanzaihyperos.ui.design.glass.cardFaceAlpha
import com.muyao.wanzaihyperos.ui.design.glass.rememberEffectiveMaterial
import com.muyao.wanzaihyperos.ui.design.liquid.LocalNavBarVisible
import com.muyao.wanzaihyperos.ui.design.liquid.LocalPageActive
import com.muyao.wanzaihyperos.ui.design.liquid.LocalPageChrome
import com.muyao.wanzaihyperos.ui.design.liquid.iosHeaderInset
import com.muyao.wanzaihyperos.ui.design.liquid.pageBottomInsetDp
import com.muyao.wanzaihyperos.ui.design.liquid.statusBarTopPadding
import com.muyao.wanzaihyperos.ui.home.HomeSky
import com.muyao.wanzaihyperos.ui.home.redesign.HomeDashboardGroup
import com.muyao.wanzaihyperos.ui.home.redesign.HomeQuickActions
import com.muyao.wanzaihyperos.ui.components.WanzaiButton
import com.muyao.wanzaihyperos.ui.home.SkyLook
import com.muyao.wanzaihyperos.ui.home.SkyPreset
import com.muyao.wanzaihyperos.ui.home.TileGlyph
import com.muyao.wanzaihyperos.ui.home.TileIcon
import com.muyao.wanzaihyperos.ui.home.cardBackdrops
import com.muyao.wanzaihyperos.ui.home.cardInkWorstCase
import com.muyao.wanzaihyperos.ui.home.LoadedWallpaper
import com.muyao.wanzaihyperos.ui.home.loadWallpaper
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import com.muyao.wanzaihyperos.ui.home.WallpaperStats
import com.muyao.wanzaihyperos.ui.home.faceOverSky
import com.muyao.wanzaihyperos.ui.home.photoBackdrops
import com.muyao.wanzaihyperos.ui.home.skyLookOf
import com.muyao.wanzaihyperos.ui.home.wallpaperFile
import com.muyao.wanzaihyperos.ui.home.cachedWallpaper
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 首頁（v2）：一片**真的天空** + 壓在上面的玻璃「此刻」卡 + 今天的時間線 + 快捷區。
 *
 * ## 這一版跟上一版的差別（也是為什麼整頁重寫）
 *
 * 上一版是「大日期 + 視窗 + 一疊卡片 + 磁貼網格」：視窗只是一張會動的圖，
 * 玻璃卡片採的是 `LocalGlassBackdrop`（恆 null）⇒ 一直是實心。
 * 業主說「保留液態玻璃，但要有優雅的壁紙」，所以壁紙不能只當一張圖：
 * 它必須**是被採樣的那一層**。這裡用 `GlassBackdropHost` 把 [HomeSky] 錄進
 * 一份 `LayerBackdrop`，玻璃卡是它的兄弟節點 —— 採到的是天空，不是自己。
 *
 * ## 今日課程為什麼還是同一份資料
 *
 * 教务那份一旦有货就只用它，学在城院只在教务**已经有结论且没货**时顶上 ——
 * 这一条判断全工程只有 `data/schedule/SlotSource.kt` 一份（首页、课表页两处、外观预览都调它）。
 * 教务还在爬时首页两份都不画，副行写「正在取得课表…」。
 * 周次仍走 `UiPrefs.noteWeek`，和课表页同一个入口 —— 两处不能各算各的。
 * 没有资料时**不写「今天没有课」**：那是在替学校服务器撒谎。
 */
@Composable
fun HomeSectionPage(
    graph: AppGraph,
    onOpenJw: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenTodos: () -> Unit,
    onOpenMessages: () -> Unit,
    /** 首頁「簽到」磁貼：**點一下直接進**簽到頁（掃碼/數字/自助）。 */
    onOpenRollcall: () -> Unit = {},
    /** 「外觀」：壁紙、柔化、暗度、玻璃、首頁模組。 */
    onOpenAppearance: () -> Unit = {},
    /** 「校園跑」卡：點一下進數智體育整頁（那也是接 token 的閘門頁）。 */
    onOpenSzty: () -> Unit = {},
    morphState: com.muyao.wanzaihyperos.nav.HomeMorphState? = null,
    modifier: Modifier = Modifier,
    layoutEditing: com.muyao.wanzaihyperos.ui.home.HomeLayoutEditing? = null,
    onOpenScan: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenTron: () -> Unit = {},
    onOpenZhgy: () -> Unit = {},
    onOpenApps: () -> Unit = {},
    allowStatusBarIcons: Boolean = true,
) {
    val previewOnly = layoutEditing != null
    val windowLayout = com.muyao.wanzaihyperos.ui.design.LocalWanzaiWindowLayout.current
    val contentInsets = com.muyao.wanzaihyperos.ui.design.LocalWanzaiContentInsets.current
    val bentoSideBySide = windowLayout.formFactor != com.muyao.wanzaihyperos.ui.design.WanzaiFormFactor.COMPACT && windowLayout.widthDp >= 600.dp
    val statusTipScene = remember(previewOnly) { if (previewOnly) null else MotionSceneController() }
    val colors = MiuixTheme.colorScheme
    val context = LocalContext.current

    val rollcallState by graph.rollcall.state.collectAsVisibleStateWithLifecycle()
    val todoState by graph.todoBoard.state.collectAsVisibleStateWithLifecycle()
    val jwTimetableState by graph.jwTimetable.state.collectAsVisibleStateWithLifecycle()
    val sztyState by graph.szty.state.collectAsVisibleStateWithLifecycle()
    // 在途取数计数（第 0 期「球场」要它说「正在处理」）。壳里每开一笔 fetch 就 +1。
    val inFlight by graph.inFlight.collectAsVisibleStateWithLifecycle()
    val homeReads = remember(graph) { MutableStateFlow(0) }
    val activeHomeReads by homeReads.collectAsVisibleStateWithLifecycle()
    suspend fun readHomeSource(action: suspend () -> Unit) {
        homeReads.update { it + 1 }
        try { action() } finally { homeReads.update { (it - 1).coerceAtLeast(0) } }
    }

    val todoFacts = remember(todoState) { com.muyao.wanzaihyperos.ui.design.ai.HomeTaskFacts.ofTodos(todoState) }
    val rollcallFacts = remember(rollcallState) { com.muyao.wanzaihyperos.ui.design.ai.HomeTaskFacts.ofRollcalls(rollcallState) }
    val allTodos = remember(todoState) {
        (todoState as? ListState.Content<TodoBoard>)?.items.orEmpty().flatMap { it.groups }.flatMap { it.items }
    }

    // 每分鐘對一次時鐘：FocusCard 的「此刻」與時間線的「現在」都要跟著走。
    // 只是一個整數狀態，成本遠低於讓整頁每秒重組。
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val activeHome = LocalPageActive.current
    LaunchedEffect(lifecycleOwner, activeHome) {
        if (!activeHome) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            now = LocalDateTime.now()
            while (true) {
                delay(60_000)
                now = LocalDateTime.now()
            }
        }
    }

    // ── 壁紙 ──────────────────────────────────────────────────────
    // 版本號一變就重讀檔案：外觀頁換圖/刪圖之後，首頁不能還畫著舊位圖。
    val desktop = com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization.current.useSystemWallpaper
    val desktopImage = com.muyao.wanzaihyperos.ui.home.LocalDesktopWallpaper.current
    val wallpaperRev = UiPrefs.wallpaperRev
    val requestedPreset = SkyPreset.of(UiPrefs.wallpaperPreset)
    val wallpaperFileKey = remember(context, wallpaperRev, requestedPreset) {
        if (requestedPreset == SkyPreset.ALBUM) wallpaperFile(context) else null
    }
    var loadedWallpaper by remember(wallpaperRev, requestedPreset, wallpaperFileKey) {
        mutableStateOf(wallpaperFileKey?.let { cachedWallpaper(it) })
    }
    var wallpaperLoading by remember(wallpaperRev, requestedPreset, wallpaperFileKey) {
        mutableStateOf(requestedPreset == SkyPreset.ALBUM && loadedWallpaper == null)
    }
    LaunchedEffect(context, wallpaperRev, requestedPreset, activeHome, desktop) {
        if (previewOnly || !activeHome || desktop) return@LaunchedEffect
        if (requestedPreset == SkyPreset.AUTO && !wallpaperFile(context).isFile) {
            runCatching {
                com.muyao.wanzaihyperos.ui.home.WallpaperLibrary(context).ensureBundledDefaultReady()
                UiPrefs.saveWallpaperPreset(SkyPreset.ALBUM.id)
            }
            return@LaunchedEffect
        }
        if (requestedPreset != SkyPreset.ALBUM) return@LaunchedEffect
        if (loadedWallpaper != null) {
            wallpaperLoading = false
            return@LaunchedEffect
        }
        try {
            com.muyao.wanzaihyperos.ui.home.WallpaperLibrary(context).ensureBundledDefaultReady()
            val loaded = loadWallpaper(wallpaperFile(context))
            currentCoroutineContext().ensureActive()
            if (UiPrefs.wallpaperRev != wallpaperRev || SkyPreset.of(UiPrefs.wallpaperPreset) != requestedPreset) return@LaunchedEffect
            loadedWallpaper = loaded
            if (loaded != null) {
                com.muyao.wanzaihyperos.ui.home.HomePreviewSnapshotStore.notifyWallpaperReady()
            }
        } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
        catch (_: Exception) {
            // Keep the last valid bitmap on a transient return/reload failure; replacing it
            // with AUTO for one frame is the wallpaper flash users see on returning home.
        } finally { wallpaperLoading = false }
    }
    val wallpaper = if (desktop) desktopImage?.bitmap else loadedWallpaper?.bitmap
    val photoStats = if (desktop) desktopImage?.stats else loadedWallpaper?.stats
    val preset = if (requestedPreset == SkyPreset.ALBUM && !wallpaperLoading && wallpaper == null) {
        SkyPreset.AUTO
    } else {
        requestedPreset
    }
    // ★ 2026-11-07：容器背景 = 「只留最外层」时，这一屏身后**没有天光**。
    //
    // 真机踩到（`[local]\y_home_bare_s.png`）：切到 bare 之后整片纸底透上来，
    // 而上面那行「柒合院」、大日期「今天」、「周六 11 月 7 日」、状态行、焦点卡字色
    // 全都还在用 `look.ink` —— 相册档与夜航档那一支是**纯白**，
    // 于是白字压白纸：整屏上半段几乎读不出来。
    //
    // 判据：bare 时身后真正会出现的底色就是根上那层整页渐变（`AppColors.pageBrush`），
    // 也就是 `colors.background`。所以造一版「纸面天空」交给下游：
    // 三段色全取纸色（`cardBackdrops` 会据此喂出一整排纸色，焦点卡按它算字色），
    // 墨色取主题的 `onBackground`，状态栏图标跟随主题明暗。
    val bare = LocalContainerStyle.current == ContainerStyle.Bare
    val look = if (bare || desktop) {
        SkyLook(
            top = colors.background,
            bottom = colors.background,
            mid = colors.background,
            ridgeFar = Color.Transparent,
            ridgeNear = Color.Transparent,
            ink = colors.onBackground,
            lightIcons = colors.background.luminance() < 0.5f,
        )
    } else {
        skyLookOf(preset, now.hour)
    }

    // ── 顶栏接线 ──────────────────────────────────────────────────
    //
    // 首页不画列表大标题（大日期就是标题），所以不走 `rememberPageChromePilot`：
    // 那个实现要量标题高度，这里没有标题可量。折叠度改按**滚动距离**算，
    // 120dp 走完：大日期沉到栏下，顶栏接手「首页」小标题与纱。
    // 只让在场那一页写 progress —— 切换过渡期间离场页还在组合里。
    val homeListState = rememberLazyListState()
    val listState = layoutEditing?.listState ?: homeListState
    val secondaryHomeListState = rememberLazyListState()
    val secondaryEntrance = com.muyao.wanzaihyperos.ui.design.rememberSpringListEntrance(secondaryHomeListState)
    val heroVisible by remember(listState) {
        derivedStateOf { listState.layoutInfo.visibleItemsInfo.any { it.key == "hero" } }
    }
    val editorGestures = com.muyao.wanzaihyperos.ui.home.homeLayoutEditorGestures(layoutEditing)
    val entrance = com.muyao.wanzaihyperos.ui.design.rememberSpringListEntrance(listState)
    // 下拉刷新：首页四份数据（签到 / 待办 / 课表 / 未读）一次重取。
    // 走仓库自己的 refresh —— 它们都是「有内容就原地保留」，不会把卡片闪成骨架。
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // 下拉量（px）。业主 2026-11-01「壁纸下拉过后就是一坨白色」—— 天空层要跟着这个数长高。
    // 用 miuix 自己的 state，不自己截 nestedScroll：`dragOffset` 与内容真实位移同源。
    val pullState = rememberPullToRefreshState()
    val chrome = LocalPageChrome.current
    val statusMotion = com.muyao.wanzaihyperos.ui.design.rememberMotion()
    // A+B 第一阶段：只有「液态玻璃开着 + 允许动效」才让主窗顶层接管长按面板。
    // 关玻璃 / 10U 极致流畅 / 减弱动效一律不进入这条支路 —— 不建 motion、不建 shader、
    // 不上 LiquidMenuMorphSurface，球的旧实底 Popup 原样保留（零 GPU 重采）。
    // 多读一道 `LocalBarMaterial`：盘中玻璃档位才是真正的开关（`barMaterialFor("off")`
    // 可能仍伴随 `reduceTransparency=false`），实底档必须回退轻量提示。
    val liquidStatusPanel = !previewOnly && statusMotion.glassIsTranslucent && statusMotion.canMove &&
        LocalBarMaterial.current != BarMaterial.SOLID
    val ballStatusHost = remember { AiBallStatusTipHost() }
    // 状态球这一轮交互有多忙：拖动/回弹（由 HomeSkyHeader 回报）+ 长按融球（host 持有）
    // + 融球展开/收束动画（由 overlay 回报）。三者任一为真都说明这一帧不是一个静止的首页。
    var ballDragMotion by remember { mutableStateOf(false) }
    val ballMorphAnimating = remember { mutableStateOf(false) }
    val ballLiquidInteracting by remember(ballStatusHost, ballMorphAnimating) {
        derivedStateOf { ballDragMotion || ballStatusHost.isHeld || ballMorphAnimating.value }
    }
    // Passed as State so the prewarm result only invalidates the (small) overlay, not this page.
    val statusLiquidPrograms = remember { mutableStateOf<LiquidMenuShaderPrograms?>(null) }
    LaunchedEffect(liquidStatusPanel, activeHome) {
        if (liquidStatusPanel && activeHome && statusLiquidPrograms.value == null) {
            // 错开首帧：页面稳定后再在 Default 线程把 shader 编好，冷启首次长按不再付
            // 14% 掉帧的编译账。关玻璃 / 页面离场时协程直接取消 ⇒ 零创建。
            delay(350)
            if (!liquidStatusPanel || !activeHome || statusLiquidPrograms.value != null) return@LaunchedEffect
            // Compile once off the UI thread, like the vendor anchor prewarm, so the first
            // long press opens at full framerate instead of paying shader construction.
            statusLiquidPrograms.value = withContext(Dispatchers.Default) { LiquidMenuShaderPrograms() }
        }
    }
    LaunchedEffect(liquidStatusPanel) {
        // Switching glass/motion off mid-hold must not leave a detached panel behind, and the
        // compiled shaders should not stay resident for a mode that will never use them.
        if (!liquidStatusPanel) {
            ballStatusHost.reset()
            statusLiquidPrograms.value = null
        }
    }
    HomeStatusBarIcons(
        chrome = chrome,
        lightSkyIcons = look.lightIcons,
        canMove = statusMotion.canMove,
        active = activeHome && !previewOnly && allowStatusBarIcons,
    )
    val pageActive = LocalPageActive.current
    // Observe scroll state via snapshotFlow instead of direct composition read so scroll start/stop
    // never forces a full 2500-line recomposition of HomeSectionPage.
    LaunchedEffect(listState, previewOnly) {
        if (previewOnly) return@LaunchedEffect
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { isScrolling -> chrome.onScroll(isScrolling) }
    }
    val freezeStaticGlass by remember(liquidStatusPanel, ballLiquidInteracting, listState) {
        derivedStateOf { liquidStatusPanel && ballLiquidInteracting && !listState.isScrollInProgress }
    }
    val density = LocalDensity.current.density
    val collapsePx = with(LocalDensity.current) { 120.dp.toPx() }
    LaunchedEffect(listState, pageActive, collapsePx, previewOnly) {
        if (!pageActive || previewOnly) return@LaunchedEffect
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            val travelled = if (index > 0) collapsePx else offset.toFloat()
            val quantized = kotlin.math.round((travelled / collapsePx).coerceIn(0f, 1f) * 32f) / 32f
            if (chrome.progress != quantized) chrome.progress = quantized
            val deltaPx = when {
                index > prevIndex -> (72f * density).toInt()
                index < prevIndex -> -(24f * density).toInt()
                else -> offset - prevOffset
            }
            if (deltaPx != 0 || (index == 0 && offset == 0)) {
                chrome.reportBottomBarScroll(index, offset, deltaPx, density)
            }
            prevIndex = index
            prevOffset = offset
        }
    }

    // 「重新读取全部来源」：与首屏那一发同一批来源。抽成 lambda 是为了两处永远同步 ——
    // 以后加了新来源，只改这里一处，首屏与按钮都不会漏。只重取，不动偏好与登录态。
    val refreshSources: (Boolean) -> Unit = refresh@{ force ->
        if (previewOnly) return@refresh
        graph.fetch { readHomeSource { graph.rollcall.refresh() } }
        graph.fetch { readHomeSource { graph.todoBoard.refresh() } }
        graph.fetch { graph.szty.refresh() }
        if (graph.jwEngine.isAttached && (force || com.muyao.wanzaihyperos.data.schedule.shouldRefreshTimetable(jwTimetableState, System.currentTimeMillis()))) {
            graph.fetch { readHomeSource { graph.jwTimetable.refresh() } }
        }
    }

    val refreshAll: () -> Unit = { refreshSources(true) }
    val entryGate = com.muyao.wanzaihyperos.ui.main.LocalPageEntryGate.current
    val entryOwner = com.muyao.wanzaihyperos.ui.main.LocalPageEntryOwner.current
    LaunchedEffect(pageActive, entryOwner, entryGate, previewOnly, graph) {
        if (!previewOnly && pageActive && entryGate.claim("home", entryOwner)) {
            refreshSources(false)
            // 首屏后台预热学在城院校历/课表：只在真实账号已登录时触发，失败隔离于首页教务数据。
            if (!graph.isDemo && graph.tronclassSession.accessToken() != null) {
                graph.fetch { runCatching { graph.schedule.refreshIfNeeded() } }
            }
        }
    }

    // ── 今天要用的那份課表 ────────────────────────────────────────
    //
    // ★ 走 `pickSlots`（v3 #4）。这里以前手抄了一遍"教务优先、没货退学在城院"，
    //   而**没有 WAIT 这一支** ⇒ 教务还在爬的那几秒，首页直接把学在城院那份
    //   当成今天的课画出来 —— 业主报了三次的「闪出没的课」就是这个闪。
    //   `SlotSourceTest` 里那条源码扫描钉住这件事不许再退回去。
    val jwSlots = (jwTimetableState as? ListState.Content)?.items?.firstOrNull()?.slots.orEmpty()
    val jwHas = jwSlots.isNotEmpty()
    val slotPick = pickSlots(
        jwSlots = jwSlots,
        jwVerdict = jwVerdictOf(
            state = jwTimetableState,
            crawling = graph.jwTimetable.isCrawling.value,
            hasSlots = jwHas,
        ),
    )
    val daySlots = slotPick.slots
    val week = UiPrefs.noteWeek(null, now.toLocalDate().toEpochDay(), persist = !previewOnly && !graph.isDemo)
        ?: if (graph.isDemo) {
            com.muyao.wanzaihyperos.data.demo.DemoCampusData.DEMO_CURRENT_WEEK
        } else {
            com.muyao.wanzaihyperos.data.schedule.SchoolCalendar.estimateWeek(now.toLocalDate())
        }
    val times = UiPrefs.periodTimes
    val confirmedEmpty = slotPick.jwVerdict == JwVerdict.SETTLED_EMPTY
    val plan = if (daySlots.isNotEmpty()) {
        TodayPlan.of(slots = daySlots, week = week, now = now, times = times)
    } else if (confirmedEmpty) {
        TodayPlan(AppI18n.s(R.string.i18n_data_sched_0009), null, emptyList(), 0, clockKnown = true)
    } else null
    val todaySlots = remember(daySlots, week, now.toLocalDate()) {
        if (week == null) {
            emptyList()
        } else {
            daySlots
                .filter { it.dayOfWeek == now.dayOfWeek.value && it.activeIn(week) }
                .sortedBy { it.periodStart }
        }
    }
    val openRollcall = (rollcallState as? ListState.Content)
        ?.items?.firstOrNull { !it.expired }
    val homeObservation = HomeBallFacts.observe(
        source = slotPick.source,
        jw = jwTimetableState,
        todos = todoState,
        rollcalls = rollcallState,
        todoFacts = todoFacts,
        rollcallFacts = rollcallFacts,
        jwCrawling = graph.jwTimetable.isCrawling.value,
        localRequests = activeHomeReads,
        waiting = openRollcall?.let { it.unanswered && it.needsCamera } == true,
    )
    var homeBallSnapshot by remember(graph) { mutableStateOf(HomeBallSnapshot()) }
    LaunchedEffect(homeObservation) {
        homeBallSnapshot = homeBallSnapshot.observe(homeObservation)
    }
    // Publish the phase and its event revision together, before committing the remembered snapshot.
    val currentBallSnapshot = homeBallSnapshot.observe(homeObservation)
    val homeBallWork = AiBallWork(
        phase = homeObservation.phase,
        resultRevision = currentBallSnapshot.resultRevision,
        errorRevision = currentBallSnapshot.errorRevision,
    )
    // Source naming only: a non-selected schedule may also be part of this Home read.
    // Card feedback below still follows the complete local HomeBallObservation.
    val fetchingSchedule = slotPick.jwVerdict == JwVerdict.IN_FLIGHT
    val homeSources = remember(jwTimetableState, rollcallState, todoState, graph.jwTimetable.isCrawling.value) {
        buildList {
            add(HomeFeedbackSource.of(AppI18n.s(R.string.i18n_data_0066), jwTimetableState, graph.jwTimetable.isCrawling.value))
            add(HomeFeedbackSource.of(AppI18n.s(R.string.i18n_data_0059), rollcallState))
            (todoState as? ListState.Content)?.items.orEmpty().flatMap { it.groups }
                .filter { it.failed }.forEach { add(HomeFeedbackSource(it.source.label, errorText = it.error)) }
        }
    }

    // 「此刻」卡和時間線共用同一組状态 —— 两处各判一次，迟早一处说「正在取」、
    // 另一处说「今天没有课」，而后者是在替学校服务器撒谎。
    val loading = !confirmedEmpty && daySlots.isEmpty() && slotPick.isWaiting
    val failure = when (val state = jwTimetableState) {
        is ListState.Failed -> AppI18n.f(R.string.i18n_main_0158, state.error.userText)
        ListState.SessionExpired -> AppI18n.s(R.string.i18n_main_0159)
        else -> null
    }
    // 画得出课就不说"没取到"：同一屏不能一边说没取到、一边画出他下一节课。
    val shownFailure = if (!confirmedEmpty && daySlots.isEmpty()) failure else null
    // 今天真没课时，时间线卡能说的只有「今天没有课」和「下一节：周一…」——
    // 这两句「此刻」卡已经说过了（2026-10-31 真机 dump 里两处逐字相同）。
    // 同一屏讲两遍同一件事，读起来像两个不同的结论；整周入口还在「看课表」和底栏课表页上。
    val timelineHasNothingToSay = !loading && shownFailure == null &&
        week != null && todaySlots.isEmpty()

    val depthTopInset = iosHeaderInset() + 2.dp
    var depthCardTop by remember { mutableStateOf(180f) }
    var depthCardHeight by remember { mutableStateOf(200f) }
    GlasmioBackdropHost(
        modifier = modifier.fillMaxSize(),
        reuseContent = true,
        sampledContent = {
            com.muyao.wanzaihyperos.ui.home.ThemePageBackground(Modifier.fillMaxSize(), colors.background.luminance() < .5f)
            val skyBaseHeight = homeDepthCanvasHeight(depthCardTop, depthCardHeight, preset == SkyPreset.ALBUM && wallpaper != null).dp
            val pullExtra = with(LocalDensity.current) {
                (pullState.dragOffset * PULL_SKY_GAIN).toDp()
            }.coerceIn(0.dp, PULL_SKY_MAX_EXTRA)
            val skyScaleY = if (skyBaseHeight > 0.dp) 1f + pullExtra / skyBaseHeight else 1f
            val drawSky: @Composable (Modifier) -> Unit = { m ->
                HomeSky(
                    preset = preset,
                    wallpaper = wallpaper,
                    dim = UiPrefs.wallpaperDim,
                    soft = UiPrefs.wallpaperSoft,
                    // v3 #10：相册那张的取景（内置天空用不上，函数里只在 ALBUM 分支生效）
                    panX = UiPrefs.wallpaperPanX,
                    panY = UiPrefs.wallpaperPanY,
                    zoom = UiPrefs.wallpaperZoom,
                    // 定稿板的天光只铺首屏上半段（到「此刻」卡底边），
                    // 下面「今天 / 要处理」落在暖米纸面上，不是整页都压着蓝天。
                    modifier = m,
                )
            }
            // 容器背景两版：`Designed` 画页内天光；`Bare` 不画，把根上那层整页渐变直接透上来。
            // 注意只撤「天光这一层」，球、大日期、焦点卡一个都不动 —— 那是他要的上半屏。
            val showSky = LocalContainerStyle.current == ContainerStyle.Designed && !desktop
            if (showSky) {
                val skyWidthModifier = if (windowLayout.arrangement == com.muyao.wanzaihyperos.ui.design.PaneArrangement.SIDE_BY_SIDE && windowLayout.primaryPanePx.width > 0) {
                    val primaryWidthDp = with(LocalDensity.current) { windowLayout.primaryPanePx.width.toDp() }
                    Modifier.width(primaryWidthDp)
                } else {
                    Modifier.fillMaxWidth()
                }
                Box(skyWidthModifier.height(skyBaseHeight).graphicsLayer {
                    scaleY = skyScaleY
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                    if (pullExtra > 0.dp) {
                        renderEffect = androidx.compose.ui.graphics.BlurEffect(
                            (pullExtra.value * PULL_BLUR_PER_DP).coerceIn(0.01f, 2f),
                            (pullExtra.value * PULL_BLUR_PER_DP).coerceIn(0.01f, 2f),
                            androidx.compose.ui.graphics.TileMode.Clamp,
                        )
                    } else renderEffect = null
                }) {
                    drawSky(Modifier.fillMaxSize())
                    // Pane 边缘的水平羽化由 HomeSky 的透明合成遮罩负责，不叠加纯色渐变。
                }
            }
        },
        overlayContent = { skyBackdrop ->
        val compact = (layoutEditing?.settings?.density ?: UiPrefs.homeDensity) == "compact"
        // 「此刻」卡和副标题共用同一次推导：正在上的课 / 下一节 / 还要上几节。
        val focus = remember(todaySlots, now, times) {
            focusNowOf(todaySlots, now.toLocalTime(), times)
        }

        // ── 「球场」那颗球（第 0 期：从卡里 36dp 挪到标题区，放大到 96dp）──────────
        // 四个新事实各自都有出处，**没有一个来自猜测**：
        //  · waitingRollcall：学在城院真有一张还没答的二维码签到（TronRollcall:117/:120）。
        //    它有时限，所以优先级排在「正在读」前面 —— 读完还能补，签到过期就没了。
        //  · urgentTodo：24 小时内到期、且**真的解析出截止时刻**的待办
        //    （TodoBoard.groups[].items[].sortTimeMillis，null 的不算）。
        //  · hour：now 已经是每 60s 自刷的那个时钟，不另取一次。
        //  · fetching：只看首页相关来源的实际读取，不借其他页面的全局忙碌。
        val ballState = AiBallStates.ofHome(
            plan = plan,
            loading = loading,
            // 用 shownFailure 而不是 failure：与卡内那句大标题、下面时间线的口径同源。
            failure = shownFailure,
            ongoing = focus.ongoing,
            hour = now.hour,
            waitingRollcall = openRollcall?.let { it.unanswered && it.needsCamera } == true,
            urgentTodo = AiBallStates.hasUrgentTodo(
                items = allTodos,
                nowMillis = System.currentTimeMillis(),
            ),
            fetching = homeObservation.reading,
            todoFacts = todoFacts,
            rollcallFacts = rollcallFacts,
            // 在调用点就地算：这段统计在上面已经算过一遍，但 ballState 在这之前就要用。
            minutesToNextClass = todaySlots
                .mapNotNull { parseClock(PeriodClock.startOf(times, it.periodStart)) }
                .firstOrNull { it.isAfter(now.toLocalTime()) }
                ?.let { java.time.Duration.between(now.toLocalTime(), it).toMinutes().toInt() }
                ?.takeIf { it >= 0 },
        )

        val nowTime = now.toLocalTime()
        val remainingCount = todaySlots.count { slot ->
            val end = parseClock(PeriodClock.endOf(times, slot.periodEnd))
            end == null || nowTime.isBefore(end)
        }
        val nextStart = todaySlots
            .mapNotNull { parseClock(PeriodClock.startOf(times, it.periodStart)) }
            .firstOrNull { it.isAfter(nowTime) }
        // 课间那张脸的判据（B9）在 ofHome 调用点就地算，这里量的是同一份 nextStart。

        Box(Modifier.fillMaxSize()) {
        // 下拉刷新：四份数据各发一发，谁失败都不影响其他（runCatching 各自兜住）。
        // contentPadding 只挪下拉指示器，不给内容加 padding —— 内容 inset 仍由 LazyColumn 自己消费。
        val homeContent: @Composable () -> Unit = {
            val sectionOrder = com.muyao.wanzaihyperos.data.HomeLayoutOrder.normalize(
                layoutEditing?.settings?.homeOrder ?: UiPrefs.homeLayoutOrder,
            )
            val secondaryListState = secondaryHomeListState
            val primaryListModifier = Modifier.fillMaxSize().then(editorGestures)
            val homeList: @Composable (Boolean) -> Unit = { secondaryPane ->
            LazyColumn(
                state = if (secondaryPane) secondaryListState else listState,
                modifier = if (secondaryPane) Modifier.fillMaxSize() else primaryListModifier,
                contentPadding = PaddingValues(
                    start = Dims.screenH + if (secondaryPane) (contentInsets.secondary?.start ?: 0.dp) else contentInsets.primary.start,
                    end = Dims.screenH + if (secondaryPane) (contentInsets.secondary?.end ?: 0.dp) else contentInsets.primary.end,
                    // 顶栏是悬浮的：大日期从它下面开始，不能压在搜索钮上。
                    top = if (secondaryPane) iosHeaderInset() else (layoutEditing?.topInset ?: (iosHeaderInset() + 2.dp)),
                    bottom = if (windowLayout.isDualPane) pageBottomInsetDp(LocalNavBarVisible.current) else (layoutEditing?.bottomInset ?: (pageBottomInsetDp(LocalNavBarVisible.current) + 24.dp)),
                ),
                verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp),
            ) {
                if (previewOnly) item(key = "preview-brand") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization.current.homeTitle.ifBlank { AppI18n.s(R.string.app_name) },
                            fontSize = Type.title,
                            fontWeight = FontWeight.SemiBold,
                            color = look.ink,
                        )
                        Text(
                            text = AppI18n.s(R.string.i18n_main_0160),
                            fontSize = Type.caption,
                            color = look.ink.copy(alpha = 0.78f),
                        )
                    }
                }
                sectionOrder.forEach { section ->
                    // 交错进场错开量：按当前模块在归一化顺序里的位置。不改循环头
                    // 是因为 GlasmioTwoPageLayoutTest / HomeCopyOnceTest 对源码做字面量扫描。
                    val sectionIndex = sectionOrder.indexOf(section)
                    val belongsInSecondary = section == "timeline" || section == "todos" || section == "rollcall" || section == "szty"
                    val entranceForPane = if (secondaryPane) secondaryEntrance else entrance
                    if (!windowLayout.isDualPane || belongsInSecondary == secondaryPane) when (section) {
                        "hero" -> if (previewOnly || "hero" !in UiPrefs.hiddenHomeSections) item(key = "hero") {
                            HomeLayoutEditableBlock("hero", layoutEditing, listState) {
                                Box(Modifier.then(if (statusMotion.canMove && layoutEditing != null) Modifier.animateItem() else Modifier).then(if (previewOnly) Modifier else Modifier.springListEntrance(entrance, "hero", sectionIndex))) {
                                    HomeSkyHeader(
                                        now = now,
                                        look = look,
                                        remainingCount = remainingCount,
                                        todayCount = todaySlots.size,
                                        nextStart = nextStart,
                                        loading = loading,
                                        compact = compact,
                                        failure = shownFailure,
                                        slotSource = slotPick.source,
                                        jwVerdict = slotPick.jwVerdict,
                                        jwIsStale = (jwTimetableState as? ListState.Content)?.meta?.stale == true,
                                        ballState = ballState,
                                        ballPresentation = AiBallPresentation.Home,
                                        ballWork = homeBallWork,
                                        coordinateMotion = !previewOnly,
                                        statusTipScene = statusTipScene,
                                        ballStatusTipHost = if (liquidStatusPanel) ballStatusHost else null,
                                        morphState = if (previewOnly) null else morphState,
                                        taskFactText = AiBallStates.homeFactText(ballState, todoFacts, rollcallFacts),
                                        onBallMotionActive = { ballDragMotion = it },
                                        onCardGeometry = { top, height ->
                                            if (!previewOnly) {
                                                depthCardTop = depthTopInset.value + top
                                                depthCardHeight = height
                                            }
                                        },
                                        courseEnabled = "courses" in (layoutEditing?.settings?.modules ?: UiPrefs.homeModules),
                                        courseContent = { status ->
                                            Box(Modifier.fillMaxWidth().homeFreezeWhile(freezeStaticGlass)) {
                                                FocusGlassCard(
                                                    backdrop = skyBackdrop, compact = compact, plan = plan, focus = focus,
                                                    loading = loading, fetching = homeObservation.reading, shownFailure = shownFailure,
                                                    homeObservation = homeObservation,
                                                    homeResultRevision = currentBallSnapshot.resultRevision,
                                                    homeErrorRevision = currentBallSnapshot.errorRevision,
                                                    homeSources = homeSources,
                                                    homeFeedbackEnabled = !previewOnly && heroVisible,
                                                    week = week, now = now, look = look, skyIsPhoto = preset == SkyPreset.ALBUM,
                                                    photoStats = if (preset == SkyPreset.ALBUM) photoStats else null,
                                                    openRollcall = openRollcall, onClick = if (previewOnly) ({}) else onOpenTimetable,
                                                    onOpenRollcall = if (previewOnly) ({}) else onOpenRollcall,
                                                    statusText = status, ballState = ballState,
                                                    taskFactText = AiBallStates.homeFactText(ballState, todoFacts, rollcallFacts),
                                                    morphState = if (previewOnly) null else morphState,
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        "quick-actions" -> if (previewOnly || "quick-actions" !in UiPrefs.hiddenHomeSections) item(key = "quick-actions") {
                            HomeLayoutEditableBlock("quick-actions", layoutEditing, listState) {
                                HomeQuickActions(
                                    backdrop = skyBackdrop, compact = compact,
                                    actions = (layoutEditing?.settings?.customization?.homeQuickActions ?: LocalThemeCustomization.current.homeQuickActions),
                                    modifier = Modifier.then(if (statusMotion.canMove && layoutEditing != null) Modifier.animateItem() else Modifier).then(if (previewOnly) Modifier else Modifier.springListEntrance(entrance, "quick-actions", sectionIndex)).homeFreezeWhile(freezeStaticGlass),
                                    onOpenTimetable = if (previewOnly) ({}) else onOpenTimetable,
                                    onOpenJw = if (previewOnly) ({}) else onOpenJw,
                                    onOpenMessages = if (previewOnly) ({}) else onOpenMessages,
                                    onOpenAppearance = if (previewOnly) ({}) else onOpenAppearance,
                                    onOpenScan = if (previewOnly) ({}) else onOpenScan,
                                    onOpenRollcall = if (previewOnly) ({}) else onOpenRollcall,
                                    onOpenTodos = if (previewOnly) ({}) else onOpenTodos,
                                    onOpenSzty = if (previewOnly) ({}) else onOpenSzty,
                                    onOpenSearch = if (previewOnly) ({}) else onOpenSearch,
                                    onOpenTron = if (previewOnly) ({}) else onOpenTron,
                                    onOpenZhgy = if (previewOnly) ({}) else onOpenZhgy,
                                    onOpenApps = if (previewOnly) ({}) else onOpenApps,
                                     morphState = if (previewOnly) null else morphState,
                                )
                            }
                        }
                        "todos" -> if (previewOnly || ("todos" in UiPrefs.homeModules && "todos" !in UiPrefs.hiddenHomeSections)) item(key = "todos") {
                            HomeLayoutEditableBlock("todos", layoutEditing, listState) {
                                if (bentoSideBySide && !windowLayout.isDualPane && (previewOnly || ("rollcall" in UiPrefs.homeModules && "rollcall" !in UiPrefs.hiddenHomeSections))) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(windowLayout.paneGapDp)) {
                                        HomeDashboardGroup(compact, modifier = Modifier.weight(1f).then(if (statusMotion.canMove && layoutEditing != null) Modifier.animateItem() else Modifier).then(if (previewOnly) Modifier else Modifier.springListEntrance(entranceForPane, "todos", sectionIndex)).homeMorphSource("todos", if (previewOnly) null else morphState, armOnPress = true, corners = com.muyao.wanzaihyperos.nav.HomeMorphCorners(26f, continuous = true))) {
                                            TodoSummaryCard(state = todoState,
                                                fetching = todoState is ListState.FirstLoad && inFlight > 0,
                                                onClick = if (previewOnly) ({}) else ({ morphState?.prepare("todos"); onOpenTodos() }),
                                            )
                                        }
                                        HomeDashboardGroup(compact, modifier = Modifier.weight(1f).then(if (statusMotion.canMove && layoutEditing != null) Modifier.animateItem() else Modifier).then(if (previewOnly) Modifier else Modifier.springListEntrance(entranceForPane, "rollcall", sectionIndex)).homeMorphSource("rollcall", if (previewOnly) null else morphState, armOnPress = true, corners = com.muyao.wanzaihyperos.nav.HomeMorphCorners(26f, continuous = true))) {
                                            RollcallSection(open = openRollcall,
                                                onOpen = { if (!previewOnly) { morphState?.prepare("rollcall"); onOpenRollcall() } },
                                                narrow = false,
                                            )
                                        }
                                    }
                                } else {
                                    HomeDashboardGroup(compact, modifier = Modifier.then(if (statusMotion.canMove && layoutEditing != null) Modifier.animateItem() else Modifier).then(if (previewOnly) Modifier else Modifier.springListEntrance(entranceForPane, "todos", sectionIndex)).homeMorphSource("todos", if (previewOnly) null else morphState, armOnPress = true, corners = com.muyao.wanzaihyperos.nav.HomeMorphCorners(26f, continuous = true))) {
                                        TodoSummaryCard(state = todoState,
                                            fetching = todoState is ListState.FirstLoad && inFlight > 0,
                                            onClick = if (previewOnly) ({}) else ({ morphState?.prepare("todos"); onOpenTodos() }),
                                        )
                                    }
                                }
                            }
                        }
                        "rollcall" -> if ((!(bentoSideBySide && !windowLayout.isDualPane) || !("todos" in UiPrefs.homeModules && "todos" !in UiPrefs.hiddenHomeSections)) && (previewOnly || ("rollcall" in UiPrefs.homeModules && "rollcall" !in UiPrefs.hiddenHomeSections))) item(key = "rollcall") {
                            HomeLayoutEditableBlock("rollcall", layoutEditing, listState) {
                                HomeDashboardGroup(compact, modifier = Modifier.then(if (statusMotion.canMove && layoutEditing != null) Modifier.animateItem() else Modifier).then(if (previewOnly) Modifier else Modifier.springListEntrance(entranceForPane, "rollcall", sectionIndex)).homeMorphSource("rollcall", if (previewOnly) null else morphState, armOnPress = true, corners = com.muyao.wanzaihyperos.nav.HomeMorphCorners(26f, continuous = true))) {
                                    RollcallSection(open = openRollcall,
                                        onOpen = { if (!previewOnly) { morphState?.prepare("rollcall"); onOpenRollcall() } },
                                        narrow = false,
                                    )
                                }
                            }
                        }
                        "szty" -> if (previewOnly || ("szty" in UiPrefs.homeModules && "szty" !in UiPrefs.hiddenHomeSections)) item(key = "szty") {
                            HomeLayoutEditableBlock("szty", layoutEditing, listState) {
                                HomeDashboardGroup(compact, modifier = Modifier.then(if (statusMotion.canMove && layoutEditing != null) Modifier.animateItem() else Modifier).then(if (previewOnly) Modifier else Modifier.springListEntrance(entranceForPane, "szty", sectionIndex)).homeMorphSource("szty", if (previewOnly) null else morphState, armOnPress = true, corners = com.muyao.wanzaihyperos.nav.HomeMorphCorners(26f, continuous = true))) {
                                    RunSummaryCard(state = sztyState, fetching = sztyState is ListState.FirstLoad && inFlight > 0,
                                        onClick = { if (!previewOnly) { morphState?.prepare("szty"); onOpenSzty() } }, narrow = false,
                                    )
                                }
                            }
                        }
                        "timeline" -> if (previewOnly || ("timeline" !in UiPrefs.hiddenHomeSections && "courses" in UiPrefs.homeModules && !timelineHasNothingToSay)) item(key = "timeline") {
                            HomeLayoutEditableBlock("timeline", layoutEditing, listState) {
                                HomeDashboardGroup(compact, modifier = Modifier.then(if (statusMotion.canMove && layoutEditing != null) Modifier.animateItem() else Modifier).then(if (previewOnly) Modifier else Modifier.springListEntrance(entranceForPane, "timeline", sectionIndex))) {
                                    TodayTimelineCard(slots = todaySlots, week = week, now = now, times = times,
                                        loading = loading, failure = shownFailure,
                                        onOpenTimetable = if (previewOnly) ({}) else onOpenTimetable,
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "tail") { Spacer(Modifier.height(8.dp)) }
            }
            }
            if (windowLayout.isDualPane) {
                com.muyao.wanzaihyperos.ui.design.AdaptiveTwoPane(
                    modifier = Modifier.fillMaxSize(),
                    layout = windowLayout,
                    primary = { homeList(false) },
                    secondary = { homeList(true) },
                )
            } else {
                homeList(false)
            }
        }
        if (previewOnly) {
            homeContent()
        } else {
            PullToRefresh(
            isRefreshing = refreshing,
            onRefresh = {
                if (previewOnly) return@PullToRefresh
                refreshing = true
                graph.fetch {
                    try {
                        // 教务那份要那只隐藏 WebView 在才发（同首刷的判据）；没挂载就不发，别白失败。
                        readHomeSource {
                            if (graph.jwEngine.isAttached) { com.muyao.wanzaihyperos.data.repo.catchingActive { graph.jwTimetable.refresh() } }
                            com.muyao.wanzaihyperos.data.repo.catchingActive { graph.todoBoard.refresh() }
                            com.muyao.wanzaihyperos.data.repo.catchingActive { graph.rollcall.refresh() }
                        }
                        com.muyao.wanzaihyperos.data.repo.catchingActive { graph.szty.refresh() }
                    } finally {
                        refreshing = false
                    }
                }
            },
            pullToRefreshState = pullState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = statusBarTopPadding()),
            refreshTexts = listOf(AppI18n.s(R.string.i18n_main_0161), AppI18n.s(R.string.i18n_main_0162), AppI18n.s(R.string.i18n_main_0163), AppI18n.s(R.string.i18n_main_0164)),
        ) {
                homeContent()
            }
        }

        HomeFloatingHeader(
            chrome = chrome,
            look = look,
            previewOnly = previewOnly,
            modifier = Modifier.align(Alignment.TopStart),
        )
        if (liquidStatusPanel) {
            // Same window, same glass stack, topmost child: the page owns the panel instead of a
            // separate Popup window. Everything below is inert unless the ball is actually held.
            HomeBallStatusMorphOverlay(
                host = ballStatusHost,
                backdrop = skyBackdrop,
                shaderPrograms = statusLiquidPrograms,
                morphAnimating = ballMorphAnimating,
            )
        }
        }
        },
    )
}

@Composable
private fun HomeFloatingHeader(
    chrome: com.muyao.wanzaihyperos.ui.design.liquid.PageChrome,
    look: SkyLook,
    previewOnly: Boolean,
    modifier: Modifier = Modifier,
) {
    // 顶栏那一行：左「柒合院」（搜索钮由顶栏自己画在最右）；滚动时仅在 graphicsLayer 阶段衰减透明度，避免逐像素重组。
    val headerAlpha by remember(chrome) { derivedStateOf { if (chrome.progress < com.muyao.wanzaihyperos.ui.design.AppColors.VEIL_DEAD_ZONE) 1f else 0f } }
    if (!previewOnly && headerAlpha > 0.01f) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(start = Dims.screenH, end = 66.dp, top = statusBarTopPadding())
                .height(52.dp)
                .graphicsLayer { alpha = (1f - chrome.progress * 2.2f).coerceIn(0f, 1f) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization.current.homeTitle.ifBlank { AppI18n.s(R.string.app_name) },
                fontSize = Type.caption,
                color = look.ink.copy(alpha = 0.82f),
            )
        }
    }
}

private data class HomeStatusPanelPlacement(
    val rect: Rect,
    val opensAbove: Boolean,
)

/**
 * 首页状态球长按的液态玻璃反馈面板（A+B 第一阶段）。
 *
 * 它由主页面的同一棵组合树、同一份 `skyBackdrop` 承接，不是一个独立 `Popup` 窗口：
 * 状态球的真实屏幕矩形是 source，量好的面板矩形是 target，`LiquidMenuMorphMotion`
 * 负责水滴展开/收束，`LiquidMenuMorphSurface` 负责折射、高光与 `contentBlur`。
 * 松手时把 `host.isHeld` 立刻改回 false，弹簧只换目标值、不清速度 —— 中途松手就是
 * 同一个液面反向收回去，而不是先播完展开再关。
 *
 * 只有 `liquidStatusPanel` 为真时这个组合才会被调用；关闭液态玻璃/10U 流畅模式/
 * 减弱动效时这里连组合都不会发生，面板完全交还给 [AiBallStatusTooltip]。
 */
@Composable
private fun HomeBallStatusMorphOverlay(
    host: AiBallStatusTipHost,
    backdrop: LayerBackdrop,
    shaderPrograms: State<LiquidMenuShaderPrograms?>,
    /** 融球展开/收束动画期间为 true：供页面暂停静态玻璃的逐帧 backdrop 采样。 */
    morphAnimating: MutableState<Boolean>,
) {
    val text = host.description
    val programs = shaderPrograms.value
    val density = LocalDensity.current
    val motion = remember { LiquidMenuMorphMotion() }
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(animationScope = scope) }
    // The vendor menu fades the whole morph surface while it collapses back into its anchor.
    // Without that tail the glass lobe would pop off the ball at the last settled frame.
    val panelAlpha = remember { Animatable(0f) }
    val textMeasurer = rememberTextMeasurer()
    val textStyle = MiuixTheme.textStyles.footnote1
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var activeSource by remember { mutableStateOf<Rect?>(null) }
    var panelAlive by remember { mutableStateOf(false) }

    val rootNow = root
    val rootOrigin = rootNow?.takeIf { it.isAttached }
        ?.let { runCatching { it.localToScreen(Offset.Zero) }.getOrNull() }
    val viewport = if (rootNow != null && rootOrigin != null && rootNow.size.width > 0 && rootNow.size.height > 0) {
        Rect(rootOrigin, Size(rootNow.size.width.toFloat(), rootNow.size.height.toFloat()))
    } else null
    val placement = remember(text, activeSource, viewport, density.density, density.fontScale, textStyle) {
        val source = activeSource
        val frame = viewport
        if (source == null || frame == null) {
            null
        } else with(density) {
            val margin = 12.dp.toPx()
            val gap = 8.dp.toPx()
            val width = minOf(240.dp.toPx(), (frame.width - margin * 2f).coerceAtLeast(96.dp.toPx()))
            val maxHeight = (frame.height - margin * 2f).coerceAtLeast(64.dp.toPx())
            val textWidth = (width - 52.dp.toPx()).coerceAtLeast(1f).roundToInt()
            val measured = textMeasurer.measure(
                text = AnnotatedString(text),
                style = textStyle,
                overflow = TextOverflow.Ellipsis,
                maxLines = 4,
                constraints = Constraints(maxWidth = textWidth),
            )
            // 44dp = 面板自身的 10dp 内边距 ×2 + 文字块 12dp ×2；短句自然收窄，不铺空板。
            val height = (measured.size.height.toFloat() + 44.dp.toPx())
                .coerceAtLeast(64.dp.toPx())
                .coerceAtMost(maxHeight)
            val minLeft = frame.left + margin
            val maxLeft = (frame.right - margin - width).coerceAtLeast(minLeft)
            val left = (source.center.x - width / 2f).coerceIn(minLeft, maxLeft)
            val above = source.top - gap - height
            val opensAbove = above >= frame.top + margin
            val minTop = frame.top + margin
            val maxTop = (frame.bottom - margin - height).coerceAtLeast(minTop)
            val top = (if (opensAbove) above else source.bottom + gap).coerceIn(minTop, maxTop)
            HomeStatusPanelPlacement(Rect(left, top, left + width, top + height), opensAbove)
        }
    }

    LaunchedEffect(host.isHeld) {
        if (!host.isHeld) return@LaunchedEffect
        // Capture the ball once on the rising edge; dragging during the hold must not move the
        // panel. Reading the bounds inside the coroutine (not as a composition key) keeps the
        // ball's per-frame screen rect from invalidating this overlay while the list scrolls.
        if (activeSource == null) {
            activeSource = host.screenBounds
                ?: snapshotFlow { host.screenBounds }.filterNotNull().first()
        }
    }
    LaunchedEffect(host.isHeld, placement) {
        val target = placement?.rect
        if (host.isHeld) {
            if (target == null) return@LaunchedEffect
            val source = activeSource ?: host.screenBounds ?: return@LaunchedEffect
            val radius = with(density) { 26.dp.toPx() }
            if (!panelAlive || !motion.initialized) {
                motion.initialize(source, target, radius, density.density)
                panelAlive = true
            } else {
                motion.updateTarget(target, radius)
            }
            morphAnimating.value = true
            coroutineScope {
                launch { panelAlpha.animateTo(1f, tween(120)) }
                launch { motion.animateTo(true) }
            }
        } else if (panelAlive) {
            // Retarget while every spring still carries its live velocity: lifting mid-open
            // reverses the liquid field instead of finishing it first. The alpha tail matches the
            // vendor menu so the source lobe fades into the ball instead of popping at the end.
            coroutineScope {
                launch { panelAlpha.animateTo(0f, tween(300)) }
                if (motion.initialized) launch { motion.animateTo(false) }
            }
            panelAlive = false
            activeSource = null
            morphAnimating.value = false
        }
    }
    DisposableEffect(Unit) {
        onDispose { morphAnimating.value = false }
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = panelAlpha.value }
            .onGloballyPositioned { root = it },
    ) {
        val current = placement
        val origin = rootOrigin
        if (!motion.initialized || current == null || origin == null || !(panelAlive || host.isHeld)) {
            return@Box
        }
        val appearance = io.github.neoruaa.glasmio.core.LocalGlassAppearance.current
        val glassColors = io.github.neoruaa.glasmio.core.LocalGlassColors.current
        val isDarkSurface = MiuixTheme.colorScheme.background.luminance() < 0.5f
        val panelColors = remember(glassColors, isDarkSurface) {
            if (isDarkSurface) {
                glassColors.copy(
                    container = Color(0xFF2A2F3A).copy(alpha = 0.56f),
                    content = Color(0xFFF4F6FA),
                )
            } else {
                glassColors.copy(
                    container = Color.White.copy(alpha = 0.62f),
                    content = Color(0xFF151922),
                )
            }
        }
        val local = current.rect.topLeft - origin
        Box(
            Modifier
                .offset { IntOffset(local.x.roundToInt(), local.y.roundToInt()) }
                .size(
                    width = with(density) { current.rect.width.toDp() },
                    height = with(density) { current.rect.height.toDp() },
                ),
        ) {
            // Keep theme-matched bright translucent liquid glass instead of flipping pitch-black
            // over darker wallpaper regions.
            androidx.compose.runtime.CompositionLocalProvider(
                io.github.neoruaa.glasmio.core.LocalGlassAppearance provides appearance.copy(
                    adaptiveColorScheme = false,
                    materialAlphaMultiplier = (appearance.materialAlphaMultiplier * 0.55f).coerceAtMost(0.58f),
                ),
                io.github.neoruaa.glasmio.core.LocalGlassColors provides panelColors,
            ) {
                LiquidMenuMorphSurface(
                    motion = motion,
                    screenOrigin = current.rect.topLeft,
                    backdrop = backdrop,
                    exportChildBackdrop = false,
                    sourcePortal = null,
                    shaderPrograms = programs,
                    menuScale = { 1f },
                    transformOrigin = TransformOrigin(0.5f, if (current.opensAbove) 1f else 0f),
                    highlight = highlight,
                    // The ball is a solid face, not a glass control: one glass lobe fuses the
                    // droplet with the panel while the live ball stays drawn underneath.
                    sourceHasGlassBackground = true,
                    content = { _ ->
                        Box(
                            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = text,
                                style = textStyle,
                                color = LocalGlassColors.current.content,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                    },
                )
            }
        }
    }
}

/**
 * 深色天空上**狀態欄圖標必須變白**。
 *
 * 這不是配色偏好：`enableEdgeToEdge()` 依主題決定圖標明暗，而夜航/暮色/相冊
 * 的天空比深色主題還深 —— 淺色主題下就是「黑圖標壓在黑天空上」。
 * 只在本頁活著時改，離場還原成它進來前的值（通常是主題給的那一份）。
 */
@Composable
private fun HomeStatusBarIcons(
    chrome: com.muyao.wanzaihyperos.ui.design.liquid.PageChrome,
    lightSkyIcons: Boolean,
    canMove: Boolean,
    active: Boolean,
) {
    val animatedCollapse by androidx.compose.animation.core.animateFloatAsState(chrome.progress, label = "homeStatusCollapse")
    val statusCollapse = if (canMove) animatedCollapse else chrome.progress
    val searchExpanded = com.muyao.wanzaihyperos.ui.search.LocalSearchMotion.current?.expanded == true
    var effectiveActive by remember { mutableStateOf(active && !searchExpanded) }
    LaunchedEffect(active, searchExpanded, canMove) {
        val target = active && !searchExpanded
        if (target) effectiveActive = true
        else {
            if (canMove) kotlinx.coroutines.delay(if (searchExpanded) 30L else 95L)
            effectiveActive = false
        }
    }
    LightStatusBarIcons(
        light = com.muyao.wanzaihyperos.ui.home.homeUsesLightStatusIcons(
            lightSkyIcons, chrome.sampledTopLuminance, statusCollapse,
        ),
        active = effectiveActive,
    )
}

@Composable
private fun LightStatusBarIcons(light: Boolean, active: Boolean) {
    val context = LocalContext.current
    val window = (context as? Activity)?.window ?: return
    DisposableEffect(light, window, active) {
        if (!active) return@DisposableEffect onDispose { }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val previous = controller.isAppearanceLightStatusBars
        controller.isAppearanceLightStatusBars = !light
        onDispose { controller.isAppearanceLightStatusBars = previous }
    }
}

private val LocalHomeHeroMotion = staticCompositionLocalOf<State<HomeHeroMotion>?> { null }

/** 「今天」大标题 + 星期/日期 + 一句真实的课程状态（不写问候语、不写每日一句）。 */
@Composable
internal fun HomeSkyHeader(
    now: LocalDateTime,
    look: SkyLook,
    remainingCount: Int,
    /** 今天一共有几节课（不是「还剩几节」）。0 与「都上完了」是两件事，副行必须分开说。 */
    todayCount: Int,
    nextStart: LocalTime?,
    loading: Boolean,
    failure: String?,
    compact: Boolean,
    /** 这一屏画的究竟是哪一份 —— 副行那句「来自学在城院」只能由它决定（审计 v3 #4 第 2 轮第 7 条）。 */
    slotSource: com.muyao.wanzaihyperos.data.schedule.SlotSource,
    /** 教务走到哪一步（`JwVerdict.name`）—— 退到另一份时那句实话要用它。 */
    jwVerdict: com.muyao.wanzaihyperos.data.schedule.JwVerdict =
        com.muyao.wanzaihyperos.data.schedule.JwVerdict.NOT_STARTED,
    /** 画的是教务那份、但它是**上次存的**（首页自己不重取，N3）。 */
    jwIsStale: Boolean = false,
    /** 跨卡边的状态球；状态仍与业务数据同源。 */
    ballState: com.muyao.wanzaihyperos.ui.design.ai.AiBallState,
    onCardGeometry: (Float, Float) -> Unit,
    courseEnabled: Boolean,
    courseContent: @Composable (String) -> Unit,
    taskFactText: String? = null,
    ballPresentation: AiBallPresentation? = AiBallPresentation.Home,
    ballWork: AiBallWork = AiBallWork(),
    coordinateMotion: Boolean = false,
    statusTipScene: MotionSceneController? = null,
    /** Page-owned liquid panel; null keeps the ball's own lightweight `AiBallStatusTooltip`. */
    ballStatusTipHost: AiBallStatusTipHost? = null,
    morphState: com.muyao.wanzaihyperos.nav.HomeMorphState? = null,
    ballOnEnd: Boolean = false,
    /** 状态球是否处于拖动/回弹运动态；供页面在球交互期暂停静态玻璃采样。 */
    onBallMotionActive: ((Boolean) -> Unit)? = null,
) {
    val weekLabel = WEEKDAYS.getOrElse(now.dayOfWeek.value - 1) { "" }
    val ink = look.ink
    val subline = when {
        loading -> AppI18n.s(R.string.i18n_main_0167)
        // ★ 第 6 轮 §4②：以前这里固定说「课表没取到，去课表页看看」，
        //   而下面算出来的 `failure` 已经带了名分（"学在城院那份没取到：…" / "教务那份…"），
        //   却一个字都没上屏 ⇒ 那句注释是假的。现在真把带名分的那句画出来。
        failure != null -> failure
        // ★ 2026-10-31 真机：周六（今天一节没有）副行写「今天的课上完了」——
        //   remainingCount 为 0 既可能是「全上完了」也可能是「今天压根没课」，
        //   这两件事对读的人完全不同：前者值得恭喜，后者是一句空话。分开说。
        // ★ 返工总单 B1（语言层）：第三行是**球的话**，不是又一句课表统计。
        //   稿 `docs/B4-12-BALL-AS-CORE.md` §4：「脸说情绪，字说事实，字不许重复脸说过的话」。
        //   所以这里写的是把那张脸反译成人话（`AiBall.lineOf`），与读屏念的同一句。
        //   课表统计并没有丢：下一节几点、还剩几节都在下面那张「此刻」卡里。
        ballState == com.muyao.wanzaihyperos.ui.design.ai.AiBallState.Focus && nextStart != null &&
            java.time.Duration.between(now.toLocalTime(), nextStart).toMinutes() in 0..59 ->
            AppI18n.f(R.string.i18n_main_0168, java.time.Duration.between(now.toLocalTime(), nextStart).toMinutes())
        taskFactText != null -> taskFactText
        else -> com.muyao.wanzaihyperos.ui.design.ai.AiBall.lineOf(ballState)
    }
    // ★ 尾部那句来源标注不是装饰：教务那份还没爬到（首页**不会**自己去爬，
    //   登录要走课表页藏着的 WebView）时，这里画的是学在城院那一份。
    //   独立审计 v3 #4 抓到的正是"首页一直画另一份却不说话"。

    val density = LocalDensity.current
    val ballDiameter = if (compact) 96.dp else 104.dp
    val ballBox = ballDiameter + AiBall.HIT_SLOP * 2
    val ballMotion = remember { mutableStateOf(HomeHeroMotion.Zero) }
    // 只把「球是否真的在动」这一位报给页面：拖动/回弹时 contact 或位移非零，静止后归零。
    // 用 derivedStateOf 折叠逐帧位移，页面只在 true/false 翻转时重组一次，避免每帧整页刷新。
    val reportBallMotion = rememberUpdatedState(onBallMotionActive)
    val ballMotionActive = remember(ballMotion) {
        derivedStateOf {
            val m = ballMotion.value
            kotlin.math.abs(m.xPx) > 0.5f || kotlin.math.abs(m.yPx) > 0.5f || m.contact > 0.01f
        }
    }
    LaunchedEffect(ballMotionActive) {
        snapshotFlow { ballMotionActive.value }.collect { reportBallMotion.value?.invoke(it) }
    }
    DisposableEffect(Unit) { onDispose { reportBallMotion.value?.invoke(false) } }
    var dateHeight by remember { mutableStateOf(0f) }
    var cardHeight by remember { mutableStateOf(0f) }
    val cardTopTarget = ballBox / 2
    val homeMotion = rememberMotion()
    val coordinateActive = coordinateMotion && LocalPageActive.current && homeMotion.canMove
    DisposableEffect(coordinateActive, density.density) {
        ballMotion.value = HomeHeroMotion.Zero
        onDispose { ballMotion.value = HomeHeroMotion.Zero }
    }
    val cardTop by androidx.compose.animation.core.animateDpAsState(
        targetValue = cardTopTarget,
        animationSpec = if (homeMotion.canMove) androidx.compose.animation.core.spring(
            dampingRatio = com.muyao.wanzaihyperos.ui.design.Motion.FEEDBACK_DAMPING,
            stiffness = com.muyao.wanzaihyperos.ui.design.Motion.FEEDBACK_STIFFNESS,
        ) else androidx.compose.animation.core.snap(),
        label = "home-ball-card-offset",
    )
    LaunchedEffect(dateHeight, cardHeight, cardTop) {
        if (dateHeight > 0f && cardHeight > 0f) {
            onCardGeometry(dateHeight + cardTop.value, cardHeight)
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .onSizeChanged { dateHeight = with(density) { it.height.toDp().value } }
                .graphicsLayer {
                    val response = ballMotion.value
                    translationX = response.dateXPx
                    translationY = response.dateYPx
                }
                .padding(top = 4.dp, bottom = 8.dp),

            verticalAlignment = Alignment.Bottom,
        ) {
            androidx.compose.material3.Text(
                text = AppI18n.f(R.string.i18n_main_0169, now.monthValue, now.dayOfMonth),
                style = androidx.compose.material3.MaterialTheme.typography.displaySmall.copy(
                    fontSize = if (compact) Type.homeDateCompact else Type.homeDate,
                    lineHeight = if (compact) Type.lineHomeDateCompact else Type.lineHomeDate,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = ink,
                modifier = Modifier.weight(1f),
            )
            Text(text = weekLabel, fontSize = Type.caption, color = ink,
                modifier = Modifier.padding(start = 8.dp, bottom = 5.dp))
        }
        Box(Modifier.fillMaxWidth()) {
            Box(Modifier.padding(top = cardTop)) {
                Column(Modifier.onSizeChanged { cardHeight = with(density) { it.height.toDp().value } }) {
                    androidx.compose.runtime.CompositionLocalProvider(LocalHomeHeroMotion provides ballMotion) {
                        if (courseEnabled) {
                            courseContent(subline)
                        } else {
                            Column(Modifier.fillMaxWidth()
                                .graphicsLayer {
                                    val response = ballMotion.value
                                    translationX = response.cardXPx
                                    translationY = response.cardYPx
                                }
                                .background(MiuixTheme.colorScheme.surface, com.kyant.capsule.ContinuousRoundedRectangle(38.dp))
                                .padding(
                                    start = if (ballOnEnd) 20.dp else 136.dp,
                                    end = if (ballOnEnd) 136.dp else 20.dp,
                                    top = 18.dp,
                                    bottom = 22.dp,
                                )
                                .heightIn(min = 64.dp)) {
                                Text(text = subline, color = MiuixTheme.colorScheme.onSurface,
                                    fontSize = Type.secondary)
                            }
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth()) {
                val ball: @Composable () -> Unit = {
                    Box(
                        Modifier
                            .align(if (ballOnEnd) Alignment.TopEnd else Alignment.TopStart)
                            .padding(start = if (ballOnEnd) 0.dp else 14.dp, end = if (ballOnEnd) 14.dp else 0.dp)
                            .homeMorphSource("home-ball", morphState, corners = com.muyao.wanzaihyperos.nav.HomeMorphCorners(capsule = true))
                            .graphicsLayer {
                                alpha = if (morphState?.isBallHiddenOnHome == true) 0f else 1f
                            },
                    ) {
                        AiBall(
                            state = ballState,
                            diameter = ballDiameter,
                            stateDescription = if (ballState == com.muyao.wanzaihyperos.ui.design.ai.AiBallState.Waiting) {
                                AiBall.lineOf(ballState)
                            } else if (ballState == com.muyao.wanzaihyperos.ui.design.ai.AiBallState.Focus &&
                                nextStart != null && java.time.Duration.between(now.toLocalTime(), nextStart).toMinutes() in 0..59) {
                                AppI18n.f(R.string.i18n_main_0168, java.time.Duration.between(now.toLocalTime(), nextStart).toMinutes())
                            } else if (failure != null || loading) subline else taskFactText,
                            modifier = Modifier,
                            presentation = ballPresentation,
                            work = ballWork,
                            statusTipScene = statusTipScene,
                            statusTipHost = ballStatusTipHost,
                            onMotion = if (coordinateMotion) { offset, contact ->
                                ballMotion.value = HomeHeroMotion.fromPx(offset.x, offset.y, contact,
                                    density.density, coordinateActive, homeMotion.canMove)
                            } else null,
                        )
                    }
                }
                ball()
            }
        }
    }
}

/**
 * 「此刻」玻璃卡。
 *
 * 它是整個 P0.5 的驗收物：背後必須是**真的天空採樣層**。
 * `GlassBackdropHost` 給的 liveness 只有在天空真的畫過之後才變 Alive，
 * 所以第一幀是實心、之後才成玻璃 —— 這正是我們要的「最壞只是不糊，不會出黑」。
 */
@Composable
internal fun FocusGlassCard(
    backdrop: io.github.neoruaa.glasmio.glass.render.backdrops.LayerBackdrop,
    compact: Boolean,
    plan: TodayPlan?,
    focus: FocusNow,
    loading: Boolean,
    /** 保留预览调用签名；只有实际首页的本地 observation 能启动卡沿反馈。 */
    fetching: Boolean,
    /** 已经过「画得出课就不说没取到」这道闸门的失败话术（调用点传 shownFailure）。 */
    shownFailure: String?,
    week: Int?,
    now: LocalDateTime,
    /** 这一屏的天空。卡面字色要从它**算**，不是从主题猜。 */
    look: SkyLook,
    /** 相册档：身后是他自己的照片 ⇒ 亮度**未知**，不许拿来推算字色。 */
    skyIsPhoto: Boolean,
    /** 相册档那张照片量出来的亮度（`wallpaperStats`）；真解不出像素时为 null ⇒ 退回两端兜。 */
    photoStats: WallpaperStats?,
    openRollcall: TronRollcall?,
    onClick: () -> Unit,
    onOpenRollcall: () -> Unit,
    statusText: String,
    ballState: com.muyao.wanzaihyperos.ui.design.ai.AiBallState,
    taskFactText: String? = null,
    homeObservation: HomeBallObservation? = null,
    homeResultRevision: Long = 0L,
    homeErrorRevision: Long = 0L,
    homeSources: List<HomeFeedbackSource> = emptyList(),
    homeFeedbackEnabled: Boolean = false,
    morphState: com.muyao.wanzaihyperos.nav.HomeMorphState? = null,
    ballOnEnd: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val motion = com.muyao.wanzaihyperos.ui.design.rememberMotion()
    val material = if (motion.glassIsTranslucent) LocalBarMaterial.current else BarMaterial.SOLID
    val isDark = colors.background.luminance() < 0.5f
    val faceAlpha = if (material == BarMaterial.SOLID) cardFaceAlpha(material, isDark) else
        (cardFaceAlpha(material, isDark) *
            com.muyao.wanzaihyperos.ui.design.glass.glassOpacityFactor()).coerceIn(0f, 1f)
    val backdrops = remember(skyIsPhoto, photoStats, colors.background, look) {
        when {
            skyIsPhoto && photoStats != null -> photoBackdrops(photoStats, colors.background)
            skyIsPhoto -> listOf(Color.Black, Color.White)
            else -> look.cardBackdrops(colors.background)
        }
    }
    val faces = remember(backdrops, colors.surfaceContainer, faceAlpha) {
        backdrops.map { faceOverSky(it, colors.surfaceContainer, faceAlpha) }
    }
    val fallbackInk = cardInkWorstCase(faces)
    val liquid = material == BarMaterial.LIQUID

    val slot = focus.slot
    val headline: String
    val subline: String?
    if (slot != null) {
        headline = slot.courseName.ifBlank { AppI18n.s(R.string.i18n_data_sched_0011) }
        subline = buildList {
            add(slot.periodLabel)
            if (slot.room.isNotBlank()) add(slot.room)
            if (focus.ongoing) {
                focus.end?.let { add(AppI18n.f(R.string.i18n_main_0170, it.format(TIME_HM))) }
            } else {
                focus.start?.let { add(AppI18n.f(R.string.i18n_main_0171, it.format(TIME_HM))) }
            }
        }.joinToString(" · ").ifBlank { null }
    } else {
        headline = plan?.headline ?: when {
            loading -> AppI18n.s(R.string.i18n_main_0167)
            shownFailure != null -> AppI18n.s(R.string.i18n_main_0172)
            else -> AppI18n.s(R.string.i18n_main_0173)
        }
        subline = plan?.detail
    }
    // 板 `.focus-card .live` 是**状态胶囊**（上课中 / 下一节）。
    // 没有状态可说的时候不要拿「第 N 周」去填那个位置：那一行下面 meta 已经写了周次，
    // 顶栏胶囊也写着周次 —— 同一屏出现三次同一个数（复评 2026-10-21）。
    val chip = when {
        focus.ongoing -> AppI18n.s(R.string.i18n_main_0174)
        slot != null -> AppI18n.s(R.string.i18n_main_0175)
        else -> ""
    }
    val signIn = openRollcall?.let {
        if (it.endTime.isBlank()) AppI18n.s(R.string.i18n_main_0176) else AppI18n.f(R.string.i18n_main_0177, it.endTime)
    }

    val ballMotion = LocalHomeHeroMotion.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var lifecycleStarted by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, _ ->
            lifecycleStarted = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val feedbackActive = homeFeedbackEnabled && LocalPageActive.current && lifecycleStarted
    var feedback by remember { mutableStateOf(HomeFeedbackState()) }
    val currentFeedback = homeObservation?.let {
        feedback.observe(it, homeResultRevision, homeErrorRevision, feedbackActive)
    } ?: HomeFeedbackState()
    LaunchedEffect(currentFeedback) { feedback = currentFeedback }
    LaunchedEffect(currentFeedback.successRevision) {
        currentFeedback.successRevision?.let { revision ->
            delay(1_800)
            feedback = feedback.expire(revision)
        }
    }
    val rimAlpha = remember { Animatable(0f) }
    var rimTicket by remember { mutableStateOf(0L) }
    LaunchedEffect(feedbackActive, motion.canMove, currentFeedback.ticket, currentFeedback.response) {
        val newResponse = currentFeedback.ticket > rimTicket
        rimTicket = currentFeedback.ticket
        rimAlpha.snapTo(0f)
        if (newResponse && feedbackActive && motion.canMove && currentFeedback.response != AiBallResponse.None) {
            rimAlpha.snapTo(.65f)
            rimAlpha.animateTo(0f, tween(260))
        }
    }
    val headlineInStatus = slot == null && shownFailure == null && !loading &&
        ballState == com.muyao.wanzaihyperos.ui.design.ai.AiBallState.Done
    val statusTitle = when {
        shownFailure != null || loading ||
            ballState == com.muyao.wanzaihyperos.ui.design.ai.AiBallState.Waiting -> AiBall.lineOf(ballState)
        focus.minutes != null && slot != null && (focus.ongoing || focus.minutes in 0..59) ->
            if (focus.ongoing) AppI18n.f(R.string.i18n_main_0178, focus.minutes) else AppI18n.f(R.string.i18n_main_0168, focus.minutes)
        headlineInStatus -> headline
        taskFactText != null -> taskFactText
        else -> AiBall.lineOf(ballState)
    }
    val statusDetail = homeStatusDetail(homeStatusDetail(statusText,
        if (headlineInStatus) AiBall.lineOf(ballState) else statusTitle),
        if (focus.ongoing) AiBall.lineOf(ballState) else headline)
    val inlineDetail = statusDetail.takeIf { shownFailure == null && it.length <= 24 }.orEmpty()
    val statusCaption = remember(chip, inlineDetail) {
        listOf(chip, inlineDetail).filter { it.isNotBlank() }.joinToString(" · ")
    }
    val failedRefreshVisible = homeObservation?.let { !it.reading && it.failed } == true
    val shoulderTitle = when {
        homeObservation?.waiting == true -> AiBall.lineOf(com.muyao.wanzaihyperos.ui.design.ai.AiBallState.Waiting)
        homeObservation?.reading == true -> HomeFeedbackSource.readingTitle(homeSources)
        failedRefreshVisible -> AppI18n.s(R.string.i18n_main_0179)
        currentFeedback.successRevision != null -> AppI18n.s(R.string.i18n_main_0180)
        else -> statusTitle
    }
    val failedSources = remember(homeSources) { homeSources.filter { it.errorText != null } }
    val baseCaption = if (failedRefreshVisible && failedSources.isNotEmpty()) {
        listOf(chip, failedSources.joinToString("、") { it.label }).filter { it.isNotBlank() }.joinToString(" · ")
    } else statusCaption
    val displacedBusinessStatus = statusTitle.takeIf { shoulderTitle != it &&
        (headlineInStatus || (slot != null && focus.minutes != null && (focus.ongoing || focus.minutes in 0..59))) }
    val shoulderCaption = listOfNotNull(displacedBusinessStatus, baseCaption.takeIf { it.isNotBlank() })
        .distinct().joinToString(" · ")
    // Keep original source detail visible when the transient shoulder replaces its inline copy.
    val failureDetails = remember(failedRefreshVisible, failedSources, statusDetail) {
        if (failedRefreshVisible) failedSources.mapNotNull { it.detailUnlessReported(statusDetail) }.distinct() else emptyList()
    }
    val appearance = io.github.neoruaa.glasmio.core.LocalGlassAppearance.current
    androidx.compose.runtime.CompositionLocalProvider(
        io.github.neoruaa.glasmio.core.LocalGlassAppearance provides appearance.copy(adaptiveColorScheme = liquid),
    ) {
    // Shadow the legacy preview argument: only live Home observations enable this animation.
    val fetching = feedbackActive && homeObservation?.reading == true
    GlassSurface(
        backdrop = backdrop,
        modifier = Modifier
            .fillMaxWidth()
            .homeMorphSource("focus", morphState, corners = com.muyao.wanzaihyperos.nav.HomeMorphCorners(38f, continuous = true))
            .graphicsLayer {
                val response = ballMotion?.value ?: HomeHeroMotion.Zero
                translationX = response.cardXPx
                translationY = response.cardYPx
            }
            .dropShadow(
                // Use analytic RoundedCornerShape for the shadow pass so HWUI avoids per-frame
                // generic Bezier-path Gaussian blur while GlassSurface keeps its squircle outline.
                shape = RoundedCornerShape(38.dp),
                shadow = androidx.compose.ui.graphics.shadow.Shadow(
                    radius = 20.dp,
                    // DpOffset，不是 IntOffset：这层 API 要的是 dp
                    offset = androidx.compose.ui.unit.DpOffset(0.dp, 8.dp),
                    color = Color(0xFF373024),
                    alpha = 0.10f,
                ),
            )
            .retrievalGlow(
                active = fetching,
                cornerRadius = 38.dp,
                color = colors.primary,
            )
            .drawWithContent {
                drawContent()
                val alpha = if (!feedbackActive) 0f else if (motion.canMove) rimAlpha.value
                    else if (failedRefreshVisible || currentFeedback.successRevision != null) .25f else 0f
                if (alpha > 0f) {
                    val stroke = 1.5.dp.toPx()
                    drawRoundRect(
                        color = (if (currentFeedback.response == AiBallResponse.Error || failedRefreshVisible) colors.error else colors.primary).copy(alpha = alpha),
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(38.dp.toPx()),
                        style = Stroke(stroke),
                    )
                }
            },
        shape = com.kyant.capsule.ContinuousRoundedRectangle(38.dp),
        material = if (liquid) io.github.neoruaa.glasmio.glass.NavigationGlassMaterial.Clear else null,
        navigationSurfaceColor = if (liquid) null else colors.surfaceContainer.copy(alpha = faceAlpha),
        navigationSurfaceAlphaMultiplier = 1f,
        sampleBackdrop = material != BarMaterial.SOLID,
    ) {
        val titleInk = if (liquid) androidx.compose.material3.LocalContentColor.current else fallbackInk.main
        val quietInk = titleInk.copy(alpha = 0.82f)
        val statusInk = if (liquid && !skyIsPhoto) look.ink else titleInk
        val statusStyle = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(
            color = if (statusInk.luminance() > 0.5f) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.55f),
            blurRadius = 2f,
        ))
        val bodyStyle = if (liquid) TextStyle(shadow = androidx.compose.ui.graphics.Shadow(
            color = if (titleInk.luminance() > 0.5f) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.55f),
            blurRadius = 2f,
        )) else TextStyle.Default
        Column(Modifier.fillMaxWidth().then(com.muyao.wanzaihyperos.ui.home.homeCardImageModifier()).padding(horizontal = 16.dp, vertical = 8.dp)) {
            val ballReserve = if (compact) 120.dp else 128.dp
            Column(
                Modifier.fillMaxWidth().padding(
                    start = if (ballOnEnd) 0.dp else ballReserve,
                    end = if (ballOnEnd) ballReserve else 0.dp,
                ).clipToBounds()
                    .heightIn(min = if (compact) 44.dp else 48.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Crossfade(
                    targetState = shoulderTitle,
                    modifier = Modifier.fillMaxWidth().clipToBounds().semantics { liveRegion = LiveRegionMode.Polite },
                    animationSpec = if (motion.canMove && feedbackActive) tween(150) else snap(),
                    label = "home-status-shoulder",
                ) { title -> Text(text = title, fontSize = Type.bodyEmphasis, lineHeight = Type.lineHomeStatus,
                    fontWeight = Type.weightTitle, color = statusInk, style = statusStyle,
                    modifier = Modifier.fillMaxWidth()) }
                if (shoulderCaption.isNotBlank()) Text(text = shoulderCaption,
                    modifier = Modifier.background(colors.surface.copy(alpha = if (isDark) 0.72f else 0.78f), RoundedCornerShape(8.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                    fontSize = Type.caption, lineHeight = Type.lineCaption, color = statusInk, style = statusStyle)
            }
            Spacer(Modifier.height(6.dp))
            Column(
                Modifier.fillMaxWidth()
                    .pressScaleFeedback()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = AppI18n.s(R.string.i18n_main_0166),
                    ) { onClick() },
            ) {
                if (!headlineInStatus) Text(text = headline,
                    fontSize = if (compact) Type.homeFocusCompact else Type.homeFocus,
                    lineHeight = if (compact) Type.lineHomeFocusCompact else Type.lineHomeFocus,
                    fontWeight = Type.weightTitle, color = titleInk, style = bodyStyle)
                val courseMeta = listOfNotNull(subline, slot?.teacher?.takeIf { it.isNotBlank() }).joinToString(" · ")
                if (courseMeta.isNotBlank()) Text(text = courseMeta,
                    fontSize = Type.caption, lineHeight = Type.lineCaption, color = quietInk, style = bodyStyle)
                signIn?.let { Text(text = it, fontSize = Type.caption, lineHeight = Type.lineCaption,
                    color = titleInk, style = bodyStyle) }
            }
            if (statusDetail.isNotBlank() && (inlineDetail.isBlank() || baseCaption != statusCaption)) Text(
                text = statusDetail,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                fontSize = Type.caption, lineHeight = Type.lineCaption, color = titleInk, style = bodyStyle,
            )
            failureDetails.forEach { detail -> Text(
                text = detail, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                fontSize = Type.caption, lineHeight = Type.lineCaption, color = titleInk, style = bodyStyle,
            ) }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FocusButton(label = AppI18n.s(R.string.i18n_main_0181), filled = openRollcall == null,
                    onClick = onClick, modifier = Modifier.weight(1f))
                FocusButton(label = AppI18n.s(R.string.i18n_main_0182), filled = openRollcall != null,
                    onClick = onOpenRollcall,
                    modifier = Modifier.weight(1f).homeMorphSource("focus-rollcall", morphState, armOnPress = true, corners = com.muyao.wanzaihyperos.nav.HomeMorphCorners(capsule = true)))
            }
        }
    }
    }
}

/**
 * 焦点卡右侧的倒计时环：正在上 = 剩余时间；下一节 = 距上课还有多久。
 *
 * 尺寸按板 `.ring{width:55px;height:55px}` + `::before{inset:5px}` × 0.886
 * ⇒ **49dp 外圈、4.4dp 厚**。旧的 62dp / 2.5dp 是「细线大环」，
 * 板上是「短粗的一弧」，观感差一整档。弧线端点用 Butt ——
 * conic-gradient 的扫掠端本来就是平的，Round 会把缺口填掉。
 */
@Composable
private fun CountdownRing(
    minutes: Long,
    fraction: Float,
    track: Color,
    accent: Color,
) {
    Box(Modifier.size(49.dp), contentAlignment = Alignment.Center) {
        // fraction < 0 = 没有进度可表达：退化成纯数字，不给一圈假的满环。
        if (fraction < 0f) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = minutes.coerceAtMost(999).toString(),
                    fontSize = 12.sp,
                    fontWeight = Type.weightTitle,
                    letterSpacing = (-0.02).em,
                    color = accent,
                    style = TextStyle(fontFeatureSettings = Type.tabular),
                    maxLines = 1,
                    lineHeight = 13.sp,
                )
                Text(
                    text = AppI18n.s(R.string.i18n_main_0183),
                    fontSize = Type.micro,
                    color = accent.copy(alpha = 0.72f),
                    maxLines = 1,
                    lineHeight = 12.sp,   // 第 9 轮审计：#11 的地板是 10sp，9sp 的行高连字都放不下
                )
            }
            return@Box
        }
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 4.4.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke),
                topLeft = Offset(inset, inset),
                size = arcSize,
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = stroke),
                topLeft = Offset(inset, inset),
                size = arcSize,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = minutes.coerceAtMost(999).toString(),
                // 板 `.ring b{font-size:14px;font-weight:750;letter-spacing:-.02em}` × 0.886 ⇒ 12sp
                fontSize = 12.sp,
                fontWeight = Type.weightTitle,
                letterSpacing = (-0.02).em,
                color = accent,
                style = TextStyle(fontFeatureSettings = Type.tabular),
                maxLines = 1,
                lineHeight = 13.sp,
            )
            Text(
                // 板 `.ring small{font-size:7.5px}` ⇒ 6.6sp，落在本工程的 floor(8sp) 之下，
                // 取 8sp（`Type.micro`）。这一格只有「分钟」两个字，不影响读表。
                text = AppI18n.s(R.string.i18n_main_0183),
                fontSize = Type.micro,
                color = accent.copy(alpha = 0.72f),
                maxLines = 1,
                lineHeight = 12.sp,   // 第 9 轮审计：#11 的地板是 10sp，9sp 的行高连字都放不下
            )
        }
    }
}

@Composable
private fun FocusButton(
    label: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WanzaiButton(onClick = onClick, prominent = filled, modifier = modifier) {
        androidx.compose.material3.Text(label, fontSize = Type.summary, fontWeight = FontWeight.Medium,
            color = if (filled && MiuixTheme.colorScheme.background.luminance() < 0.5f) Color.White else androidx.compose.material3.LocalContentColor.current)
    }
}

/**
 * 今天的時間線（紙面卡，不再疊一層玻璃）。
 *
 * 為什麼用紙面而不是玻璃：玻璃是**這片天空**的語彙，一屏上只留「此刻」那一塊；
 * 再疊兩三塊半透明，就會變成「發白/看不清」的老問題（材質厚度要單調）。
 *
 * 時間**只用 `PeriodClock` 算得出來的值**：學校日曆 + 他填的那份。
 * 算不出就只寫節次 —— 不編一個「10:00」出來。
 */
@Composable
internal fun TodayTimelineCard(
    slots: List<TronScheduleSlot>,
    week: Int?,
    now: LocalDateTime,
    times: List<Pair<String, String>>,
    loading: Boolean,
    failure: String?,
    onOpenTimetable: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 2.dp),
    ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 正文前图标（业主 2026-11-07：「再写一套图标放在正文前来标识」）。
                // 分区标题前那一枚，与设置页的彩色磁贴不是同一套：这里是**线性细笔**，
                // 尺寸跟着字走（15dp），不抢标题的视觉重量。
                BodyMark(
                    icon = MarkIcon.Schedule,
                    tint = colors.primary,
                    modifier = Modifier.padding(end = 7.dp),
                )
                Text(
                    text = AppI18n.s(R.string.i18n_main_0184),
                    style = io.github.neoruaa.glasmio.core.IosTypography.title3,
                    fontWeight = Type.weightTitle,
                    color = colors.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (week == null) AppI18n.s(R.string.i18n_main_0185) else AppI18n.f(R.string.i18n_data_sched_0018, week),
                    style = TextStyle(fontFeatureSettings = Type.tabular),
                    fontSize = Type.caption,
                    color = colors.primary,
                    modifier = Modifier
                        .pressScaleFeedback()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClickLabel = AppI18n.s(R.string.i18n_main_0166),
                        ) { onOpenTimetable() },
                )
            }
            Spacer(Modifier.height(6.dp))
            // 先判数据在不在路上/是不是取不到，再判「今天有没有课」——
            // 顺序反了就会在课表还在加载时写「今天没有课」，那是在替学校服务器撒谎。
            if (loading) {
                Text(
                    text = AppI18n.s(R.string.i18n_main_0167),
                    fontSize = Type.secondary,
                    color = colors.onSurfaceVariantSummary,
                )
                return@Column
            }
            if (failure != null) {
                Text(
                    text = AppI18n.s(R.string.i18n_main_0188),
                    fontSize = Type.secondary,
                    color = colors.onSurfaceVariantSummary,
                )
                return@Column
            }
            if (week == null) {
                Text(
                    text = AppI18n.s(R.string.i18n_main_0189),
                    fontSize = Type.secondary,
                    color = colors.onSurfaceVariantSummary,
                )
                return@Column
            }
            slots.forEachIndexed { idx, slot ->
                val start = parseClock(PeriodClock.startOf(times, slot.periodStart))
                val end = parseClock(PeriodClock.endOf(times, slot.periodEnd))
                val nowT = now.toLocalTime()
                val isPast = end != null && !nowT.isBefore(end)
                val isNow = start != null && end != null &&
                    !nowT.isBefore(start) && nowT.isBefore(end)
                TimelineRow(
                    slot = slot,
                    start = PeriodClock.startOf(times, slot.periodStart),
                    isPast = isPast,
                    isNow = isNow,
                    last = idx == slots.lastIndex,
                )
            }
    }
}

@Composable
private fun TimelineRow(
    slot: TronScheduleSlot,
    start: String?,
    isPast: Boolean,
    isNow: Boolean,
    last: Boolean,
) {
    val colors = MiuixTheme.colorScheme
    // 板 --faint（时间列、空心点、副行都吃它）：浅 #9B9589。
    // onSurfaceVariantSummary 是 --sub(#736E64)，比板上的淡字深一档。
    val faint = if (colors.background.luminance() < 0.5f) Color(0xFF83888C) else Color(0xFF9B9589)
    val contentAlpha = if (isPast) 0.46f else 1f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 行高由内容决定：课名折两行时行会变高。时间轴必须跟着这段高度画，
            // 否则固定 38dp 的线会在每一行中间断掉，看上去像一节节碎掉的虚线。
            .height(IntrinsicSize.Min)
            .padding(vertical = 7.dp)
            .alpha(contentAlpha),
    ) {
        Column(
            // 板 `.trow .time{width:46px}` × 0.886 ⇒ **41dp**，而且是**左对齐**
            //（`Alignment.End` 会让时间的起点比分区头右移 23dp，复评量的就是这条）。
            // 「第8-9节」那种长串在节次列里，不在这个时间列里，所以 41dp 够用。
            modifier = Modifier.width(41.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = start ?: "",
                // 板 `.trow .time{font-size:10.5px;font-weight:600;color:var(--faint)}` ⇒ 9.3sp 淡字
                fontSize = Type.caption,
                fontWeight = Type.weightBody,
                color = faint,
                style = TextStyle(fontFeatureSettings = Type.tabular),
                maxLines = 1,
            )
            // 板子时间列只有一行「15:20」；节次挪到右边副行，不占第二行。
        }
        // 時間軸：每行自己畫一段，最後一行不往下接。點與點之間是連續的。
        // 板 `.trow .rail{width:14px}` + `::before{left:5px;width:1px;background:var(--line-strong)}`
        //    + `i{left:2px;top:5px;width:7px;height:7px;border:1.5px solid var(--faint);background:var(--phone)}`
        //    + `.current i{background:var(--accent);border-color:var(--accent);box-shadow:0 0 0 4px var(--accent-soft)}`
        // × 0.886 ⇒ 轨宽 12.4dp、线 0.3dp、点直径 6.2dp（描边 1.3dp）、当前点外圈 3.5dp 的 accent-soft。
        // 原来 radius=3.5f/4.5f 用的是**像素**，在这台 3.5x 屏上只有 1dp —— 点小到看不见。
        Canvas(
            modifier = Modifier
                // 轨宽就是板 `.trow .rail{width:14px}` ⇒ 12.4dp，不再另包 4dp
                //（那 8dp 让课名从 69dp 漂到 72dp+，整列右移一格）。
                .width(12.4.dp)
                .fillMaxHeight(),
        ) {
            val cx = size.width / 2f
            drawLine(
                color = if (colors.background.luminance() < 0.5f)
                    Color(0xFFFFFFFF).copy(alpha = 0.18f)
                else Color(0xFF1A1917).copy(alpha = 0.16f),
                // 末行从**点下方**起画：原来那一段 0→45% 整条被点本身盖住，
                // 末行等于没有轨（复评 2026-10-21）。
                start = Offset(cx, if (last) size.height * 0.28f else 0f),
                end = Offset(cx, size.height),
                strokeWidth = 0.9.dp.toPx(),
            )
            val dotY = size.height * 0.28f
            val r = 3.1.dp.toPx()
            if (isNow) {
                drawCircle(
                    color = colors.primary.copy(alpha = 0.11f),
                    radius = r + 3.5.dp.toPx(),
                    center = Offset(cx, dotY),
                )
                drawCircle(color = colors.primary, radius = r, center = Offset(cx, dotY))
            } else {
                // 板上未选中的点是个**空心圈**（底色 = 纸面，描边 = --faint）
                drawCircle(color = colors.background, radius = r, center = Offset(cx, dotY))
                drawCircle(
                    color = faint,
                    radius = r,
                    center = Offset(cx, dotY),
                    style = Stroke(width = 1.3.dp.toPx()),
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = slot.courseName.ifBlank { AppI18n.s(R.string.i18n_data_sched_0011) },
                    // 板 `.trow .name{font-size:12.5px;font-weight:650}` × 0.886 ⇒ 11sp
                    fontSize = Type.secondary,
                    fontWeight = Type.weightBody,
                    color = if (isNow) colors.primary else colors.onBackground,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                )
                if (isNow) {
                    Text(
                        // 板 `.trow .now{font-size:8.5px;font-weight:700;color:var(--accent);
                        //      background:var(--accent-soft);padding:3px 6px}` ⇒ 7.5sp/8sp、2.7×5.3dp
                        text = AppI18n.s(R.string.i18n_main_0190),
                        fontSize = Type.micro,
                        fontWeight = Type.weightTitle,
                        color = colors.primary,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .clip(RoundedCornerShape(Dims.chipCorner))
                            .background(colors.primary.copy(alpha = 0.11f))
                            .padding(horizontal = 5.5.dp, vertical = 2.5.dp),
                    )
                }
            }
            val meta = buildList {
                if (slot.periodLabel.isNotBlank()) add(slot.periodLabel)
                if (slot.room.isNotBlank()) add(slot.room)
                if (slot.teacher.isNotBlank()) add(slot.teacher)
                if (slot.slotLabel.isNotBlank()) add(slot.slotLabel)
                if (slot.statusLabel.isNotBlank()) add(slot.statusLabel)
            }.joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    fontSize = Type.caption,
                    color = if (slot.statusLabel.isNotBlank()) colors.error
                    else colors.onSurfaceVariantSummary,
                    maxLines = 2,
                )
            }
        }
    }
}

/** 進行中的簽到：時效性最高，放在時間線下面，一眼看到。 */
@Composable
private fun RollcallBanner(title: String, deadline: String, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    AppCard(
        modifier = Modifier
            .pressScaleFeedback()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Dims.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(Dims.chipCorner))
                    .background(Color(0xFFD14A2E).copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center,
            ) {
                TileGlyph(TileIcon.Rollcall, Color(0xFFD14A2E), Modifier.size(21.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title.ifBlank { AppI18n.s(R.string.i18n_main_0191) },
                    fontSize = Type.body,
                    fontWeight = Type.weightBody,
                    color = colors.onBackground,
                    maxLines = 1,
                )
                Text(
                    text = if (deadline.isBlank()) AppI18n.s(R.string.i18n_main_0192) else AppI18n.f(R.string.i18n_main_0193, deadline),
                    fontSize = Type.caption,
                    color = Color(0xFFD14A2E),
                )
            }
            Text(text = "›", fontSize = Type.title, color = colors.onSurfaceVariantSummary)
        }
    }
}

/**
 * 首页「课堂签到」一格（稿 `home`：`h3 课堂签到` + `button.btn 进入` + 一句 notice）。
 *
 * 与 [RollcallBanner] 的区别：Banner 只在**真有一场进行中的签到**时才有东西可画；
 * 这一格是**常驻分区**——没有要签的到也是一种状态，如实说没有，比整格消失更可信
 * （消失会让人以为是加载失败）。
 */
@Composable
internal fun RollcallSection(
    open: TronRollcall?,
    onOpen: () -> Unit,
    narrow: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BodyMark(
                // MarkIcon 里没有「签到」这一枚；签到站的入口形状是扫码，用 Scan。
                icon = MarkIcon.Scan,
                tint = colors.primary,
                modifier = Modifier.padding(end = 7.dp),
            )
            Text(
                text = if (narrow) AppI18n.s(R.string.i18n_data_0059) else AppI18n.s(R.string.i18n_main_0194),
                style = if (narrow) androidx.compose.ui.text.TextStyle(fontSize = Type.bodyEmphasis)
                    else io.github.neoruaa.glasmio.core.IosTypography.title3,
                fontWeight = Type.weightTitle,
                color = colors.onBackground,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .homePressFeedback()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClickLabel = AppI18n.s(R.string.i18n_main_0195),
                    ) { onOpen() },
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                Text(text = AppI18n.s(R.string.i18n_main_0196), fontSize = Type.caption, color = colors.primary)
            }
        }
        Spacer(Modifier.height(6.dp))
        if (open == null) {
            Text(
                text = AppI18n.s(R.string.i18n_main_0197),
                fontSize = Type.secondary,
                color = colors.onSurfaceVariantSummary,
            )
        } else if (narrow) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .homePressFeedback()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClickLabel = AppI18n.s(R.string.i18n_main_0195),
                        onClick = onOpen,
                    ),
            ) {
                Text(text = open.title.ifBlank { AppI18n.s(R.string.i18n_main_0191) }, fontSize = Type.secondary,
                    color = colors.onBackground)
                Text(text = if (open.endTime.isBlank()) AppI18n.s(R.string.i18n_main_0192) else AppI18n.f(R.string.i18n_main_0198, open.endTime),
                    fontSize = Type.caption, color = colors.primary)
            }
        } else {
            RollcallBanner(
                title = open.title,
                deadline = open.endTime,
                onClick = onOpen,
            )
        }
        Spacer(Modifier.height(6.dp))

    }
}

/**
 * 页尾那颗描边按钮（稿 `.bottom-action .btn.outline`）。
 *
 * 为什么自己画而不用 Miuix 的 TextButton：稿上这两颗是 44dp 高、圆角 12、1dp 描边、文字用主色，
 * 而 TextButton 的默认高度是 36dp、没有描边。改全局 Button 令牌会牵动所有页面（`DesignTokensTest`
 * 钉着那一档），所以只在这一处按稿画。
 */
@Composable
private fun BottomActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .pressScaleFeedback()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = text,
            ) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = Type.secondary,
            color = colors.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 要处理：只列前三件，剩下的去待办页。 */
@Composable
internal fun TodoSummaryCard(
    state: ListState<TodoBoard>,
    /** 这一刻真的在等一场取数（由调用点按「没有结论 + 有一笔在途」算好）。 */
    fetching: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val board = (state as? ListState.Content)?.items?.firstOrNull()
    // ★ 跨來源按「急迫程度」排，而不是按分组顺序取前三条。
    //   分组顺序是「学在城院在前、门户在后」，于是门户里明天就截止的那条永远露不出来；
    //   过期的（还没交的旧作业）也一直被压在下面 —— 那等于帮人把迟交的事藏起来。
    //   没有截止时间的条目排在最后，保持它们原有的相对顺序（不编一个时间）。
    val items = board?.groups?.flatMap { it.items }.orEmpty()
        .let { TodoNext.ordered(it, java.time.LocalDateTime.now()) }
    // ★ 这里以前写的是 state is ListState.FirstLoad。单独用它不成立：startRefresh 在没有内容时
    //   原样返回 FirstLoad（ListState.kt:130），于是 FirstLoad 既可能是「正在取」、也可能是
    //   「还没人发起过」。两件事分开问，合并点放在调用点。
    val expired = state is ListState.SessionExpired
    val error = (state as? ListState.Failed)?.error?.userText
    // 未知不得当成 0（data/ListState.kt 的红线）：只有真取到了才敢给数字，其余一律「—」。
    // 曾经这里是 if (all.isEmpty()) "0"，于是加载中/登录失效都显示成「0 件待办」。
    val countText = when (state) {
        is ListState.Content -> (board?.knownTotal ?: items.size).toString()
        is ListState.Empty -> "0"
        else -> "—"
    }
    Column(
        Modifier
            .fillMaxWidth()
            .homePressFeedback()
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClickLabel = AppI18n.s(R.string.i18n_main_0199),
            ) { onClick() }
            .padding(top = 2.dp, bottom = 2.dp),
    ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BodyMark(
                    icon = MarkIcon.Todo,
                    tint = colors.primary,
                    modifier = Modifier.padding(end = 7.dp),
                )
                Text(
                    text = AppI18n.s(R.string.i18n_main_0200),
                    style = io.github.neoruaa.glasmio.core.IosTypography.title3,
                    fontWeight = Type.weightTitle,
                    color = colors.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = countText,
                        fontSize = Type.caption,
                        color = colors.onSurfaceVariantSummary,
                        style = TextStyle(fontFeatureSettings = Type.tabular),
                    )
                    Spacer(Modifier.width(8.dp))
                    // 稿 `home` 这一格的 meta 是「全部待办 ›」。计数是我们多出来的一条：
                    // 取不到时是「—」而不是 0（ListState 红线），所以两个都留：先给数，再给出口。
                    Text(
                        text = AppI18n.s(R.string.i18n_main_0201),
                        fontSize = Type.caption,
                        color = colors.primary,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            when {
                fetching -> Text(
                    text = AppI18n.s(R.string.i18n_main_0202),
                    fontSize = Type.secondary,
                    color = colors.onSurfaceVariantSummary,
                )

                error != null -> Text(
                    text = error,
                    fontSize = Type.caption,
                    color = colors.error,
                    maxLines = 2,
                )

                // 取不到 ≠ 没有。只有真拿到一张板、且板里确实一件都没有，才敢说这句话。
                expired -> Text(
                    text = AppI18n.s(R.string.i18n_main_0203),
                    fontSize = Type.secondary,
                    color = colors.onSurfaceVariantSummary,
                )

                board == null -> Text(
                    text = AppI18n.s(R.string.i18n_main_0204),
                    fontSize = Type.secondary,
                    color = colors.onSurfaceVariantSummary,
                )

                items.isEmpty() -> Text(
                    text = AppI18n.s(R.string.i18n_main_0205),
                    fontSize = Type.secondary,
                    color = colors.onSurfaceVariantSummary,
                )

                else -> items.take(3).forEach { t ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                // 板 `.task .badge{width:28px;height:28px;border-radius:9px;
                                //      background:var(--accent-soft);color:var(--accent)}`（作业那格换 warm）
                                // × 0.886 ⇒ 25dp / 8dp 圆角。
                                // 原来是 `onBackground.copy(0.05)` 的一块**灰方底** —— 复评点名的
                                // 「每个图标都被一个四方块框住」就是这里：板上的底是**带色的**，
                                // 而且浅到只够把字形托出来。
                                .size(25.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (t.title.contains("作业") || t.title.contains("报告") ||
                                        t.title.contains("实验")
                                    ) Color(0xFFB65E3D).copy(alpha = 0.10f)
                                    else colors.primary.copy(alpha = 0.11f),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            val homework = t.title.contains("作业") || t.title.contains("报告") ||
                                t.title.contains("实验")
                            // 板两档：作业 = 暖底 + **文件图形**；普通待办 = accent-soft 底 + 勾。
                            // 未完成的事不能画勾（复评 2026-10-22）。
                            TileGlyph(
                                if (homework) TileIcon.File else TileIcon.Todo,
                                if (homework) Color(0xFFB65E3D) else colors.primary,
                                Modifier.size(13.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = t.title,
                                fontSize = Type.secondary,
                                fontWeight = Type.weightBody,
                                color = colors.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val meta = listOfNotNull(
                                t.subtitle.takeIf { it.isNotBlank() },
                                t.timeText.takeIf { it.isNotBlank() },
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    fontSize = Type.micro,
                                    color = colors.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            text = AppI18n.s(R.string.i18n_main_0206),
                            fontSize = Type.caption,
                            color = colors.primary,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
    }
}

/**
 * 首页「校园跑」一格。
 *
 * 稿 `home` 的结构是：`h3 校园跑` + meta `记录 ›`，然后一张 paper：
 * `本学期累计` / `仅查看记录` / 大数字 + `/ N km` / 进度条 / 一行来源说明。
 *
 * 改之前是把公里数放在标题右端、下面挂一个 25dp 的彩色方块 + 一句状态 —— 那是
 * 「列表条目」的骨架，而这格在稿上是一张**成绩卡**（数字要大，进度要有形）。
 *
 * 红线不变（`data/ListState.kt`）：取不到就写「—」，不画 0.0 公里、不画空进度条当真。
 */
@Composable
internal fun RunSummaryCard(
    state: ListState<SztySnapshot>,
    /** 这一刻真的在等一场取数（由调用点按「没有结论 + 有一笔在途」算好）。 */
    fetching: Boolean,
    onClick: () -> Unit,
    narrow: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val snapshot = (state as? ListState.Content)?.items?.firstOrNull()
    val run = snapshot?.run
    val stale = (state as? ListState.Content)?.meta?.stale == true
    val expired = state is ListState.SessionExpired
    val error = (state as? ListState.Failed)?.error?.userText
    val km = run?.runKm
    val target = run?.runTargetKm
    val status = when {
        fetching -> AppI18n.s(R.string.state_loading)
        expired -> AppI18n.s(R.string.i18n_main_0207)
        error != null -> AppI18n.s(R.string.i18n_main_0208) + error
        run == null -> AppI18n.s(R.string.i18n_main_0209)
        km == null -> AppI18n.s(R.string.i18n_main_0210)
        else -> runRequirementText(run)
    }
    val ratio = if (km != null && target != null && target > 0) {
        (km / target).coerceIn(0.0, 1.0)
    } else {
        null
    }
    Column(
        modifier
            .fillMaxWidth()
            .homePressFeedback()
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClickLabel = AppI18n.s(R.string.i18n_main_0211),
            ) { onClick() }
            .padding(top = 2.dp, bottom = 2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BodyMark(
                icon = MarkIcon.Run,
                tint = colors.primary,
                modifier = Modifier.padding(end = 7.dp),
            )
            Text(
                text = AppI18n.s(R.string.i18n_data_0061),
                style = if (narrow) androidx.compose.ui.text.TextStyle(fontSize = Type.bodyEmphasis)
                    else io.github.neoruaa.glasmio.core.IosTypography.title3,
                fontWeight = Type.weightTitle,
                color = colors.onBackground,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = AppI18n.s(R.string.i18n_main_0212),
                fontSize = Type.caption,
                color = colors.primary,
                modifier = Modifier.heightIn(min = 48.dp).padding(top = 15.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        if (narrow) {
            Text(text = AppI18n.s(R.string.i18n_main_0213), fontSize = Type.caption, color = colors.onBackground)
            OdometerText(text = if (km == null) "--" else kmText(km), fontSize = Type.homeFocusCompact,
                fontWeight = Type.weightTitle, color = colors.primary,
                style = TextStyle(fontFeatureSettings = Type.tabular))
            Text(text = if (target == null) AppI18n.s(R.string.i18n_main_0214) else "/ ${kmText(target)} km",
                fontSize = Type.micro, color = colors.onSurfaceVariantSummary)
        } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = AppI18n.s(R.string.i18n_main_0213),
                fontSize = Type.body,
                fontWeight = Type.weightTitle,
                color = colors.onBackground,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            // 里程是这一页唯一「每次刷新都可能变」的数字 ⇒ 它走码表滚动，
            // 变了能看见，而不是原地换一次字（2026-11-01 抖音那条的「滚动码表」）。
            OdometerText(
                text = if (km == null) "--" else kmText(km),
                fontSize = 30.sp,
                fontWeight = Type.weightTitle,
                color = colors.primary,
                style = TextStyle(fontFeatureSettings = Type.tabular),
            )
            Text(
                text = if (target == null) AppI18n.s(R.string.i18n_main_0215) else " / " + kmText(target) + " km",
                fontSize = Type.caption,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.padding(start = 6.dp, bottom = 4.dp),
            )
        }
        }
        Spacer(Modifier.height(6.dp))
        // 进度条：只在**两个数都真取到**时才画。缺一个就画不出来 ——
        // 用 0 长度冒充「还没跑」与用满格冒充「已达标」都是编。
        if (ratio != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(colors.primary.copy(alpha = 0.13f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(ratio.toFloat())
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.primary),
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        // 稿是「数智体育 · 合成样例，不是你的跑步记录」。我们是真取数，所以写来源与状态：
        // 同一行既交代数据从哪来，也交代这次有没有取到 —— 不另开一行说失败。
        Text(
            // 底行：来源 + 状态。status 里已经出现「数智体育」就不再前缀一次 ——
            // 真机上先量到过「数智体育 · 还没接上数智体育 · 点一下去接」：
            // 第一次修用 startsWith 判，但未接入那支的 status 是「还没接上数智体育 · 点一下去接」，
            // 首字是「还」不是「数」，前缀又加了一遍（2026-11-08 12:26 大字号截图复现）。
            // 判「是否已经提到来源」要看 contains，不是 startsWith。
            text = if (status.contains("数智体育")) status else AppI18n.s(R.string.i18n_main_0216) + status,
            fontSize = if (narrow) Type.micro else Type.body,
            color = colors.onSurfaceVariantSummary,
        )
    }
}

/**
 * 卡片副行：只说「要求多少 / 几次」。
 *
 * 为什么不重用数智体育页那句「已跑 X 公里 · 要求 Y 公里 · N 次」：
 * 这里的公里数已经是右边那个大字，副行再念一遍「已跑 16.8 公里」是同一句话说两次。
 */
private fun runRequirementText(run: SztyRun): String {
    val parts = mutableListOf<String>()
    run.runTargetKm?.let { parts += AppI18n.s(R.string.i18n_main_0217) + kmText(it) + AppI18n.s(R.string.i18n_main_0215) }
    run.runCount?.let { parts += it.toString() + AppI18n.s(R.string.i18n_main_0218) }
    return if (parts.isEmpty()) AppI18n.s(R.string.i18n_main_0219) else parts.joinToString(" · ")
}

/** 「此刻」要讲的那一节课：正在上（含剩余时间）或下一节（含距上课时间）。 */
internal data class FocusNow(
    val slot: TronScheduleSlot?,
    val ongoing: Boolean,
    val start: LocalTime?,
    val end: LocalTime?,
    /** 正在上 = 距下课分钟数；下一节 = 距上课分钟数。null = 没有可说的那一节。 */
    val minutes: Long?,
    /** 正在上的总时长，用来算倒计时环的比例；下一节为 null。 */
    val totalMinutes: Long?,
)

internal fun focusNowOf(
    slots: List<TronScheduleSlot>,
    now: LocalTime,
    times: List<Pair<String, String>>,
): FocusNow {
    val starts = slots.map { parseClock(PeriodClock.startOf(times, it.periodStart)) }
    val ends = slots.map { parseClock(PeriodClock.endOf(times, it.periodEnd)) }
    val ongoing = slots.indices.firstOrNull { i ->
        val s = starts[i]
        val e = ends[i]
        s != null && e != null && !now.isBefore(s) && now.isBefore(e)
    }
    if (ongoing != null) {
        val s = starts[ongoing]!!
        val e = ends[ongoing]!!
        return FocusNow(
            slot = slots[ongoing],
            ongoing = true,
            start = s,
            end = e,
            minutes = java.time.Duration.between(now, e).toMinutes().coerceAtLeast(0),
            totalMinutes = java.time.Duration.between(s, e).toMinutes().coerceAtLeast(1),
        )
    }
    val next = slots.indices.firstOrNull { i ->
        val s = starts[i]
        s != null && s.isAfter(now)
    }
    if (next != null) {
        val s = starts[next]!!
        return FocusNow(
            slot = slots[next],
            ongoing = false,
            start = s,
            end = ends[next],
            minutes = java.time.Duration.between(now, s).toMinutes().coerceAtLeast(0),
            totalMinutes = null,
        )
    }
    return FocusNow(null, false, null, null, null, null)
}

private fun parseClock(raw: String?): LocalTime? {
    val t = raw?.trim().orEmpty()
    if (t.length < 4) return null
    return runCatching { LocalTime.parse(t) }.getOrNull()
}

private val TIME_HM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private val WEEKDAYS: List<String> get() = listOf(AppI18n.s(R.string.i18n_data_sched_0019), AppI18n.s(R.string.i18n_data_sched_0020), AppI18n.s(R.string.i18n_data_sched_0021), AppI18n.s(R.string.i18n_demo_0272), AppI18n.s(R.string.i18n_data_sched_0022), AppI18n.s(R.string.i18n_data_sched_0023), AppI18n.s(R.string.i18n_data_sched_0024))

/**
 * 按压瞬时反馈：按下 0.96、100ms 内到位，松手同速回弹。
 *
 * 只观察指针、不消费事件 —— [GlassSurface] / `Modifier.clickable` 自己的点击语义保持不变。
 * 关闭动效（`motion.canMove == false`）时整段 modifier 不挂载，零动画、零重组。
 */
@Composable
internal fun Modifier.homePressFeedback(enabled: Boolean = true): Modifier =
    pressScaleFeedback(enabled = enabled, active = LocalPageActive.current)

/**
 * 把当前帧冻结进一个 GraphicsLayer 复用像素（视觉逐位不变）。
 *
 * 状态球融球/拖动的那几百毫秒里，快捷按钮和「此刻」卡没有新内容要画；如果它们照常逐帧
 * 重画，每面玻璃都要再采一次全屏 backdrop。冻住后每帧只 `drawLayer` 已录好的同一张，
 * 解冻时（球静止 / 列表开始滚）立即回到实时采样。
 */
private class HomeFrozenLayerState {
    var captured = false
    var width = 0
    var height = 0
    var key: Any? = null
}

@Composable
internal fun Modifier.homeFreezeWhile(frozen: Boolean, cacheKey: Any? = Unit): Modifier {
    val layer = rememberGraphicsLayer()
    val state = remember { HomeFrozenLayerState() }
    LaunchedEffect(frozen) {
        if (!frozen) {
            state.captured = false
            state.width = 0
            state.height = 0
            state.key = null
        }
    }
    if (!frozen) return this
    return this.drawWithContent {
        val width = size.width.toInt()
        val height = size.height.toInt()
        if (width <= 0 || height <= 0) {
            drawContent()
            return@drawWithContent
        }
        if (!state.captured || state.width != width || state.height != height || state.key != cacheKey) {
            layer.compositingStrategy = androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen
            val content = this
            layer.record(IntSize(width, height)) {
                content.drawContent()
            }
            state.captured = true
            state.width = width
            state.height = height
            state.key = cacheKey
        }
        drawLayer(layer)
    }
}

/** 下拉时天空最多再长这么高。再长就把整块画布推出屏幕，收益也不再有。 */
private val PULL_SKY_MAX_EXTRA = 200.dp

/** 画布长高的换算系数：照片底边按 `skyBottomY` 的 0.80 走 ⇒ 1 / 0.80 = 1.25。 */
private const val PULL_SKY_GAIN = 1.25f

/** 模糊半径 = 盒高增量 × 这个系数。200dp 拉满时 20dp 半径，松手跟着回 0。 */
private const val PULL_BLUR_PER_DP = 0.10f
