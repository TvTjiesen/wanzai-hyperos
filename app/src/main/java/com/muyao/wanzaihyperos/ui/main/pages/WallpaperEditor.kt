package com.muyao.wanzaihyperos.ui.main.pages

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muyao.wanzaihyperos.ui.design.Type
import io.github.neoruaa.glasmio.core.GlasmioMotion
import com.muyao.wanzaihyperos.data.AppearanceSettings
import com.muyao.wanzaihyperos.ui.components.WanzaiButton
import com.muyao.wanzaihyperos.ui.AppThemeMode
import com.muyao.wanzaihyperos.ui.WanzaiTheme
import com.muyao.wanzaihyperos.ui.design.BackgroundPreset
import com.muyao.wanzaihyperos.ui.design.liquid.LocalPageActive
import com.muyao.wanzaihyperos.ui.home.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

@Composable
internal fun ThemeOverviewPreview(
    appearance: AppearanceSettings,
    wallpaper: LoadedWallpaper? = null,
) {
    val snapshot = HomePreviewSnapshotStore.bitmap.value
    val snapshotKey = HomePreviewSnapshotStore.key.value
    val dark = when (appearance.theme) {
        "Dark" -> true
        "Light" -> false
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    val background = BackgroundPreset.of(appearance.background)
    val accent = runCatching {
        if (appearance.customization.accentHex.matches(Regex("#[0-9a-fA-F]{6}"))) {
            Color(android.graphics.Color.parseColor(appearance.customization.accentHex))
        } else com.muyao.wanzaihyperos.ui.themeAccentPresets.firstOrNull { it.id == appearance.customization.accent }
            ?.let { Color(if (dark) it.darkHex else it.lightHex) } ?: Color(0xFF3B82F6)
    }.getOrDefault(Color(0xFF3B82F6))
    val paper = background.paper(dark)
    val compact = appearance.density == "compact"
    val material = when (appearance.glass) {
        "liquid" -> AppI18n.s(R.string.i18n_main_0454)
        "frost" -> AppI18n.s(R.string.i18n_main_0455)
        else -> AppI18n.s(R.string.i18n_data_0053)
    }
    Box(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(paper)
            .clearAndSetSemantics {
                contentDescription = AppI18n.f(
                    R.string.i18n_main_0456,
                    if (dark) AppI18n.s(R.string.i18n_data_0050) else AppI18n.s(R.string.i18n_data_0049),
                    material,
                    if (compact) AppI18n.s(R.string.i18n_data_0056) else AppI18n.s(R.string.i18n_data_0057),
                )
            },
    ) {
        if (snapshot != null) {
            val captured = snapshotKey?.appearance
            val wallpaperRevisionChanged = snapshotKey != null && snapshotKey.wallpaperRevision != com.muyao.wanzaihyperos.data.UiPrefs.wallpaperRev
            val wallpaperChanged = wallpaperRevisionChanged || (captured != null && (
                captured.container != appearance.container ||
                    captured.sky != appearance.sky ||
                    captured.background != appearance.background ||
                    captured.panX != appearance.panX ||
                    captured.panY != appearance.panY ||
                    captured.zoom != appearance.zoom ||
                    captured.dim != appearance.dim ||
                    captured.soft != appearance.soft ||
                    captured.customization.wallpaperBlur != appearance.customization.wallpaperBlur ||
                    captured.customization.wallpaperLightness != appearance.customization.wallpaperLightness ||
                    captured.customization.wallpaperRotation != appearance.customization.wallpaperRotation ||
                    captured.customization.cardImage != appearance.customization.cardImage
                ))
            val themeChanged = captured != null && captured.theme != appearance.theme
            val accentChanged = captured != null && (
                captured.customization.accent != appearance.customization.accent ||
                    captured.customization.accentHex != appearance.customization.accentHex ||
                    captured.customization.dynamicColor != appearance.customization.dynamicColor ||
                    captured.customization.colorStyle != appearance.customization.colorStyle
                )
            val materialChanged = captured != null && (
                captured.glass != appearance.glass ||
                    captured.opacity != appearance.opacity ||
                    captured.reduceTransparency != appearance.reduceTransparency ||
                    captured.customization.glassQuality != appearance.customization.glassQuality
                )
            if (wallpaperChanged) {
                ThemePreviewBackdrop(appearance, wallpaper, dark, background)
            }
            Image(
                bitmap = snapshot,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (wallpaperChanged) .84f else 1f,
                modifier = Modifier.fillMaxSize(),
            )
            if (themeChanged) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(if (dark) Color.Black.copy(alpha = .26f) else Color.White.copy(alpha = .20f)),
                )
            }
            if (accentChanged || materialChanged) {
                val veilAlpha = when {
                    appearance.reduceTransparency || appearance.glass == "off" -> .10f
                    appearance.glass == "frost" -> .14f
                    else -> .18f
                }
                Canvas(Modifier.fillMaxSize()) {
                    if (accentChanged) {
                        val bandHeight = size.height * .24f
                        drawRect(
                            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(accent.copy(alpha = veilAlpha), Color.Transparent),
                                endY = bandHeight,
                            ),
                            size = Size(size.width, bandHeight),
                        )
                        val footHeight = size.height * .18f
                        drawRect(
                            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(Color.Transparent, accent.copy(alpha = veilAlpha * .9f)),
                                startY = size.height - footHeight,
                                endY = size.height,
                            ),
                            topLeft = Offset(0f, size.height - footHeight),
                            size = Size(size.width, footHeight),
                        )
                    } else if (materialChanged) {
                        val sheen = (if (dark) Color.White else Color.Black).copy(
                            alpha = if (appearance.glass == "off" || appearance.reduceTransparency) .06f else .04f,
                        )
                        drawRect(sheen)
                    }
                }
            }
        } else {
            ThemePreviewBackdrop(appearance, wallpaper, dark, background)
            ThemePreviewMinimalOverlay(appearance, dark, background, accent, compact)
        }
    }
}

