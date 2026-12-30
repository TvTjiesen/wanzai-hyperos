// SPDX-License-Identifier: Apache-2.0 | Original work by TvTjiesen (https://github.com/TvTjiesen/wanzai-hyperos) — retain attribution on reuse.
package com.muyao.wanzaihyperos.ui.design.liquid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.shapes.Capsule
import com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.rememberHaptics
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.glass.DampedDragAnimation
import io.github.neoruaa.glasmio.glass.InteractiveHighlight
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.NativeControlLensStyle
import io.github.neoruaa.glasmio.glass.nativeControlLens
import io.github.neoruaa.glasmio.glass.navigationGlassBackground
import io.github.neoruaa.glasmio.glass.rememberNavigationInnerShadows
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.glass.render.ProvideGlassMaterialContext
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCombinedBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.render.drawPlainBackdrop
import io.github.neoruaa.glasmio.glass.render.rememberGlassMaterialContext
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sign

/**
 * Right-anchored vertical navigation rail running the FULL native Glasmio
 * `GlasmioNavigationBar` liquid-glass pipeline:
 * 1. `navigationGlassBackground` + `rememberNavigationInnerShadows` + `platterPuff` spring
 * 2. `InteractiveHighlight` touch-following specular glow
 * 3. `DampedDragAnimation(NativeControlLensStyle.TabBarIndicator)` with velocity stretch
 * 4. Hidden `tabsBackdrop` (`liftedContent`) sampled by `nativeControlLens` for real 1.16x
 *    magnifying water-drop refraction on press & drag.
 */
