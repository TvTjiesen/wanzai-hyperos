package com.muyao.wanzaihyperos.ui.main.pages

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import io.github.neoruaa.glasmio.core.GlasmioMotion
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.BasicTextField
import io.github.neoruaa.glasmio.core.GlassQuality
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.util.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muyao.wanzaihyperos.app.AppGraph
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.ui.AppThemeMode
import com.muyao.wanzaihyperos.ui.components.WanzaiButton
import com.muyao.wanzaihyperos.ui.components.WanzaiSwitch
import com.muyao.wanzaihyperos.ui.components.WanzaiOverlayDialog
import com.muyao.wanzaihyperos.ui.components.WanzaiSlider
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton
import com.muyao.wanzaihyperos.ui.design.*
import com.muyao.wanzaihyperos.ui.home.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.toArgb

import com.muyao.wanzaihyperos.data.AppearanceSettings
import com.muyao.wanzaihyperos.ui.WanzaiTheme
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

private const val LAYOUT_SPRING_DAMPING = 1f
private const val LAYOUT_SPRING_STIFFNESS = 450f

private class LiveAppearanceState(private val onThemeMode: (AppThemeMode) -> Unit) :
    kotlin.properties.ReadWriteProperty<Any?, AppearanceSettings> {
    override fun getValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>) = UiPrefs.appearanceSnapshot()
    override fun setValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>, value: AppearanceSettings) {
        val next = value.validated()
        val previous = UiPrefs.appearanceSnapshot()
        if (next == previous) return
        UiPrefs.applyAppearance(next)
        if (next.theme != previous.theme) onThemeMode(appearanceTheme(next.theme))
    }
}

private fun appearanceTheme(name: String) = when (name) {
    "Light" -> AppThemeMode.Light
    "Dark" -> AppThemeMode.Dark
    else -> AppThemeMode.System
}

