package com.muyao.wanzaihyperos.ui.design.ai

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.data.UiPrefs
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.InteractiveHighlight
import io.github.neoruaa.glasmio.glass.LiquidMenuMorphMotion
import io.github.neoruaa.glasmio.glass.LiquidMenuMorphSurface
import io.github.neoruaa.glasmio.glass.LiquidMenuShaderPrograms
import io.github.neoruaa.glasmio.glass.render.backdrops.LayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCombinedBackdrop
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

private data class BallLiquidPanelPlacement(
    val rect: Rect,
    val opensAbove: Boolean,
)

/**
 * Shared liquid-glass long-press status overlay for any [AiBall] bound to [host].
 * Uses the exact same [LiquidMenuMorphSurface] shader refraction pipeline as Home's ball.
 */
@Composable
fun AiBallLiquidStatusOverlay(
    host: AiBallStatusTipHost,
    backdrop: LayerBackdrop,
    shaderPrograms: State<LiquidMenuShaderPrograms?>,
    morphAnimating: MutableState<Boolean>,
    modifier: Modifier = Modifier,
) {
    val text = host.description
    val programs = shaderPrograms.value
    val density = LocalDensity.current
    val motion = remember { LiquidMenuMorphMotion() }
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(animationScope = scope) }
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
            BallLiquidPanelPlacement(Rect(left, top, left + width, top + height), opensAbove)
        }
    }

    LaunchedEffect(host.isHeld) {
        if (!host.isHeld) return@LaunchedEffect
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
            coroutineScope {
                launch { panelAlpha.animateTo(0f, tween(280)) }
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
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = panelAlpha.value }
            .onGloballyPositioned { root = it },
    ) {
        val current = placement
        val origin = rootOrigin
        if (!motion.initialized || current == null || origin == null || !(panelAlive || host.isHeld)) {
            return@Box
        }
        val appearance = LocalGlassAppearance.current
        val glassColors = LocalGlassColors.current
        val pageBg = MiuixTheme.colorScheme.background
        val isDarkSurface = pageBg.luminance() < 0.5f
        val baseBackdrop = rememberCanvasBackdrop { drawRect(pageBg) }
        val combinedBackdrop = rememberCombinedBackdrop(baseBackdrop, backdrop)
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
            CompositionLocalProvider(
                LocalGlassAppearance provides appearance.copy(
                    adaptiveColorScheme = false,
                    materialAlphaMultiplier = (appearance.materialAlphaMultiplier * 0.55f).coerceAtMost(0.58f),
                ),
                LocalGlassColors provides panelColors,
            ) {
                LiquidMenuMorphSurface(
                    motion = motion,
                    screenOrigin = current.rect.topLeft,
                    backdrop = combinedBackdrop,
                    exportChildBackdrop = false,
                    sourcePortal = null,
                    shaderPrograms = programs,
                    menuScale = { 1f },
                    transformOrigin = TransformOrigin(0.5f, if (current.opensAbove) 1f else 0f),
                    highlight = highlight,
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