@Composable
fun GlassNavRail(
    items: List<GlassNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    sampleReady: Boolean = true,
) {
    if (items.isEmpty()) return
    val custom = LocalThemeCustomization.current
    val baseAppearance = LocalGlassAppearance.current
    val haptics = rememberHaptics()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val effectiveBackdrop = backdrop ?: LocalGlassBackdrop.current
    val effectiveReduceTransparency = baseAppearance.reduceTransparency || !custom.bottomBarGlass
    val sample = sampleReady && !effectiveReduceTransparency && backdropIsLive(effectiveBackdrop)
    val railAppearance = baseAppearance.copy(
        materialAlphaMultiplier = (baseAppearance.materialAlphaMultiplier * 0.78f).coerceAtMost(1f),
        reduceTransparency = effectiveReduceTransparency || !sample,
    )

    val railWidth = if (compact) 58.dp else 64.dp
    val itemHeight = railWidth - 8.dp
    val itemGap = 4.dp
    val padV = 4.dp
    val padH = 4.dp
    val itemStep = itemHeight + itemGap
    val totalHeight = padV * 2 + itemHeight * items.size + itemGap * (items.size - 1).coerceAtLeast(0)
    val clampedSelected = selected.coerceIn(items.indices)
    val selectedIndexState = rememberUpdatedState(clampedSelected)
    val onSelectLatest by rememberUpdatedState(onSelect)
    val itemsLatest by rememberUpdatedState(items)

    val padVPx = with(density) { padV.toPx() }
    val itemHPx = with(density) { itemHeight.toPx() }
    val stepPx = with(density) { itemStep.toPx() }.coerceAtLeast(1f)
    val totalHPx = with(density) { totalHeight.toPx() }.coerceAtLeast(1f)
    val railCoords = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val offsetAnimation = remember { Animatable(0f) }
    val gestureTarget = remember { mutableStateOf<Float?>(null) }

    val dragAnimation = remember(scope, items.size, stepPx, padVPx, itemHPx) {
        DampedDragAnimation(
            animationScope = scope,
            initialValue = selectedIndexState.value.toFloat(),
            valueRange = 0f..(items.lastIndex.coerceAtLeast(1)).toFloat(),
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 78f / 56f,
            dragCoordinateSpace = { railCoords.value },
            onDragStarted = { position ->
                val idx = ((position.y - padVPx - itemHPx / 2f) / stepPx)
                    .fastRoundToInt().fastCoerceIn(0, itemsLatest.lastIndex)
                gestureTarget.value = idx.toFloat()
                updateValue(idx.toFloat())
            },
            onDragCancelled = {
                gestureTarget.value = null
                animateToValue(selectedIndexState.value.toFloat(), animatePress = false)
                scope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
            },
            onDragStopped = {
                val released = gestureTarget.value
                gestureTarget.value = null
                val target = (released ?: value).fastRoundToInt().fastCoerceIn(0, itemsLatest.lastIndex)
                if (target != selectedIndexState.value) haptics.tick()
                onSelectLatest(target)
                animateToValue(target.toFloat())
                scope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
            },
            onDrag = { _, dragAmount ->
                val cur = gestureTarget.value ?: value
                val next = (cur + dragAmount.y / stepPx).fastCoerceIn(0f, itemsLatest.lastIndex.toFloat())
                if (next.fastRoundToInt() != cur.fastRoundToInt()) haptics.tick()
                gestureTarget.value = next
                updateValue(next)
                scope.launch { offsetAnimation.snapTo(offsetAnimation.value + dragAmount.y) }
            },
            lensStyle = NativeControlLensStyle.TabBarIndicator,
        )
    }

    val gestureActive = gestureTarget.value != null
    LaunchedEffect(clampedSelected, dragAnimation, gestureActive) {
        if (!gestureActive && dragAnimation.targetValue != clampedSelected.toFloat()) {
            dragAnimation.animateToValue(clampedSelected.toFloat(), animatePress = false)
        }
    }

    val interactiveHighlight = remember(scope, padVPx, itemHPx, stepPx, totalHPx, dragAnimation) {
        InteractiveHighlight(
            animationScope = scope,
            position = { size, _ ->
                val centerY = padVPx + itemHPx / 2f + dragAnimation.value * stepPx
                val fraction = (offsetAnimation.value / totalHPx).fastCoerceIn(-1f, 1f)
                val panelShift = padVPx * fraction.sign * EaseOut.transform(abs(fraction))
                Offset(size.width / 2f, centerY + panelShift)
            },
        )
    }

    val platterPuff = remember { Animatable(0f, 0.001f) }
    LaunchedEffect(interactiveHighlight.isPressed) {
        val pressed = interactiveHighlight.isPressed
        val pressSpring = spring<Float>(0.625f, (4.0 * PI * PI / (0.28 * 0.28)).toFloat(), 0.001f)
        val releaseSpring = spring<Float>(0.5f, (4.0 * PI * PI / (0.38 * 0.38)).toFloat(), 0.001f)
        platterPuff.animateTo(if (pressed) 1f else 0f, if (pressed) pressSpring else releaseSpring)
    }

    val panelPressScale by remember(platterPuff, totalHPx) {
        derivedStateOf { 1f + 10f * platterPuff.value / (totalHPx / density.density).coerceAtLeast(1f) }
    }
    val pressLayerBlock: GraphicsLayerScope.() -> Unit = remember(panelPressScale) {
        {
            val fraction = (offsetAnimation.value / totalHPx).fastCoerceIn(-1f, 1f)
            translationY = padVPx * fraction.sign * EaseOut.transform(abs(fraction))
            scaleX = panelPressScale
            scaleY = panelPressScale
        }
    }

    CompositionLocalProvider(LocalGlassAppearance provides railAppearance) {
        val materialContext = rememberGlassMaterialContext()
        val colors = materialContext.colors
        val isDark = materialContext.isDark
        val badgeTextColor = if (colors.accent.luminance() > 0.5f) Color.Black else Color.White
        val inactiveAlpha = if (isDark) 0.78f else 0.58f
        val innerShadows = rememberNavigationInnerShadows(railAppearance.usesBackdrop, renderScale = 0.5f)
        val ownBarBackdrop = rememberLayerBackdrop()
        val tabsBackdrop = rememberLayerBackdrop()
        val sourceBackdrop = rememberCombinedBackdrop(effectiveBackdrop, ownBarBackdrop)
        val blurRadius = if (custom.navigationBlur) Dp.Unspecified else 0.dp
        val pressProgressState = dragAnimation.pressProgressState

        val indicatorLayerBlock: GraphicsLayerScope.() -> Unit = remember(
            dragAnimation, padVPx, stepPx, totalHPx, panelPressScale, custom.bottomBarElasticity,
        ) {
            {
                val fraction = (offsetAnimation.value / totalHPx).fastCoerceIn(-1f, 1f)
                val panelShift = padVPx * fraction.sign * EaseOut.transform(abs(fraction))
                translationY = padVPx + dragAnimation.value * stepPx + panelShift
                val velocity = dragAnimation.velocity / 10f
                val stretch = if (custom.bottomBarElasticity) velocity else 0f
                val liftScale = lerp(1f, 1.18f, dragAnimation.pressProgress.coerceIn(0f, 1f))
                scaleX = panelPressScale * liftScale * (1f - (stretch * 0.25f).fastCoerceIn(-0.18f, 0.18f))
                scaleY = panelPressScale * liftScale / (1f - (stretch * 0.65f).fastCoerceIn(-0.18f, 0.18f))
            }
        }

        ProvideGlassMaterialContext(materialContext) {
            Box(
                modifier = modifier
                    .width(railWidth)
                    .height(totalHeight)
                    .onGloballyPositioned { railCoords.value = it }
                    .then(dragAnimation.modifier)
                    .then(interactiveHighlight.gestureModifier),
            ) {
                // 1. Native Glasmio Navigation Glass Platter + InteractiveHighlight
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (sample && railAppearance.usesBackdrop) {
                                Modifier.layerBackdrop(ownBarBackdrop, reuseContent = true)
                            } else Modifier,
                        )
                        .navigationGlassBackground(
                            backdrop = effectiveBackdrop,
                            shape = { Capsule() },
                            containerColor = colors.container,
                            navigationMaterial = railAppearance.usesBackdrop,
                            innerShadows = innerShadows,
                            isDark = isDark,
                            pressProgressState = pressProgressState,
                            layerBlock = pressLayerBlock,
                            sampleBackdrop = sample,
                            appearance = railAppearance,
                            blurRadius = blurRadius,
                            materialContext = materialContext,
                        )
                        .then(interactiveHighlight.modifier),
                )

                // 2. Hidden 1.16x Accent Tab Source Portal (sampled by nativeControlLens liftedContent)
                if (sample && railAppearance.usesBackdrop) {
                    Column(
                        modifier = Modifier
                            .clearAndSetSemantics {}
                            .alpha(0f)
                            .fillMaxSize()
                            .layerBackdrop(tabsBackdrop)
                            .drawWithContent {
                                if (drawContext.graphicsLayer === tabsBackdrop.graphicsLayer) drawContent()
                            }
                            .graphicsLayer(pressLayerBlock)
                            .padding(vertical = padV, horizontal = padH),
                        verticalArrangement = Arrangement.spacedBy(itemGap),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        items.forEach { item ->
                            RailTabItemContent(
                                item = item,
                                tint = colors.accent,
                                compact = compact,
                                itemHeight = itemHeight,
                                scale = lerp(1f, 1.16f, dragAnimation.pressProgress.coerceIn(0f, 1f)),
                                badgeColor = colors.accent,
                                badgeTextColor = badgeTextColor,
                            )
                        }
                    }
                }

                // 3. Native Glasmio TabBarIndicator Refractive Water-Drop Lens Pill
                Box(
                    modifier = Modifier
                        .padding(horizontal = padH)
                        .fillMaxWidth()
                        .height(itemHeight)
                        .drawPlainBackdrop(
                            backdrop = if (sample && railAppearance.usesBackdrop) sourceBackdrop else emptyBackdrop(),
                            shape = { Capsule() },
                            effects = {
                                if (sample && railAppearance.usesBackdrop) {
                                    nativeControlLens(
                                        style = NativeControlLensStyle.TabBarIndicator,
                                        liftProgress = if (railAppearance.usesRefraction) dragAnimation.pressProgress else 0f,
                                        isDark = isDark,
                                        liftedContent = tabsBackdrop,
                                    )
                                }
                            },
                            layerBlock = indicatorLayerBlock,
                            onDrawSurface = {
                                if (!sample || !railAppearance.usesBackdrop) {
                                    drawRect(
                                        if (isDark) Color.White.copy(alpha = 0.12f)
                                        else Color.Black.copy(alpha = 0.08f),
                                    )
                                }
                            },
                        ),
                )

                // 4. Interactive Visible Tab Items
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(pressLayerBlock)
                        .selectableGroup()
                        .padding(vertical = padV, horizontal = padH),
                    verticalArrangement = Arrangement.spacedBy(itemGap),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == clampedSelected
                        val tint = if (isSelected) colors.accent else colors.content.copy(alpha = inactiveAlpha)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight)
                                .clip(Capsule())
                                .selectable(selected = isSelected, role = Role.Tab) {
                                    dragAnimation.press()
                                    if (!isSelected) haptics.tick()
                                    onSelectLatest(index)
                                    dragAnimation.release()
                                }
                                .semantics { contentDescription = item.label },
                            contentAlignment = Alignment.Center,
                        ) {
                            RailTabItemContent(
                                item = item,
                                tint = tint,
                                compact = compact,
                                itemHeight = itemHeight,
                                scale = 1f,
                                badgeColor = colors.accent,
                                badgeTextColor = badgeTextColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RailTabItemContent(
    item: GlassNavItem,
    tint: Color,
    compact: Boolean,
    itemHeight: Dp,
    scale: Float,
    badgeColor: Color,
    badgeTextColor: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(itemHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Image(
                imageVector = ImageVector.vectorResource(item.iconRes),
                contentDescription = null,
                modifier = Modifier.size(if (compact) 21.dp else 22.dp),
                colorFilter = ColorFilter.tint(tint),
            )
            if (item.badge > 0) {
                Box(
                    modifier = Modifier
                        .size(if (item.badge > 1) 14.dp else 7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(badgeColor),
                    contentAlignment = Alignment.Center,
                ) {
                    if (item.badge > 1) {
                        Text(
                            item.badge.coerceAtMost(99).toString(),
                            color = badgeTextColor,
                            fontSize = Type.micro,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (!compact) {
            Text(
                text = item.label,
                color = tint,
                fontSize = Type.micro,
                maxLines = 1,
            )
        }
    }
}