internal suspend fun commitWallpaperEdit(
    pending: WallpaperEntry?,
    selected: WallpaperEntry?,
    edited: AppearanceSettings,
    persistEntry: suspend (WallpaperEntry) -> Unit,
    publish: (WallpaperEntry?) -> Unit,
) {
    val entry = pending ?: selected?.takeIf { edited.sky == "album" }
    val applied = entry?.copy(panX = edited.panX, panY = edited.panY, zoom = edited.zoom)
    if (applied != null) persistEntry(applied)
    publish(applied)
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppearancePage(
    onClose: () -> Unit,
    graph: AppGraph,
    themeMode: AppThemeMode = AppThemeMode.System,
    onThemeMode: (AppThemeMode) -> Unit = {},
    onOpenCrop: () -> Unit = {},
    modifier: Modifier = Modifier,
    enterSettled: Boolean = true,
    onBackBlockedChange: (Boolean) -> Unit = {},
    heroOriginBounds: Rect? = null,
) {
    var layoutEditing by rememberSaveable { mutableStateOf(false) }
    var skipLayoutExit by remember { mutableStateOf(false) }
    val layoutVisibility = remember { androidx.compose.animation.core.MutableTransitionState(false) }
    SideEffect {
        if (layoutEditing) skipLayoutExit = false
        layoutVisibility.targetState = layoutEditing
    }
    val layoutOverlayActive = layoutEditing || layoutVisibility.currentState || layoutVisibility.targetState
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val motion = rememberMotion()
    val heroScene = com.muyao.wanzaihyperos.ui.main.LocalSettingsHeroProgress.current
    val heroActive = heroOriginBounds != null && heroScene != null && motion.canMove
    var phoneBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var hostWindowOffset by remember { mutableStateOf<Offset?>(null) }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val library = remember(context) { WallpaperLibrary(context) }
    var current by LiveAppearanceState(onThemeMode)
    var entries by remember { mutableStateOf<List<WallpaperEntry>>(emptyList()) }
    val wallpaperSaver = Saver<WallpaperEntry, String>(
        save = { Json.encodeToString(it) }, restore = { runCatching { Json.decodeFromString<WallpaperEntry>(it) }.getOrNull() })
    val selectedSaver = Saver<WallpaperEntry?, String>(
        save = { it?.let { entry -> Json.encodeToString(entry) } ?: "" },
        restore = { runCatching { Json.decodeFromString<WallpaperEntry>(it) }.getOrNull() })
    var selected by rememberSaveable(stateSaver = selectedSaver) { mutableStateOf<WallpaperEntry?>(null) }
    var crop by rememberSaveable(stateSaver = wallpaperSaver) { mutableStateOf(WallpaperEntry("preview", current.panX, current.panY, current.zoom)) }
    val album = current.container != "bare" && current.sky == "album"
    val wallpaperRevision = UiPrefs.wallpaperRev
    val initialWallpaper = remember(context, album, selected?.id, wallpaperRevision) {
        if (!album) null
        else cachedWallpaper(if (selected == null) wallpaperFile(context) else library.file(selected!!))
    }
    var loaded by remember(album, selected?.id, wallpaperRevision) { mutableStateOf(initialWallpaper) }
    var imageLoading by remember(album, selected?.id, wallpaperRevision) { mutableStateOf(album && initialWallpaper == null) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var editorEntry by rememberSaveable(stateSaver = selectedSaver) { mutableStateOf<WallpaperEntry?>(null) }
    var editorImage by remember { mutableStateOf<LoadedWallpaper?>(null) }
    val wallpaperSources = remember { mutableMapOf<String, androidx.compose.ui.layout.LayoutCoordinates>() }
    val sourceStamp = rememberMotionSourceStamp()
    var editorSource by remember { mutableStateOf<WallpaperEditorSource?>(null) }
    fun captureSource(key: String) = WallpaperEditorSource.capture({ wallpaperSources[key] }, { sourceStamp() })
    var editorOrigin by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var editorSharedKey by remember { mutableStateOf<String?>(null) }
    var editorVisible by remember { mutableStateOf(false) }
    val editorReturnAppearance = remember { mutableStateOf<AppearanceSettings?>(null) }
    val editorTransition = remember(editing) { androidx.compose.animation.core.Animatable(0f) }
    val editorSharedAllowed = !current.reduceMotion && motion.canMove && editorSharedKey != null && editorSource?.isValid() == true
    @Composable fun SourceCanvas(key: String, fallback: AppearanceSettings, image: LoadedWallpaper?) {
        WallpaperSourceCanvas(fallback, image, if (editorSharedKey == key) editorReturnAppearance else null, Modifier.fillMaxSize())
    }
    fun clearEditorReturnState() {
        editorReturnAppearance.value = null
        editorSharedKey = null
    }
    fun clearEditor() {
        editing = false
        editorVisible = false
        editorEntry = null; editorImage = null; editorSource = null; editorOrigin = null
        clearEditorReturnState()
    }
    fun closeEditorForSave() {
        editing = false
        editorVisible = false
        editorEntry = null; editorImage = null; editorSource = null; editorOrigin = null
    }
    var confirmReset by remember { mutableStateOf(false) }
    var pendingRemoval by remember { mutableStateOf<WallpaperEntry?>(null) }
    var managingWallpapers by rememberSaveable { mutableStateOf(false) }
    val backBlocked = layoutOverlayActive || managingWallpapers || editing || busy
    LaunchedEffect(backBlocked) { onBackBlockedChange(backBlocked) }
    DisposableEffect(Unit) { onDispose { onBackBlockedChange(false) } }
    BackHandler(enabled = managingWallpapers && !editing) { managingWallpapers = false }
    BackHandler(enabled = layoutOverlayActive && !layoutEditing) { /* Wait for the layout page to leave. */ }
    BackHandler(enabled = busy) { }
    var expandedSections by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val list = rememberLazyListState()
    val scrollProgress by rememberScrollProgress(list)
    fun toggleSection(id: String) {
        val expanding = id !in expandedSections
        expandedSections = ArrayList(if (expanding) expandedSections + id else expandedSections - id)
    }
    suspend fun stageWallpaper(entry: WallpaperEntry) {
        val decoded = loadWallpaper(library.file(entry), 720, 1600, WallpaperBudget(1_200_000, 4_800_000))
            ?: error("Image cannot be decoded")
        currentCoroutineContext().ensureActive()
        editorEntry = entry
        editorImage = decoded
        editing = true
    }
    fun chooseWallpaper(entry: WallpaperEntry) {
        if (busy) return
        editorSharedKey = entry.id
        editorSource = captureSource(entry.id)
        editorOrigin = editorSource?.bounds
        busy = true
        scope.launch {
            try {
                stageWallpaper(entry)
            } catch (cancel: CancellationException) { throw cancel }
            catch (_: Exception) { note = AppI18n.s(R.string.i18n_main_0010) }
            finally { busy = false }
        }
    }
    val latestEnterSettled by rememberUpdatedState(enterSettled)
    LaunchedEffect(album, selected?.id, wallpaperRevision) {
        if (!album) return@LaunchedEffect
        if (loaded != null) {
            imageLoading = false
            return@LaunchedEffect
        }
        snapshotFlow { latestEnterSettled }.first { it }
        val entry = selected
        imageLoading = true
        try {
            if (entry == null) library.ensureBundledDefaultReady()
            val decoded = loadWallpaper(
                if (entry == null) wallpaperFile(context) else library.file(entry),
                720, 1600, WallpaperBudget(1_200_000, 4_800_000),
            )
            currentCoroutineContext().ensureActive()
            if (UiPrefs.wallpaperRev != wallpaperRevision || selected?.id != entry?.id ||
                current.container == "bare" || current.sky != "album") return@LaunchedEffect
            loaded = decoded
            crop = WallpaperEntry(entry?.id ?: "preview", current.panX, current.panY, current.zoom)
            if (decoded == null) note = AppI18n.s(R.string.i18n_main_0011)
        } catch (cancel: CancellationException) { throw cancel }
        catch (_: Exception) { loaded = null; note = AppI18n.s(R.string.i18n_main_0012) }
        finally { imageLoading = false }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(WallpaperLibrary.MAX_ENTRIES)) { uris ->
        if (uris.isEmpty() || busy) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            try {
                val previous = entries.map { it.id }.toSet()
                val (next, rejected) = library.addImages(uris)
                entries = next
                next.firstOrNull { it.id !in previous }?.let {
                    editorSharedKey = null
                    editorSource = null
                    editorOrigin = null
                    stageWallpaper(it)
                }
                note = if (rejected == 0) AppI18n.s(R.string.i18n_main_0013) else AppI18n.f(R.string.i18n_main_0014, rejected)
            } catch (cancel: CancellationException) { throw cancel }
            catch (_: Exception) { note = AppI18n.s(R.string.i18n_main_0015) }
            finally { busy = false }
        }
    }
    LaunchedEffect(editing, editorEntry?.id) {
        val entry = editorEntry
        if (editing && entry != null && editorImage == null) {
            try { stageWallpaper(entry) }
            catch (cancel: CancellationException) { throw cancel }
            catch (_: Exception) { editing = false; note = AppI18n.s(R.string.i18n_main_0016) }
        }
    }
    fun openEditor(sourceKey: String = "current-preview") {
        if (!busy) {
            managingWallpapers = false
            editorEntry = null
            editorImage = loaded
            val actualSource = listOf(sourceKey, "current-preview", "overview-wallpaper")
                .distinct().firstOrNull { captureSource(it) != null }
            editorSharedKey = actualSource
            editorSource = actualSource?.let(::captureSource)
            editorOrigin = editorSource?.bounds
            editing = true
        }
    }
    val bundledWallpaper by produceState<LoadedWallpaper?>(null, library, enterSettled) {
        if (!enterSettled || value != null) return@produceState
        try {
            val entry = library.bundledSea()
            value = loadWallpaper(library.file(entry), 720, 1600, WallpaperBudget(1_200_000, 4_800_000))
        } catch (cancel: CancellationException) { throw cancel }
        catch (_: Exception) { value = null }
    }
    LaunchedEffect(library, enterSettled) {
        if (!enterSettled || entries.isNotEmpty()) return@LaunchedEffect
        try { entries = library.entries() }
        catch (cancel: CancellationException) { throw cancel }
        catch (_: Exception) { note = AppI18n.s(R.string.i18n_main_0017) }
    }
    @Composable fun Preview() {
        ThemeOverviewPreview(current, loaded)
    }
    SharedTransitionLayout {
        val sharedScope = this
        @Composable fun wallpaperSource(key: String): Modifier = with(sharedScope) {
            Modifier.sharedElementWithCallerManagedVisibility(
                sharedContentState = rememberSharedContentState("wallpaper:$key"),
                visible = !(editorVisible && editorSharedAllowed && editorSharedKey == key),
                boundsTransform = BoundsTransform { _, _ -> GlasmioMotion.spring() },
                zIndexInOverlay = 2f,
            )
        }
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val closingHero by remember(heroScene) { derivedStateOf { heroScene?.closing == true } }
    val previewReady by remember(heroActive, heroOriginBounds, list) {
        derivedStateOf {
            heroActive && list.firstVisibleItemIndex == 0 &&
                phoneBoundsInWindow != null && hostWindowOffset != null
        }
    }
    val isHeroFlying by remember(heroActive, heroScene) {
        derivedStateOf {
            heroActive && ((heroScene.progress() < 0.995f) || heroScene.closing)
        }
    }
    Box(modifier.fillMaxSize().onGloballyPositioned { hostWindowOffset = it.positionInWindow() }) {
    if (isHeroFlying) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    val hp = (heroScene?.progress?.invoke() ?: 1f).coerceIn(0f, 1f)
                    alpha = (hp * 1.15f).coerceIn(0f, 1f)
                }
                .background(Color.Black.copy(alpha = 0.10f)),
        )
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (heroActive) {
                    val hp = heroScene.progress().coerceIn(0f, 1f)
                    val chromeP = ((hp - 0.20f) / 0.72f).coerceIn(0f, 1f)
                    alpha = chromeP
                    translationY = 24.dp.toPx() * (1f - chromeP)
                }
            }
            .then(if (heroActive) Modifier.containerBackground(isDark) else Modifier),
    ) {
    SecondaryScaffold(title = AppI18n.s(R.string.i18n_data_0069), onBack = onClose, scrollProgress = scrollProgress,
        modifier = Modifier
            .graphicsLayer { alpha = wallpaperSettingsChromeAlpha(editorTransition.value, sharedTransitionActive = editorSharedAllowed) }
            .then(if (layoutOverlayActive || editing) Modifier.semantics { hideFromAccessibility() } else Modifier),
    ) { padding ->
        LazyColumn(state = list, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(Dims.screenH, padding.calculateTopPadding() + 12.dp, Dims.screenH,
                padding.calculateBottomPadding() + com.muyao.wanzaihyperos.ui.design.liquid.pageBottomInsetDp(com.muyao.wanzaihyperos.ui.design.liquid.LocalNavBarVisible.current)),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "preview") {
                WanzaiCenteredContent {
                AppearanceSection(AppI18n.s(R.string.i18n_main_0018)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { phoneBoundsInWindow = it.boundsInWindow() }
                            .graphicsLayer { alpha = if (isHeroFlying && previewReady) 0f else 1f },
                    ) {
                        PhoneThemePreview { Preview() }
                    }
                    WallpaperEntryRow(
                        label = AppI18n.s(R.string.i18n_main_0019),
                        detail = if (imageLoading) AppI18n.s(R.string.i18n_main_0020) else AppI18n.s(R.string.i18n_main_0021),
                        enabled = !busy && !imageLoading,
                        thumbnail = {
                            SourceCanvas("overview-wallpaper", current.copy(container = "designed"), loaded)
                        },
                        thumbnailModifier = Modifier
                            .wallpaperMotionCoordinates { wallpaperSources["overview-wallpaper"] = it }
                            .then(wallpaperSource("overview-wallpaper")),
                    ) { openEditor("overview-wallpaper") }
                    Text(AppI18n.s(R.string.i18n_main_0022),
                        fontSize = Type.summary, color = colors.onSurfaceVariantSummary)
                    note?.let { Text(it, color = if (motion.highContrast) colors.onSurface else colors.onSurfaceVariantSummary,
                        fontSize = 13.sp, lineHeight = 19.sp) }
                }
                }
            }
            item(key = "section-home") {
                WanzaiCenteredContent(Modifier.padding(horizontal = Dims.screenH)) {
                ThemeExpandableSection(AppI18n.s(R.string.i18n_main_0023), "", SettingIcon.House, "home" in expandedSections, !busy, { toggleSection("home") }) {
                    ThemeSettingSegment {
                        AppearanceToggle(AppI18n.s(R.string.i18n_main_0024), AppI18n.s(R.string.i18n_main_0025), current.container != "bare", !busy) {
                            current = current.copy(container = if (current.container == "bare") "designed" else "bare")
                        }
                        VisualChoice(AppI18n.s(R.string.i18n_main_0026), "", false, !busy && !imageLoading, Modifier.fillMaxWidth(), sampleHeight = 156.dp, sample = {
                            SourceCanvas("current-preview", current.copy(container = "designed"), loaded)
                        }, sampleModifier = Modifier.wallpaperMotionCoordinates { wallpaperSources["current-preview"] = it }.then(wallpaperSource("current-preview"))) { openEditor() }
                    }
                    AppearanceSection(AppI18n.s(R.string.i18n_main_0027)) {
                        // 副标题只写画里确实有的东西：原画是浅水海湾，右下一丛白色雏菊，
                        // 中偏右一条白帆，对岸是青山。不写「静谧/治愈」这类感受词（复审要求）。
                        VisualChoice(AppI18n.s(R.string.i18n_main_0028), "", selected?.id == "builtin-sea", !busy && bundledWallpaper != null, Modifier.fillMaxWidth(), sampleHeight = 120.dp, sample = {
                            val entry = entries.firstOrNull { it.id == "builtin-sea" } ?: WallpaperEntry("builtin-sea")
                            SourceCanvas("builtin-sea", wallpaperEntryAppearance(current, entry), bundledWallpaper)
                        }, sampleModifier = Modifier.wallpaperMotionCoordinates { wallpaperSources["builtin-sea"] = it }.then(wallpaperSource("builtin-sea"))) {
                            editorSharedKey = "builtin-sea"
                            editorSource = captureSource("builtin-sea")
                            editorOrigin = editorSource?.bounds
                            busy = true
                            scope.launch {
                                try {
                                    val entry = library.bundledSea()
                                    entries = library.entries()
                                    stageWallpaper(entry)
                                } catch (cancel: CancellationException) { throw cancel }
                                catch (_: Exception) { note = AppI18n.s(R.string.i18n_main_0029) }
                                finally { busy = false }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(SkyPreset.entries.filter { it != SkyPreset.ALBUM }, key = { it.id }) { sky ->
                                VisualChoice(sky.label, sky.hint, current.sky == sky.id, !busy, Modifier.width(112.dp), sampleHeight = 88.dp, sample = {
                                    SkyPreview(sky, null, 0, 0, Modifier.fillMaxSize())
                                }) { selected = null; current = current.copy(sky = sky.id, container = "designed", customization = current.customization.copy(cardImage = null)) }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WanzaiTextButton(AppI18n.s(R.string.i18n_main_0030), onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }, enabled = !busy, tonal = true, modifier = Modifier.weight(1f))
                            WanzaiTextButton(AppI18n.s(R.string.i18n_main_0031), onClick = { openEditor() },
                                enabled = !busy && !imageLoading, modifier = Modifier.weight(1f))
                        }
                        if (entries.any { it.id != "builtin-sea" }) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (managingWallpapers) AppI18n.s(R.string.i18n_main_0032) else AppI18n.s(R.string.i18n_main_0033),
                                    modifier = Modifier.weight(1f), fontSize = Type.body, fontWeight = Type.weightTitle)
                                if (managingWallpapers) WanzaiTextButton(AppI18n.s(R.string.i18n_main_0034),
                                    onClick = { managingWallpapers = false }, enabled = !busy)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(entries.filter { it.id != "builtin-sea" }, key = { it.id }) { entry ->
                                    Column(Modifier.width(100.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        WallpaperThumbnail(library, entry, selected?.id == entry.id, !busy && !managingWallpapers,
                                            managing = managingWallpapers, enterSettled = enterSettled,
                                            appearance = wallpaperEntryAppearance(current, entry),
                                            returnAppearance = if (editorSharedKey == entry.id) editorReturnAppearance else null,
                                            imageModifier = Modifier.wallpaperMotionCoordinates { wallpaperSources[entry.id] = it }.then(wallpaperSource(entry.id)),
                                            onLongPress = { if (!busy) managingWallpapers = true }) {
                                            if (managingWallpapers) pendingRemoval = entry else chooseWallpaper(entry)
                                        }
                                    }
                                }
                            }
                            if (managingWallpapers) Text(AppI18n.s(R.string.i18n_main_0035),
                                fontSize = 12.sp, color = colors.onSurfaceVariantSummary)
                        }
                    }

                }
                }
            }
            item(key = "home-layout") {
                WanzaiCenteredContent(Modifier.padding(horizontal = Dims.screenH)) {
                io.github.neoruaa.glasmio.ui.GlasmioGroupedList {
                com.muyao.wanzaihyperos.ui.main.pages.redesign.SettingsOverviewRow(
                    icon = SettingIcon.House,
                    tint = Tone.quiet,
                    title = AppI18n.s(R.string.i18n_main_0036),
                    subtitle = AppI18n.s(R.string.i18n_main_0037),
                    onClick = if (busy) null else ({ layoutEditing = true }),
                    trailingChevron = true,
                )
                }
                }
            }
            item(key = "section-colors") {
                WanzaiCenteredContent(Modifier.padding(horizontal = Dims.screenH)) {
                ThemeExpandableSection(AppI18n.s(R.string.i18n_main_0038), "", SettingIcon.Contrast, "colors" in expandedSections, !busy, { toggleSection("colors") }) {
                    ThemeSettingSegment {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("System" to AppI18n.s(R.string.i18n_data_0048), "Light" to AppI18n.s(R.string.i18n_data_0049), "Dark" to AppI18n.s(R.string.i18n_data_0050)).forEach { (id, label) ->
                                VisualChoice(label, "", current.theme == id, !busy, Modifier.weight(1f), sampleHeight = 48.dp,
                                    sample = { ThemeSample(id) }) { current = current.copy(theme = id) }
                            }
                        }
                    }
                    var hexInput by rememberSaveable(current.customization.accentHex) { mutableStateOf(current.customization.accentHex) }
                    ThemeSettingSegment {
                        Text(AppI18n.s(R.string.i18n_main_0039), fontSize = Type.body, fontWeight = Type.weightTitle)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BackgroundPreset.entries.forEach { background ->
                                val selected = current.background == background.id
                                Column(Modifier.weight(1f).clip(RoundedCornerShape(Dims.chipCorner))
                                    .border(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.dividerLine, RoundedCornerShape(Dims.chipCorner))
                                    .clickable(enabled = !busy) { current = current.copy(background = background.id) }
                                    .padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(Dims.chipCorner))
                                        .background(AppColors.pageBrush(false, background)))
                                    Text(background.label, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                    ThemeSettingSegment {
                        AppearanceToggle(AppI18n.s(R.string.i18n_main_0040), AppI18n.s(R.string.i18n_main_0041), current.customization.dynamicColor, !busy) {
                            current = current.copy(customization = current.customization.copy(dynamicColor = !current.customization.dynamicColor))
                        }
                        Text(AppI18n.s(R.string.i18n_main_0042), fontSize = Type.body, fontWeight = Type.weightTitle)
                        val darkAccentPreview = colors.surface.luminance() < 0.5f
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            com.muyao.wanzaihyperos.ui.themeAccentPresets.forEach { preset ->
                                val tint = Color(if (darkAccentPreview) preset.darkHex else preset.lightHex)
                                val selected = current.customization.accent == preset.id && !current.customization.dynamicColor
                                Column(Modifier.weight(1f).clickable(enabled = !busy, role = Role.RadioButton) {
                                    current = current.copy(customization = current.customization.copy(accent = preset.id, dynamicColor = false, accentHex = ""))
                                }.semantics { contentDescription = preset.label; this.selected = selected }, horizontalAlignment = Alignment.CenterHorizontally) {
                                    Canvas(Modifier.size(36.dp)) {
                                        if (selected) drawCircle(tint.copy(alpha = .28f), size.minDimension / 2)
                                        drawCircle(tint, size.minDimension * if (selected) .39f else .46f)
                                        if (selected) drawCircle(Color.White, size.minDimension * .3f, style = androidx.compose.ui.graphics.drawscope.Stroke(size.minDimension * .06f))
                                    }
                                    Text(preset.label, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            val previewHex = hexInput.takeIf { it.matches(Regex("#[0-9a-fA-F]{6}")) }
                            val previewColor = previewHex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: colors.primary
                            BasicTextField(value = hexInput, onValueChange = { value ->
                                hexInput = value.take(7)
                                if (value.matches(Regex("#[0-9a-fA-F]{6}"))) current = current.copy(customization = current.customization.copy(accentHex = value, dynamicColor = false))
                            }, enabled = !busy, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                                textStyle = androidx.compose.ui.text.TextStyle(color = colors.onSurface, fontSize = Type.body),
                                modifier = Modifier.weight(1f).background(colors.background, RoundedCornerShape(Dims.chipCorner)).padding(10.dp),
                                decorationBox = { inner -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.size(14.dp).background(previewColor, CircleShape)); Box(Modifier.weight(1f)) {
                                        if (hexInput.isBlank()) Text("#RRGGBB", color = colors.onSurfaceVariantSummary, fontSize = Type.body); inner()
                                    }
                                } })
                            WanzaiTextButton(AppI18n.s(R.string.i18n_main_0043), enabled = !busy && loaded != null, tonal = false, onClick = {
                                loaded?.let { image ->
                                    val hex = "#" + (image.stats.overall.toArgb() and 0xFFFFFF).toString(16).padStart(6, '0')
                                    hexInput = hex
                                    current = current.copy(customization = current.customization.copy(accentHex = hex, dynamicColor = false))
                                }
                            }, leadingIcon = {
                                Box(Modifier.padding(end = 6.dp).size(14.dp).background(previewColor, CircleShape).border(1.dp, colors.dividerLine, CircleShape))
                            })
                        }
                    }
                    ThemeSettingSegment {
                        Text(AppI18n.s(R.string.i18n_main_0044), fontSize = Type.body, fontWeight = Type.weightTitle)
                        Row(Modifier.fillMaxWidth().background(colors.background, RoundedCornerShape(Dims.containerCorner)).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            listOf("tonal" to AppI18n.s(R.string.i18n_main_0045), "vivid" to AppI18n.s(R.string.i18n_main_0046), "neutral" to AppI18n.s(R.string.i18n_main_0047)).forEach { (id, label) ->
                                val selected = current.customization.colorStyle == id
                                Box(Modifier.weight(1f).clip(RoundedCornerShape(Dims.chipCorner)).background(if (selected) colors.surface else Color.Transparent)
                                    .clickable(enabled = !busy) { current = current.copy(customization = current.customization.copy(colorStyle = id)) }
                                    .padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                                    Text(label, fontSize = Type.body, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                                }
                            }
                        }
                        listOf(AppI18n.s(R.string.i18n_main_0048) to colors.primary, AppI18n.s(R.string.i18n_main_0049) to colors.primaryContainer).forEach { (label, fill) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(label, fontSize = Type.caption, color = colors.onSurfaceVariantSummary, modifier = Modifier.width(54.dp))
                                Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(fill))
                            }
                        }
                    }
                }
                }
            }
            item(key = "section-interaction") {
                WanzaiCenteredContent(Modifier.padding(horizontal = Dims.screenH)) {
                ThemeExpandableSection(AppI18n.s(R.string.i18n_main_0050), "", SettingIcon.Sun, "interaction" in expandedSections, !busy, { toggleSection("interaction") }) {
                    ThemeSettingSegment {
                        AppearanceToggle(AppI18n.s(R.string.i18n_main_0051), AppI18n.s(R.string.i18n_main_0052), current.customization.floatingNavigation, !busy) {
                            current = current.copy(customization = current.customization.copy(floatingNavigation = !current.customization.floatingNavigation))
                        }
                    }
                    ThemeSettingSegment {
                        AppearanceToggle(AppI18n.s(R.string.i18n_main_0053), AppI18n.s(R.string.i18n_main_0054), current.customization.bottomBarGlass, !busy) {
                            current = current.copy(customization = current.customization.copy(bottomBarGlass = !current.customization.bottomBarGlass))
                        }
                    }
                    ThemeSettingSegment {
                        AppearanceToggle(AppI18n.s(R.string.i18n_main_0055), AppI18n.s(R.string.i18n_main_0056), current.customization.bottomBarElasticity, !busy) {
                            current = current.copy(customization = current.customization.copy(bottomBarElasticity = !current.customization.bottomBarElasticity))
                        }
                    }
                    ThemeSettingSegment {
                        AppearanceToggle(AppI18n.s(R.string.i18n_main_0057), AppI18n.s(R.string.i18n_main_0058), current.customization.scrollSpringEnabled, !busy) {
                            current = current.copy(customization = current.customization.copy(scrollSpringEnabled = !current.customization.scrollSpringEnabled))
                        }
                    }
                    ThemeSettingSegment {
                        AppearanceToggle(AppI18n.s(R.string.i18n_main_0059), AppI18n.s(R.string.i18n_main_0060), current.customization.showNavigationBadges, !busy) {
                            current = current.copy(customization = current.customization.copy(showNavigationBadges = !current.customization.showNavigationBadges))
                        }
                    }
                    ThemeSettingSegment {
                        AppearanceSlider(AppI18n.s(R.string.i18n_main_0061), current.customization.topBlur.coerceIn(8, 32) - 8, 24,
                            { current = current.copy(customization = current.customization.copy(topBlur = (it + 8).coerceIn(8, 32))) },
                            { current = current.copy(customization = current.customization.copy(topBlur = (it + 8).coerceIn(8, 32))) },
                            displayValue = { (it + 8).coerceIn(8, 32).toString() })
                    }
                    ThemeSettingSegment {
                        val pagerModes = com.muyao.wanzaihyperos.data.PagerGestureMode.entries
                        val pagerLabels = listOf(AppI18n.s(R.string.i18n_main_0062), AppI18n.s(R.string.i18n_main_0063), AppI18n.s(R.string.i18n_main_0064))
                        ThemePagerMenu(pagerLabels.getOrNull(current.customization.pagerGestureMode.ordinal)
                            ?.takeIf { current.customization.swipePages } ?: AppI18n.s(R.string.action_close), !busy, pagerLabels + AppI18n.s(R.string.action_close)) { index ->
                            val mode = pagerModes.getOrNull(index)
                            current = current.copy(customization = current.customization.copy(
                                swipePages = mode != null, pagerGestureMode = mode ?: current.customization.pagerGestureMode,
                            ))
                        }
                    }
                    ThemeSettingSegment {
                        AppearanceToggle(AppI18n.s(R.string.i18n_main_0065), AppI18n.s(R.string.i18n_main_0066), current.customization.predictiveBack, !busy) {
                            current = current.copy(customization = current.customization.copy(predictiveBack = !current.customization.predictiveBack))
                        }
                    }
                    ThemeSettingSegment {
                        AppearanceToggle(AppI18n.s(R.string.i18n_data_0039), AppI18n.s(R.string.i18n_main_0069), current.reduceMotion, !busy) { current = current.copy(reduceMotion = !current.reduceMotion) }
                    }
                    ThemeSettingSegment {
                        AppearanceToggle(AppI18n.s(R.string.i18n_data_0040), AppI18n.s(R.string.i18n_main_0072), current.reduceTransparency, !busy) { current = current.copy(reduceTransparency = !current.reduceTransparency) }
                    }
                    ThemeSettingSegment(last = true) {
                        WanzaiTextButton(AppI18n.s(R.string.i18n_main_0073), enabled = !busy, onClick = {
                            runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                                .onFailure { note = AppI18n.s(R.string.i18n_main_0074) }
                        })
                    }

                }
                }
            }
            item(key = "glass-quality") {
                WanzaiCenteredContent(Modifier.padding(horizontal = Dims.screenH)) {
                LiquidGlassIntensityControl(
                    selectedKey = current.customization.glassQuality,
                    reduceTransparency = current.reduceTransparency,
                    enabled = !busy,
                    onSelect = { quality ->
                        current = current.copy(
                            glass = if (quality.isLiquidEnabled) "liquid" else "off",
                            opacity = quality.defaultOpacity,
                            customization = current.customization.copy(
                                glassQuality = quality.key,
                                topBlur = current.customization.topBlur.coerceAtLeast(14),
                                navigationBlur = true,
                            ),
                        )
                    },
                )
                }
            }
            item(key = "restore-default") {
                WanzaiCenteredContent(Modifier.padding(horizontal = Dims.screenH)) {
                WanzaiTextButton(AppI18n.s(R.string.i18n_main_0075), enabled = !busy, onClick = { confirmReset = true })
                }
            }
        }
    }
    }
    if (isHeroFlying && previewReady) {
        val origin = heroOriginBounds!!
        val target = phoneBoundsInWindow!!
        val host = hostWindowOffset!!
        val targetWidthDp = with(density) { target.width.toDp() }
        val targetHeightDp = with(density) { target.height.toDp() }
        val phoneW = with(density) { themePreviewWidth(targetWidthDp.value).dp.toPx() }.coerceAtLeast(1f)
        val phoneH = target.height.coerceAtLeast(1f)
        val offsetX = with(density) { (target.left - host.x).toDp() }
        val offsetY = with(density) { (target.top - host.y).toDp() }
        val phoneFrameWidthDp = themePreviewWidth(targetWidthDp.value).dp
        Box(
            Modifier
                .offset(x = offsetX, y = offsetY)
                .size(targetWidthDp, targetHeightDp)
                .graphicsLayer {
                    val p = (heroScene?.progress?.invoke() ?: 1f).coerceIn(0f, 1f)
                    scaleX = lerp(origin.width / phoneW, 1f, p)
                    scaleY = lerp(origin.height / phoneH, 1f, p)
                    translationX = ((origin.left + origin.width / 2f) - (target.left + target.width / 2f)) * (1f - p)
                    translationY = ((origin.top + origin.height / 2f) - (target.top + target.height / 2f)) * (1f - p)
                    alpha = if (closingHero) (p / 0.15f).coerceIn(0f, 1f) else 1f
                },
        ) {
            PhoneThemePreview(elevated = false) { Preview() }
            if (!closingHero) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(phoneFrameWidthDp, targetHeightDp)
                        .graphicsLayer {
                            val p = (heroScene?.progress?.invoke() ?: 1f).coerceIn(0f, 1f)
                            alpha = (1f - p * 2.6f).coerceIn(0f, 1f)
                        }
                        .background(colors.surface, RoundedCornerShape(Dims.cardCorner)),
                    contentAlignment = Alignment.Center,
                ) {
                    BodyMark(MarkIcon.Appearance, tint = colors.onSurface, size = 34.dp)
                }
            }
        }
    }
    if (layoutOverlayActive) {
        // A sibling underneath the sliding page catches touches on the exposed background.
        Box(Modifier.matchParentSize().pointerInput(Unit) {
            awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
        })
    }
    androidx.compose.animation.AnimatedVisibility(
        visibleState = layoutVisibility,
        enter = if (motion.canMove) androidx.compose.animation.slideInHorizontally(
            animationSpec = androidx.compose.animation.core.spring(dampingRatio = LAYOUT_SPRING_DAMPING, stiffness = LAYOUT_SPRING_STIFFNESS),
            initialOffsetX = { it },
        ) else androidx.compose.animation.EnterTransition.None,
        exit = if (motion.canMove && !skipLayoutExit) androidx.compose.animation.slideOutHorizontally(
            animationSpec = androidx.compose.animation.core.spring(dampingRatio = LAYOUT_SPRING_DAMPING, stiffness = LAYOUT_SPRING_STIFFNESS),
            targetOffsetX = { it },
        ) else androidx.compose.animation.ExitTransition.None,
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize()
            .then(if (!layoutEditing) Modifier.semantics { hideFromAccessibility() } else Modifier)) {
            HomeLayoutPage(
                onClose = { layoutEditing = false },
                onPredictiveClose = {
                    skipLayoutExit = true
                    layoutEditing = false
                },
                graph = graph,
                enterSettled = layoutVisibility.currentState,
            )
            if (!layoutEditing) {
                // During exit the outgoing page must not take taps; the shield belongs above
                // that page, never on AnimatedVisibility's stable/entering modifier.
                Box(Modifier.matchParentSize().pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
                }.semantics { hideFromAccessibility() })
            }
        }
    }
    // The overlay keeps the original LazyColumn mounted and prevents source scrolling.
    if (editing) Box(Modifier.matchParentSize().pointerInput(Unit) {
        awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
    }.semantics { hideFromAccessibility() })
    if (editing) {
        val pending = editorEntry
        val initial = if (pending == null) current else wallpaperEntryAppearance(current, pending)
        val preview = if (pending == null) editorImage ?: loaded else editorImage
        if (pending == null || preview != null) WallpaperEditor(initial, preview,
            transition = editorTransition,
            onVisibilityChange = { editorVisible = it },
            onReturnAppearance = { editorReturnAppearance.value = it },
            sharedTransitionActive = { sharedScope.isTransitionActive },
            previewModifier = if (editorSharedAllowed) with(sharedScope) {
                Modifier.sharedElementWithCallerManagedVisibility(
                    sharedContentState = rememberSharedContentState("wallpaper:$editorSharedKey"),
                    visible = editorVisible,
                    boundsTransform = BoundsTransform { _, _ -> GlasmioMotion.spring() },
                    zIndexInOverlay = 2f,
                )
            } else Modifier,
            onCancel = ::clearEditor,
            onDone = { edited ->
                val selectedEntry = selected
                closeEditorForSave()
                busy = true
                scope.launch {
                    try {
                        commitWallpaperEdit(pending, selectedEntry, edited, persistEntry = { library.apply(it) }) { applied ->
                            if (applied != null) {
                                selected = applied; crop = applied
                                entries = entries.map { if (it.id == applied.id) applied else it }
                            } else crop = crop.copy(panX = edited.panX, panY = edited.panY, zoom = edited.zoom)
                            current = edited
                            clearEditorReturnState()
                            if (applied != null) note = AppI18n.s(R.string.i18n_main_0076)
                        }
                    } catch (cancel: CancellationException) { throw cancel }
                    catch (_: Exception) { note = AppI18n.s(R.string.i18n_main_0077) }
                    finally { clearEditorReturnState(); busy = false }
                }
            })
    }
    }
    }
    WanzaiOverlayDialog(
        show = pendingRemoval != null,
        onDismissRequest = { if (!busy) pendingRemoval = null },
        title = AppI18n.s(R.string.i18n_main_0078),
        summary = AppI18n.s(R.string.i18n_main_0079),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WanzaiTextButton(AppI18n.s(R.string.action_cancel), onClick = { pendingRemoval = null }, enabled = !busy, modifier = Modifier.weight(1f))
            WanzaiButton(onClick = {
                val entry = pendingRemoval ?: return@WanzaiButton
                if (busy) return@WanzaiButton
                busy = true
                scope.launch {
                    try {
                        entries = library.remove(entry)
                        wallpaperSources.remove(entry.id)
                        if (selected?.id == entry.id) selected = null
                        pendingRemoval = null
                        note = AppI18n.s(R.string.i18n_main_0080)
                    } catch (cancel: CancellationException) { throw cancel }
                    catch (_: Exception) { note = AppI18n.s(R.string.i18n_main_0081) }
                    finally { busy = false }
                }
            }, enabled = !busy, prominent = true, modifier = Modifier.weight(1f)) { Text(AppI18n.s(R.string.i18n_main_0082)) }
        }
    }
    // 原来是 material3 的 AlertDialog + TextButton：白底、直角、Material 蓝字，在这套
    // 玻璃/Miuix 主题里像另一个 app 的弹窗。改用项目统一的 WanzaiOverlayDialog
    // （减动效时退成实底，两种动效档都有材质），按钮走 WanzaiTextButton，
    // 与「管理账号」「重试公告」那些确认框是同一套。玻璃绘制点在 adapter 文件里，
    // 所以本页仍然不产生任何玻璃绘制点（AppearanceOrderOnceTest 盯着这条）。
    WanzaiOverlayDialog(
        show = confirmReset,
        onDismissRequest = { confirmReset = false },
        title = AppI18n.s(R.string.i18n_main_0083),
        summary = AppI18n.s(R.string.i18n_main_0084),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // 危险操作不能和「取消」长一个样：两个都是灰字按钮时，读者要靠读文字才分得清
            // 哪个是确认，误触代价是整份外观设置被清掉。确认键走实心主色（prominent）。
            WanzaiTextButton(text = AppI18n.s(R.string.action_cancel), onClick = { confirmReset = false },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp))
            WanzaiTextButton(
                text = AppI18n.s(R.string.i18n_main_0085), tonal = true,
                onClick = {
                    current = AppearanceSettings(); selected = null; crop = WallpaperEntry("preview", 0f, 0f, 1f)
                    confirmReset = false
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
private fun VisualChoice(label: String, detail: String, selected: Boolean, enabled: Boolean, modifier: Modifier,
    sampleHeight: androidx.compose.ui.unit.Dp = 64.dp, sample: @Composable BoxScope.() -> Unit, sampleModifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(Dims.cardCorner)
    Column(
        modifier = modifier.clip(shape).background(colors.surface, shape)
            .border(1.dp, if (selected) colors.primary else colors.dividerLine, shape)
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(sampleHeight).then(sampleModifier).clip(RoundedCornerShape(Dims.wallpaperTileCorner)), content = sample)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Dims.chipCorner))
            .background(if (selected) colors.primaryContainer else Color.Transparent).padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label + if (selected) " ✓" else "", fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                color = if (selected) colors.onPrimaryContainer else colors.onSurface)
            if (detail.isNotBlank()) Text(detail, fontSize = Type.caption, lineHeight = 15.sp, color = colors.onSurfaceVariantSummary)
        }
    }
}