@Composable
private fun ThemePreviewBackdrop(
    appearance: AppearanceSettings,
    wallpaper: LoadedWallpaper?,
    dark: Boolean,
    background: BackgroundPreset,
) {
    if (appearance.container == "bare") {
        ThemePageBackground(Modifier.fillMaxSize(), dark = dark, preset = background)
    } else {
        WallpaperCanvas(appearance, wallpaper, Modifier.fillMaxSize())
    }
}

@Composable
private fun ThemePreviewMinimalOverlay(
    appearance: AppearanceSettings,
    dark: Boolean,
    background: BackgroundPreset,
    accent: Color,
    compact: Boolean,
) {
    val translucent = appearance.glass != "off" && !appearance.reduceTransparency
    val cardFill = when {
        appearance.glass == "liquid" && translucent ->
            (if (dark) Color(0xFF1E262E) else Color.White).copy(alpha = (appearance.opacity / 100f).coerceIn(.24f, .78f))
        appearance.glass == "frost" && translucent ->
            (if (dark) Color(0xFF2B3238) else Color(0xFFF7FAFC)).copy(alpha = .82f)
        else -> if (dark) Color(0xFF24282A) else background.cardLight
    }
    val rimColor = if (appearance.glass == "liquid" && translucent) {
        Color.White.copy(alpha = if (dark) .26f else .58f)
    } else {
        (if (dark) Color.White else Color.Black).copy(alpha = .08f)
    }
    val lineTint = (if (dark) Color(0xFFF1F3F4) else Color(0xFF263238)).copy(alpha = .18f)
    val gap = if (compact) 8.dp else 11.dp
    Column(
        Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(Modifier.size(if (compact) 10.dp else 12.dp).clip(CircleShape).background(accent))
            Box(Modifier.width(42.dp).height(6.dp).clip(CircleShape).background(lineTint))
        }
        val showPrimary = "courses" in appearance.modules || appearance.modules.isEmpty()
        if (showPrimary) {
            ThemePreviewGlassCard(cardFill, rimColor, compact) {
                Box(Modifier.fillMaxWidth(.48f).height(7.dp).clip(CircleShape).background(accent.copy(alpha = .75f)))
                Box(Modifier.fillMaxWidth(.82f).height(5.dp).clip(CircleShape).background(lineTint))
                Box(Modifier.fillMaxWidth(.64f).height(5.dp).clip(CircleShape).background(lineTint.copy(alpha = .12f)))
            }
        }
        if ("todos" in appearance.modules || !showPrimary) {
            ThemePreviewGlassCard(cardFill, rimColor, compact) {
                Box(Modifier.fillMaxWidth(.56f).height(6.dp).clip(CircleShape).background(lineTint))
                Box(Modifier.fillMaxWidth(.74f).height(5.dp).clip(CircleShape).background(lineTint.copy(alpha = .12f)))
            }
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier
                .align(Alignment.CenterHorizontally)
                .clip(CircleShape)
                .background(cardFill)
                .border(1.dp, rimColor, CircleShape)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(18.dp).height(6.dp).clip(CircleShape).background(accent.copy(alpha = .85f)))
            repeat(3) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(lineTint))
            }
        }
    }
}

