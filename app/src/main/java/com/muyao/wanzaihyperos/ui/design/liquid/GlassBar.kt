package com.muyao.wanzaihyperos.ui.design.liquid

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlassSurfaceStyle
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBar
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import io.github.neoruaa.glasmio.ui.NavigationBarSurfaceHeight

data class GlassNavItem(
    val label: String,
    @DrawableRes val iconRes: Int,
    val badge: Int = 0,
)

@Composable
fun GlassNavBar(
    items: List<GlassNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    systemInset: androidx.compose.ui.unit.Dp? = null,
    pagerBridgeProgress: () -> Float = { 0f },
) {
    val custom = com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization.current
    val motion = com.muyao.wanzaihyperos.ui.design.rememberMotion()
    val haptics = com.muyao.wanzaihyperos.ui.design.rememberHaptics()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val inset = systemInset ?: WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val tabs = items.mapIndexed { index, item ->
        GlasmioTabItem(
            key = index,
            label = item.label,
            symbol = SfSymbol.House,
            icon = ImageVector.vectorResource(item.iconRes),
            badge = item.badge.coerceAtLeast(0),
        )
    }
    val appearance = LocalGlassAppearance.current
    val effectiveReduceTransparency = appearance.reduceTransparency || !custom.bottomBarGlass
    val clampedSelected = if (items.isEmpty()) -1 else selected.coerceIn(items.indices)
    val navModifier = Modifier
        .padding(start = if (custom.floatingNavigation) 18.dp else 0.dp,
            end = if (custom.floatingNavigation) 18.dp else 0.dp,
            bottom = if (custom.floatingNavigation) { if (inset > 0.dp) inset + 6.dp else 16.dp } else inset)
        .fillMaxWidth()

    var barPullBridge by remember { mutableFloatStateOf(0f) }
    var orbPullBridge by remember { mutableFloatStateOf(0f) }
    var crossedSnapThreshold by remember { mutableStateOf(false) }

    val pagerBridge by remember(pagerBridgeProgress) {
        derivedStateOf { pagerBridgeProgress().coerceIn(0f, 1f) }
    }
    // Only engage magnetic liquid contact during actual drag/swipe approach across the split gap
    // (never on simple tap press, which previously caused a double bounce on tap).
    val rawProximity = if (motion.canMove) {
        maxOf(barPullBridge, orbPullBridge, pagerBridge).coerceIn(0f, 1f)
    } else 0f
    val smoothProximityState = animateFloatAsState(
        targetValue = rawProximity,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 420f,
        ),
        label = "bottomBarMagneticSnap",
    )
    LaunchedEffect(rawProximity >= 0.58f) {
        val engaged = rawProximity >= 0.58f
        if (engaged && !crossedSnapThreshold) {
            haptics.tick()
        }
        crossedSnapThreshold = engaged
    }

    val onSelectLatest by rememberUpdatedState(onSelect)
    val split = items.size >= 5
    val glassColors = LocalGlassColors.current
    val isDarkBar = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.background.luminance() < 0.5f

    CompositionLocalProvider(LocalGlassAppearance provides appearance.copy(
        materialAlphaMultiplier = appearance.materialAlphaMultiplier * 0.45f,
        reduceTransparency = effectiveReduceTransparency,
    )) {
        Box(
            modifier = navModifier.then(modifier),
            contentAlignment = Alignment.Center,
        ) {
            // Concave liquid-glass meniscus neck drawn strictly in the gap ONLY while approaching/dragging
            // (zero pixels drawn at rest so both capsules remain 100% razor-sharp & cleanly separated).
            if (split && motion.canMove) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(NavigationBarSurfaceHeight),
                ) {
                    val p = smoothProximityState.value
                    if (p <= 0.08f) return@Canvas
                    val bridgeAlpha = ((p - 0.08f) / 0.45f).coerceIn(0f, 1f)
                    val orbDiameterPx = NavigationBarSurfaceHeight.toPx()
                    val gapPx = 10.dp.toPx()
                    val leftEndX = size.width - orbDiameterPx - gapPx + 4.dp.toPx() * p
                    val rightStartX = size.width - orbDiameterPx - 7.dp.toPx() * p
                    val midX = (leftEndX + rightStartX) * 0.5f
                    val halfSpan = ((rightStartX - leftEndX) * 0.5f + 16.dp.toPx()).coerceAtLeast(10.dp.toPx())
                    val x0 = (midX - halfSpan).coerceAtLeast(0f)
                    val x1 = (midX + halfSpan).coerceAtMost(size.width)
                    val centerY = size.height * 0.5f
                    val edgeHalfH = size.height * 0.44f
                    val waistHalfH = size.height * (0.14f + 0.24f * bridgeAlpha)
                    val path = Path().apply {
                        moveTo(x0, centerY - edgeHalfH)
                        quadraticTo(midX, centerY - waistHalfH, x1, centerY - edgeHalfH)
                        lineTo(x1, centerY + edgeHalfH)
                        quadraticTo(midX, centerY + waistHalfH, x0, centerY + edgeHalfH)
                        close()
                    }
                    val fillColor = if (isDarkBar) {
                        Color(0xFF262A34).copy(alpha = 0.58f * bridgeAlpha)
                    } else {
                        Color.White.copy(alpha = 0.72f * bridgeAlpha)
                    }
                    drawPath(path = path, color = fillColor)
                    val rimBrush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            (if (isDarkBar) Color.White else glassColors.content).copy(alpha = (if (isDarkBar) 0.26f else 0.16f) * bridgeAlpha),
                            Color.Transparent,
                        ),
                        startX = x0,
                        endX = x1,
                    )
                    val topRim = Path().apply {
                        moveTo(x0, centerY - edgeHalfH)
                        quadraticTo(midX, centerY - waistHalfH, x1, centerY - edgeHalfH)
                    }
                    val botRim = Path().apply {
                        moveTo(x0, centerY + edgeHalfH)
                        quadraticTo(midX, centerY + waistHalfH, x1, centerY + edgeHalfH)
                    }
                    val stroke = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
                    drawPath(topRim, brush = rimBrush, style = stroke)
                    drawPath(botRim, brush = rimBrush, style = stroke)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlasmioNavigationBar(
                    items = if (split) tabs.dropLast(1) else tabs,
                    selectedKey = if (split && clampedSelected >= items.lastIndex) -1 else clampedSelected,
                    onSelected = onSelect,
                    onExpand = {},
                    compactProgress = rememberUpdatedState(0f),
                    compactSize = 48.dp,
                    elasticityEnabled = custom.bottomBarElasticity,
                    backdrop = backdrop ?: LocalGlassBackdrop.current,
                    blurRadius = if (custom.navigationBlur) androidx.compose.ui.unit.Dp.Unspecified else 0.dp,
                    onTrailingEdgePull = if (split && motion.canMove) { p -> barPullBridge = p } else null,
                    onTrailingEdgeCommit = if (split && motion.canMove) {
                        {
                            haptics.tick()
                            onSelectLatest(items.lastIndex)
                        }
                    } else null,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            val p = smoothProximityState.value
                            if (split && p > 0.005f) {
                                translationX = 4.dp.toPx() * p
                                scaleX = 1f + 0.015f * p
                            }
                        },
                )
                if (split) {
                    Spacer(Modifier.width(10.dp))
                    val detachedItem = items.last()
                    val orbDragModifier = if (motion.canMove) {
                        Modifier.pointerInput(items.lastIndex, touchSlop) {
                            val pullThresholdPx = with(density) { 44.dp.toPx() }.coerceAtLeast(1f)
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                var totalDx = 0f
                                var dragged = false
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        val dx = change.position.x - change.previousPosition.x
                                        totalDx += dx
                                        if (kotlin.math.abs(totalDx) > touchSlop) {
                                            dragged = true
                                        }
                                        if (dragged) {
                                            orbPullBridge = ((-totalDx) / pullThresholdPx).coerceIn(0f, 1f)
                                        }
                                    }
                                    if (dragged && orbPullBridge >= 0.58f && items.size >= 2) {
                                        haptics.tick()
                                        onSelectLatest(items.lastIndex - 1)
                                    }
                                } finally {
                                    orbPullBridge = 0f
                                }
                            }
                        }
                    } else Modifier
                    Box(
                        modifier = Modifier
                            .size(NavigationBarSurfaceHeight)
                            .graphicsLayer {
                                val p = smoothProximityState.value
                                if (p > 0.005f) {
                                    translationX = -7.dp.toPx() * p
                                    scaleX = 1f + 0.06f * p
                                    scaleY = 1f + 0.04f * p
                                }
                            }
                            .then(orbDragModifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlasmioIconButton(
                            onClick = { onSelect(items.lastIndex) },
                            size = NavigationBarSurfaceHeight,
                            style = GlassSurfaceStyle.Navigation,
                            nativeNavigationFlex = true,
                            backdrop = backdrop ?: LocalGlassBackdrop.current,
                            sampleBackdrop = !effectiveReduceTransparency && custom.navigationBlur,
                            modifier = Modifier.semantics {
                                role = Role.Tab
                                this.selected = clampedSelected == items.lastIndex
                                contentDescription = detachedItem.label
                            },
                        ) {
                            androidx.compose.foundation.Image(
                                imageVector = ImageVector.vectorResource(detachedItem.iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                                    if (clampedSelected == items.lastIndex) LocalGlassColors.current.accent
                                    else LocalGlassColors.current.content,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