/**
 * 概览里的壁纸入口收成一行：左边 44dp 迷你缩略图，中间标题 + 一句说明，行尾一枚指向右的箭头。
 *
 * VisualChoice 是给「可勾选的壁纸/主题选项」用的，它的图区固定 64dp 满宽，摆进概览就成了
 * 第二张和上面真机预览重复的大图（业主复审意见 2）。这里只是通往编辑器的入口，不是选项，
 * 所以不画选中态；[thumbnailModifier] 仍然挂着 overview-wallpaper 的共享转场源，
 * 点开时照样能从小图长成编辑器大图。
 */
@Composable
private fun WallpaperEntryRow(
    label: String,
    detail: String,
    enabled: Boolean,
    thumbnail: @Composable BoxScope.() -> Unit,
    thumbnailModifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(Dims.cardCorner)
    Row(
        modifier = Modifier.fillMaxWidth().clip(shape).background(colors.surface, shape)
            .border(1.dp, colors.dividerLine, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(44.dp).then(thumbnailModifier).clip(RoundedCornerShape(Dims.wallpaperTileCorner)),
            content = thumbnail,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariantSummary)
            if (detail.isNotBlank()) Text(detail, fontSize = Type.caption, lineHeight = 15.sp, color = colors.onSurfaceVariantSummary)
        }
        Canvas(Modifier.size(16.dp).graphicsLayer { alpha = if (enabled) 1f else .38f }) {
            val tint = colors.onSurfaceVariantSummary
            val width = 1.6.dp.toPx()
            drawLine(tint, Offset(size.width * .34f, size.height * .22f), Offset(size.width * .66f, size.height * .5f),
                width, androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(tint, Offset(size.width * .66f, size.height * .5f), Offset(size.width * .34f, size.height * .78f),
                width, androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

@Composable private fun ThemeSample(id: String) {
    Row(Modifier.fillMaxSize()) {
        val variants = if (id == "System") listOf(false, true) else listOf(id == "Dark")
        variants.forEach { dark ->
            Column(Modifier.weight(1f).fillMaxHeight().background(if (dark) PreviewInk.darkPage else PreviewInk.lightPage).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth(.7f).height(4.dp).background(if (dark) Color.White else PreviewInk.darkLine, RoundedCornerShape(Dims.chipCorner)))
                Box(Modifier.fillMaxWidth().height(24.dp).background(if (dark) PreviewInk.darkCard else Color.White, RoundedCornerShape(Dims.chipCorner)))
            }
        }
    }
}

@Composable private fun MaterialSample(id: String) {
    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(PreviewInk.skyTop, PreviewInk.skyBottom)))) {
        Column(Modifier.align(Alignment.Center).fillMaxWidth(.8f).padding(4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { Box(Modifier.fillMaxWidth().height(3.dp).background(PreviewInk.inkLine.copy(alpha = .65f))) }
        }
        Box(Modifier.align(Alignment.Center).size(60.dp, 40.dp).clip(RoundedCornerShape(Dims.chipCorner))
            .background(Color.White.copy(alpha = when (id) { "liquid" -> .3f; "frost" -> .65f; else -> 1f }))) {
            if (id == "liquid") Box(Modifier.fillMaxWidth().height(2.dp).background(Color.White.copy(alpha = .85f)))
        }
    }
}

@Composable private fun LayoutSample(compact: Boolean, wallpaper: Boolean) {
    val colors = MiuixTheme.colorScheme
    Column(Modifier.fillMaxSize().background(if (wallpaper) PreviewInk.wallpaperTint else colors.background).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 8.dp)) {
        repeat(if (compact) 4 else 3) { Box(Modifier.fillMaxWidth().height(if (compact) 8.dp else 10.dp).background(colors.surface, RoundedCornerShape(Dims.chipCorner))) }
    }
}