@Composable
private fun ThemePreviewGlassCard(
    fill: Color,
    rim: Color,
    compact: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(fill)
            .border(1.dp, rim, RoundedCornerShape(14.dp))
            .padding(if (compact) 10.dp else 13.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
        content = content,
    )
}

/** 与 `HomeLayoutPage` 的模块名保持一致；未知 id 直接回显，避免静默丢信息。 */
private fun moduleLabel(id: String): String = when (id) {
    "courses" -> AppI18n.s(R.string.i18n_data_0058)
    "todos" -> AppI18n.s(R.string.i18n_data_0060)
    "rollcall" -> AppI18n.s(R.string.i18n_data_0059)
    "szty" -> AppI18n.s(R.string.i18n_data_0061)
    else -> id
}

internal fun wallpaperEntryAppearance(current: AppearanceSettings, entry: WallpaperEntry): AppearanceSettings =
    current.copy(sky = "album", container = "designed", panX = entry.panX, panY = entry.panY, zoom = entry.zoom,
        customization = current.customization.copy(cardImage = null, wallpaperRotation = 0))

internal fun wallpaperReturnAppearance(initial: AppearanceSettings, draft: AppearanceSettings, progress: Float): AppearanceSettings {
    val p = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    if (p == 0f) return initial
    if (p == 1f) return draft
    fun value(a: Float, b: Float) = a + (b - a) * p
    fun number(a: Int, b: Int) = value(a.toFloat(), b.toFloat()).roundToInt()
    val from = initial.customization
    val to = draft.customization
    return initial.copy(panX = value(initial.panX, draft.panX), panY = value(initial.panY, draft.panY),
        zoom = value(initial.zoom, draft.zoom), dim = number(initial.dim, draft.dim), soft = number(initial.soft, draft.soft),
        customization = from.copy(wallpaperRotation = number(from.wallpaperRotation, to.wallpaperRotation),
            wallpaperBlur = number(from.wallpaperBlur, to.wallpaperBlur),
            wallpaperLightness = number(from.wallpaperLightness, to.wallpaperLightness)))
}

// The chrome gap requires a running shared image; an interrupted, unmatched entrance keeps its source.
internal fun wallpaperSettingsChromeAlpha(progress: Float, sharedTransitionActive: Boolean = true): Float =
    if (!sharedTransitionActive || !progress.isFinite()) 1f
    else ((.4f - progress) / .4f).coerceIn(0f, 1f)

internal fun wallpaperEditorChromeAlpha(progress: Float, closingFrom: Float? = null): Float {
    if (!progress.isFinite()) return 0f
    fun entranceAlpha(value: Float) = ((value - .6f) / .4f).coerceIn(0f, 1f)
    if (closingFrom == null) return entranceAlpha(progress)
    if (!closingFrom.isFinite() || closingFrom <= 0f) return 0f
    // Clear controls before the returning image crosses them; preserve the interrupted opacity.
    val returnAlpha = ((progress / closingFrom - .9f) / .1f).coerceIn(0f, 1f)
    return entranceAlpha(closingFrom) * returnAlpha
}

@Composable
internal fun WallpaperSourceCanvas(
    appearance: AppearanceSettings,
    image: LoadedWallpaper?,
    returnAppearance: State<AppearanceSettings?>?,
    modifier: Modifier,
) {
    // Only this small rendering scope subscribes to cancelled edits on each animation frame.
    val shown = returnAppearance?.value?.copy(container = "designed") ?: appearance
    WallpaperCanvas(shown, image, modifier)
}

internal data class WallpaperEditorExit(val appearance: AppearanceSettings, val save: Boolean)

internal data class WallpaperEditorState(
    val draft: AppearanceSettings,
    val exit: WallpaperEditorExit? = null,
    val visible: Boolean = false,
) {
    val appearance: AppearanceSettings get() = exit?.appearance ?: draft

    fun update(change: (AppearanceSettings) -> AppearanceSettings): WallpaperEditorState =
        if (exit == null) copy(draft = change(draft)) else this

    fun reveal(): WallpaperEditorState = if (exit == null) copy(visible = true) else this

    fun finish(save: Boolean): WallpaperEditorState =
        if (exit == null) copy(exit = WallpaperEditorExit(draft, save), visible = false) else this
}

private val wallpaperEditorJson = Json { ignoreUnknownKeys = true }

@Composable
internal fun WallpaperCanvas(appearance: AppearanceSettings, image: LoadedWallpaper?, modifier: Modifier) {
    if (appearance.container == "bare") {
        ThemePageBackground(modifier, dark = false, preset = BackgroundPreset.of(appearance.background))
        return
    }
    val selected = SkyPreset.of(appearance.sky)
    val preset = if (selected == SkyPreset.ALBUM && image == null) SkyPreset.AUTO else selected
    CompositionLocalProvider(LocalPageActive provides false,
        com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization provides appearance.customization) {
        HomeSky(preset, image?.bitmap, appearance.dim, appearance.soft, modifier,
            panX = appearance.panX, panY = appearance.panY, zoom = appearance.zoom,
            hourOverride = 12, backgroundPreset = BackgroundPreset.of(appearance.background))
    }
}