@Composable
internal fun AppearanceChoice(label: String, selected: Boolean, enabled: Boolean = true, modifier: Modifier = Modifier, subtitle: String? = null, showCheck: Boolean = true, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    WanzaiButton(onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { this.selected = selected }) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(Dims.chipCorner))
            .background(if (selected) colors.primaryContainer else Color.Transparent)
            .padding(horizontal = 4.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, fontSize = 14.sp, color = if (!enabled) colors.onSurfaceVariantSummary else if (selected) colors.onPrimaryContainer else colors.onSurface)
                if (!subtitle.isNullOrBlank()) Text(subtitle, fontSize = Type.caption, color = colors.onSurfaceVariantSummary)
            }
            if (selected && showCheck) Text("✓", color = colors.onPrimaryContainer, modifier = Modifier.padding(start = 6.dp))
        }
    }
}

@Composable
internal fun AppearanceSectionHeader(
    title: String,
    summary: String,
    icon: SettingIcon,
    expanded: Boolean,
    enabled: Boolean,
    toggle: () -> Unit,
    shape: androidx.compose.ui.graphics.Shape,
) {
    val colors = MiuixTheme.colorScheme
    val angle by animateFloatAsState(if (expanded) 180f else 0f, label = "section-chevron")
    val animate = rememberMotion().canMove
    SettingRow(
        icon = icon,
        tint = colors.onSurface,
        title = title,
        subtitle = summary,
        modifier = Modifier.clip(shape).background(colors.surface).semantics {
            stateDescription = if (expanded) AppI18n.s(R.string.i18n_main_0086) else AppI18n.s(R.string.i18n_main_0087)
        },
        onClick = toggle.takeIf { enabled },
        // 箭头是固定 20dp 的图标尾件：mini 屏 347dp + 1.15 倍字号会把它挤到副标题下面，
        // 变成左对齐的一只小箭头（业主报的「展开箭头偏左」），这里强制留在行尾。
        trailingInline = true,
        trailing = {
            Canvas(Modifier.size(20.dp).graphicsLayer { rotationZ = if (animate) angle else if (expanded) 180f else 0f }) {
                val left = Offset(size.width * .25f, size.height * .4f)
                val right = Offset(size.width * .75f, size.height * .4f)
                val middle = Offset(size.width * .5f, size.height * .65f)
                drawLine(colors.onSurfaceVariantSummary, left, middle, 1.5.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(colors.onSurfaceVariantSummary, middle, right, 1.5.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
            }
        },
    )
}

@Composable
private fun AppearanceToggle(title: String, summary: String, checked: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(Modifier.fillMaxWidth().heightIn(min = 56.dp)
        .toggleable(value = checked, interactionSource = interaction, indication = null, enabled = enabled, role = Role.Switch, onValueChange = { onToggle() })
        .pressSpring(interaction).padding(vertical = 6.dp), verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                val colors = MiuixTheme.colorScheme
                Text(title, fontSize = 15.sp, color = colors.onSurface)
                Text(summary, fontSize = 12.sp, lineHeight = 17.sp, color = colors.onSurfaceVariantSummary)
            }
            Box(Modifier.clearAndSetSemantics { }) {
                WanzaiSwitch(checked = checked, label = title, onCheckedChange = { if (enabled) onToggle() },
                    modifier = Modifier.graphicsLayer { alpha = if (enabled) 1f else .45f })
                if (!enabled) Box(Modifier.matchParentSize().pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
                })
            }
        }
    }
}