@Composable
internal fun WallpaperEditor(
    initial: AppearanceSettings,
    image: LoadedWallpaper?,
    transition: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    onCancel: () -> Unit,
    onDone: (AppearanceSettings) -> Unit,
    onVisibilityChange: (Boolean) -> Unit,
    onReturnAppearance: (AppearanceSettings) -> Unit,
    sharedTransitionActive: () -> Boolean = { false },
    previewModifier: Modifier = Modifier,
) {
    val saver = remember { Saver<WallpaperEditorState, String>(save = { wallpaperEditorJson.encodeToString(it.draft) },
        restore = { runCatching { WallpaperEditorState(wallpaperEditorJson.decodeFromString<AppearanceSettings>(it).validated()) }.getOrNull() }) }
    var editor by rememberSaveable(stateSaver = saver) { mutableStateOf(WallpaperEditorState(initial)) }
    val draft = editor.appearance
    val finishing = editor.exit != null
    val closing = finishing
    fun updateDraft(change: (AppearanceSettings) -> AppearanceSettings) { editor = editor.update(change) }
    var grid by rememberSaveable { mutableStateOf(false) }
    var gestureRotation by rememberSaveable { mutableFloatStateOf(initial.customization.wallpaperRotation.toFloat()) }
    val finish by rememberUpdatedState(onDone)
    val cancel by rememberUpdatedState(onCancel)
    val motion = com.muyao.wanzaihyperos.ui.design.rememberMotion()
    val move = motion.canMove && !initial.reduceMotion
    var closingProgress by remember { mutableFloatStateOf(1f) }
    val returnAppearance by rememberUpdatedState(onReturnAppearance)
    LaunchedEffect(editor) {
        val exit = editor.exit
        if (exit != null && !exit.save) {
            snapshotFlow { transition.value }.collect { progress ->
                returnAppearance(wallpaperReturnAppearance(initial, exit.appearance, progress / closingProgress))
            }
        } else returnAppearance(editor.appearance)
    }
    fun end(save: Boolean) {
        if (editor.exit == null) {
            closingProgress = transition.value.coerceAtLeast(.0001f)
            editor = editor.finish(save)
            onVisibilityChange(editor.visible)
        }
    }
    fun dismiss() = end(save = false)
    LaunchedEffect(closing, move) {
        // Back can arrive while this frame is pending, before recomposition cancels this effect.
        if (!closing) {
            withFrameNanos { }
            editor = editor.reveal()
            if (editor.exit != null) return@LaunchedEffect
        }
        onVisibilityChange(editor.visible)
        val target = if (closing) 0f else 1f
        if (move) transition.animateTo(target, GlasmioMotion.spring())
        else transition.snapTo(target)
        if (closing) {
            withFrameNanos { }
            snapshotFlow { sharedTransitionActive() }.first { !it }
            val exit = editor.exit
            if (exit?.save == true) finish(exit.appearance) else cancel()
        }
    }
    val bitmap = image?.bitmap
    val photo = draft.sky == "album" && bitmap != null
    fun save() = end(save = true)
    val predictiveBackEnabled = move && !finishing && com.muyao.wanzaihyperos.data.UiPrefs.themeCustomization.predictiveBack
    if (!predictiveBackEnabled) {
        BackHandler { dismiss() }
    } else {
        androidx.activity.compose.PredictiveBackHandler(enabled = true) { events ->
            val start = transition.value.coerceIn(0f, 1f)
            try {
                events.collect { event ->
                    transition.snapTo((start * (1f - event.progress * 0.65f)).coerceIn(0.25f, 1f))
                }
                dismiss()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                transition.animateTo(1f, GlasmioMotion.spring())
                throw cancelled
            }
        }
    }
        // Fade the theme host too: its opaque backdrop otherwise hides the returning page.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = transition.value.coerceIn(0f, 1f) }) {
        WanzaiTheme(AppThemeMode.Light, appearance = draft.copy(theme = "Light")) {
            val colors = MiuixTheme.colorScheme
            Column(Modifier.fillMaxSize()
                .drawBehind { drawRect(colors.background.copy(alpha = transition.value.coerceIn(0f, 1f))) }
                .systemBarsPadding().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth().graphicsLayer { alpha = wallpaperEditorChromeAlpha(transition.value, closingFrom = if (closing) closingProgress else null) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WanzaiButton(onClick = ::dismiss, enabled = !finishing) { Text(AppI18n.s(R.string.action_cancel), color = colors.onSurface) }
                    Text(AppI18n.s(R.string.i18n_main_0462), Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    WanzaiButton(onClick = ::save, enabled = !finishing, prominent = true) { Text(AppI18n.s(R.string.i18n_main_0034)) }
                }
                Box(Modifier.fillMaxWidth().weight(1f)) {
                  Box(Modifier.fillMaxSize().then(previewModifier).clip(RoundedCornerShape(24.dp))) {
                    WallpaperCanvas(draft.copy(container = "designed"), image, Modifier.fillMaxSize())
                    if (bitmap != null && photo) Box(Modifier.fillMaxSize().pointerInput(bitmap, finishing) {
                        detectTransformGestures { _, pan, scale, rotation ->
                            if (editor.exit != null) return@detectTransformGestures
                            val current = editor.draft
                            gestureRotation = (gestureRotation + rotation) % 360f
                            val degrees = normalizeWallpaperRotation(gestureRotation)
                            val nextZoom = (current.zoom * scale).coerceIn(1f, 4f)
                            val geometry = wallpaperGeometry(bitmap.width, bitmap.height,
                                size.width.toFloat(), size.height.toFloat(), nextZoom, degrees.toFloat())
                            val radians = Math.toRadians(degrees.toDouble())
                            val localX = pan.x * kotlin.math.cos(radians).toFloat() + pan.y * kotlin.math.sin(radians).toFloat()
                            val localY = -pan.x * kotlin.math.sin(radians).toFloat() + pan.y * kotlin.math.cos(radians).toFloat()
                            updateDraft { current.copy(zoom = nextZoom,
                                panX = (current.panX + if (geometry.slackX > 1f) localX / geometry.slackX else 0f).coerceIn(-1f, 1f),
                                panY = (current.panY + if (geometry.slackY > 1f) localY / geometry.slackY else 0f).coerceIn(-1f, 1f),
                                customization = current.customization.copy(wallpaperRotation = degrees)) }
                        }
                    })
                    if (grid) Canvas(Modifier.fillMaxSize()) {
                        for (i in 1..2) {
                            drawLine(Color.White.copy(alpha = .7f), Offset(size.width * i / 3f, 0f), Offset(size.width * i / 3f, size.height), 1.dp.toPx())
                            drawLine(Color.White.copy(alpha = .7f), Offset(0f, size.height * i / 3f), Offset(size.width, size.height * i / 3f), 1.dp.toPx())
                        }
                    }
                  }
                }
                Text(if (photo) AppI18n.s(R.string.i18n_main_0463) else AppI18n.s(R.string.i18n_main_0464), fontSize = 12.sp, color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.graphicsLayer { alpha = wallpaperEditorChromeAlpha(transition.value, closingFrom = if (closing) closingProgress else null) })
                LazyColumn(Modifier.weight(1f).graphicsLayer { alpha = wallpaperEditorChromeAlpha(transition.value, closingFrom = if (closing) closingProgress else null) }, verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppearanceChoice(AppI18n.s(R.string.i18n_main_0465), false, photo && !finishing, Modifier.weight(1f)) { updateDraft { it.copy(panX = 0f, panY = 0f, zoom = 1f) } }
                            AppearanceChoice(AppI18n.f(R.string.i18n_main_0466, draft.customization.wallpaperRotation), false, photo && !finishing, Modifier.weight(1f)) {
                                updateDraft {
                                    gestureRotation = (it.customization.wallpaperRotation + 90f) % 360f
                                    it.copy(customization = it.customization.copy(wallpaperRotation = normalizeWallpaperRotation(gestureRotation)))
                                }
                            }
                        }
                    }
                    if (photo) {
                        item { EditorSlider(AppI18n.f(R.string.i18n_main_0467, draft.customization.wallpaperRotation), draft.customization.wallpaperRotation, 359, !finishing) { value -> updateDraft { gestureRotation = value.toFloat(); it.copy(customization = it.customization.copy(wallpaperRotation = value)) } } }
                        item { EditorSlider(AppI18n.f(R.string.i18n_main_0468, "%.2f".format(draft.zoom)), ((draft.zoom - 1f) * 100).roundToInt(), 300, !finishing) { value -> updateDraft { it.copy(zoom = 1f + value / 100f) } } }
                        item { EditorSlider(AppI18n.s(R.string.i18n_main_0469), ((draft.panX + 1f) * 100).roundToInt(), 200, !finishing) { value -> updateDraft { it.copy(panX = value / 100f - 1f) } } }
                        item { EditorSlider(AppI18n.s(R.string.i18n_main_0470), ((draft.panY + 1f) * 100).roundToInt(), 200, !finishing) { value -> updateDraft { it.copy(panY = value / 100f - 1f) } } }
                    }
                    item { EditorSlider(AppI18n.f(R.string.i18n_main_0471, draft.customization.wallpaperBlur), draft.customization.wallpaperBlur, 32, !finishing) { value -> updateDraft { it.copy(customization = it.customization.copy(wallpaperBlur = value)) } } }
                    item { EditorSlider(AppI18n.f(R.string.i18n_main_0472, draft.customization.wallpaperLightness), draft.customization.wallpaperLightness + 80, 160, !finishing, formatValue = { (it - 80).toString() }) { value -> updateDraft { it.copy(customization = it.customization.copy(wallpaperLightness = value - 80)) } } }
                    item { EditorSlider(AppI18n.f(R.string.i18n_main_0473, draft.soft), draft.soft, 100, !finishing) { value -> updateDraft { it.copy(soft = value) } } }
                    item { EditorSlider(AppI18n.f(R.string.i18n_main_0474, draft.dim), draft.dim, 80, !finishing) { value -> updateDraft { it.copy(dim = value) } } }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppearanceChoice(AppI18n.s(R.string.i18n_main_0475), grid, enabled = !finishing, modifier = Modifier.weight(1f)) { if (editor.exit == null) grid = !grid }
                            AppearanceChoice(AppI18n.s(R.string.i18n_main_0476), false, enabled = !finishing, modifier = Modifier.weight(1f)) {
                                updateDraft {
                                    gestureRotation = 0f
                                    it.copy(dim = 0, soft = 0, panX = 0f, panY = 0f, zoom = 1f,
                                        customization = it.customization.copy(wallpaperBlur = 0, wallpaperLightness = 0, wallpaperRotation = 0))
                                }
                            }
                        }
                    }
                }
            }
        }
        }
}

@Composable
private fun EditorSlider(label: String, value: Int, maximum: Int, enabled: Boolean, formatValue: ((Int) -> String)? = null, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 13.sp)
        ValueSlider(value, maximum, onChange = onChange, onPreview = onChange, enabled = enabled, formatValue = formatValue)
    }
}