@Composable
private fun AppearanceSection(title: String, last: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val colors = MiuixTheme.colorScheme
    Column(Modifier.fillMaxWidth().themeSegment(last).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
        content()
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun WallpaperThumbnail(library: WallpaperLibrary, entry: WallpaperEntry, selected: Boolean, enabled: Boolean,
    managing: Boolean = false, enterSettled: Boolean = true, appearance: AppearanceSettings, returnAppearance: State<AppearanceSettings?>? = null,
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier, onLongPress: () -> Unit = {}, onClick: () -> Unit) {
    var image by remember(library, entry.id) { mutableStateOf<LoadedWallpaper?>(null) }
    LaunchedEffect(enterSettled, library, entry.id) {
        if (!enterSettled) return@LaunchedEffect
        try {
            val decoded = loadWallpaper(library.file(entry), 180, 240, WallpaperBudget(80_000, 320_000))
            currentCoroutineContext().ensureActive()
            image = decoded
        } catch (cancel: CancellationException) { throw cancel }
        catch (_: Exception) { image = null }
    }
    val colors = MiuixTheme.colorScheme
    val motion = rememberMotion()
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    var wiggleDirection by remember(entry.id) { mutableIntStateOf(1) }
    val haptics = rememberHaptics()
    val hapticScope = rememberCoroutineScope()
    LaunchedEffect(managing, motion.canMove) {
        if (!managing || !motion.canMove) { wiggleDirection = 1; return@LaunchedEffect }
        wiggleDirection = -1
        while (true) {
            kotlinx.coroutines.delay(170)
            wiggleDirection = -wiggleDirection
        }
    }
    val tilt by animateFloatAsState(
        targetValue = if (managing && motion.canMove) 2.2f * wiggleDirection else 0f,
        animationSpec = if (motion.canMove) androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
        ) else androidx.compose.animation.core.snap(),
        label = "WallpaperManagementWiggle",
    )
    Box(modifier.width(84.dp).height(110.dp)
        .graphicsLayer { rotationZ = if ((entry.id.hashCode() and 1) == 0) tilt else -tilt }
        .clip(RoundedCornerShape(Dims.wallpaperTileCorner))
        .combinedClickable(interactionSource = interaction, indication = null, role = Role.Button,
            enabled = enabled || managing, onClick = { if (!managing) onClick() }, onLongClick = {
                if (!managing) {
                    onLongPress()
                    hapticScope.launch {
                        repeat(3) { pulse ->
                            haptics.tick()
                            if (pulse < 2) kotlinx.coroutines.delay(45)
                        }
                    }
                }
            })
        .pressSpring(interaction)) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().then(imageModifier).clip(RoundedCornerShape(Dims.wallpaperTileCorner))) {
                image?.let { loaded ->
                    WallpaperSourceCanvas(appearance, loaded, returnAppearance, Modifier.fillMaxSize())
                }
            }
            if (selected) Text("✓", color = colors.primary, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).background(colors.surface, RoundedCornerShape(Dims.chipCorner)).padding(4.dp))
            if (managing) {
                val removeInteraction = remember(entry.id) { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Box(Modifier.align(Alignment.TopStart).padding(6.dp)
                    .background(colors.error, RoundedCornerShape(Dims.chipCorner))
                    .clickable(interactionSource = removeInteraction, indication = null, role = Role.Button, onClick = onClick)
                    .pressSpring(removeInteraction).semantics { contentDescription = AppI18n.f(R.string.i18n_main_0088, entry.id) }
                    .padding(horizontal = 7.dp, vertical = 2.dp)) {
                    Text("−", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AppearanceSlider(label: String, value: Int, max: Int, onChange: (Int) -> Unit, onPreview: (Int) -> Unit = {}, displayValue: ((Int) -> String)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Text(label, fontSize = 13.sp); ValueSlider(value, max, false, onChange, onPreview, formatValue = displayValue) }
}

/**
 * 数值滑杆。
 *
 * 内部本轮改走 [WanzaiSlider]（vendor 的液态玻璃滑杆）：原来这里是自绘 Canvas —
 * 一根 4dp 实色轨道加一个圆点，和全站玻璃控件不是一套材质，三档（液态/磨砂/关）
 * 对它也完全无效。现在轨道与手柄的材质由 vendor 按统一 appearance 决定。
 *
 * **保留的行为**：拖动过程中持续回调 [onPreview]（用于实时预览模糊半径/透明度），
 * 松手才回调 [onChange]（真正落盘）。
 * **放弃的行为**：原来拖动被系统取消（指针离开）会回滚到旧值；vendor 滑杆没有取消回调，
 * 现在会保留最后拖动到的值。这个差异只在这类边界手势下出现，且用户看得见数值本身。
 */
@Composable
internal fun ValueSlider(value: Int, max: Int, percent: Boolean = false, onChange: (Int) -> Unit, onPreview: (Int) -> Unit = {}, enabled: Boolean = true, formatValue: ((Int) -> String)? = null) {
    val latestChange by rememberUpdatedState(onChange)
    val latestPreview by rememberUpdatedState(onPreview)
    // vendor 滑杆自己维护拖动中的临时值，这里只记最后一次，松手时落盘。
    var latest by remember(max) { mutableIntStateOf(value) }
    LaunchedEffect(value) { latest = value }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        WanzaiSlider(
            value = value,
            max = max,
            onValueChange = { next -> latest = next; latestPreview(next) },
            onValueChangeFinished = { latestChange(latest) },
            enabled = enabled,
            modifier = Modifier.weight(1f),
        )
        Text(formatValue?.invoke(latest) ?: if (percent) "$latest%" else latest.toString(), modifier = Modifier.width(42.dp), fontSize = 12.sp)
    }
}
