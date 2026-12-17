package com.muyao.wanzaihyperos.ui.design.liquid

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.lerp
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.glass.BottomNavigationContact
import io.github.neoruaa.glasmio.glass.GlassSurfaceStyle
import io.github.neoruaa.glasmio.glass.LocalBottomControlContact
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
    val effectiveBackdrop = backdrop ?: LocalGlassBackdrop.current
    val effectiveReduceTransparency = appearance.reduceTransparency || !custom.bottomBarGlass
    val clampedSelected = if (items.isEmpty()) -1 else selected.coerceIn(items.indices)
    val navModifier = Modifier
        .padding(start = if (custom.floatingNavigation) 18.dp else 0.dp,
            end = if (custom.floatingNavigation) 18.dp else 0.dp,
            bottom = if (custom.floatingNavigation) { if (inset > 0.dp) inset + 6.dp else 16.dp } else inset)
        .fillMaxWidth()

    var barPullBridge by remember { mutableFloatStateOf(0f) }
    var orbPullBridge by remember { mutableFloatStateOf(0f) }
    var orbPressBridge by remember { mutableFloatStateOf(0f) }
    var crossedSnapThreshold by remember { mutableStateOf(false) }

    val pagerBridge by remember(pagerBridgeProgress) {
        derivedStateOf { pagerBridgeProgress().coerceIn(0f, 1f) }
    }
    val rawProximity = if (motion.canMove) {
        maxOf(barPullBridge, orbPullBridge, pagerBridge, orbPressBridge).coerceIn(0f, 1f)
    } else 0f
    val smoothProximity by animateFloatAsState(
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
    val contactMergeState = remember {
        derivedStateOf { (0.30f + 0.70f * smoothProximity).coerceIn(0f, 1f) }
    }
    val splitGap = lerp(8.dp, 1.dp, smoothProximity)

    val onSelectLatest by rememberUpdatedState(onSelect)
    val split = items.size >= 5
    val useLiquidContact = split && !effectiveReduceTransparency && custom.navigationBlur && motion.glassIsTranslucent

    CompositionLocalProvider(LocalGlassAppearance provides appearance.copy(
        materialAlphaMultiplier = appearance.materialAlphaMultiplier * 0.45f,
        reduceTransparency = effectiveReduceTransparency,
    )) {
        val mainBar: @Composable (Modifier) -> Unit = { barMod ->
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
                modifier = barMod,
            )
        }
        val detachedOrb: @Composable (Modifier) -> Unit = { orbMod ->
            val detachedItem = items.last()
            val orbDragModifier = if (motion.canMove) {
                Modifier.pointerInput(items.lastIndex, touchSlop) {
                    val pullThresholdPx = with(density) { 44.dp.toPx() }.coerceAtLeast(1f)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        orbPressBridge = 0.36f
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
                            orbPressBridge = 0f
                            orbPullBridge = 0f
                        }
                    }
                }
            } else Modifier
            Box(
                modifier = orbMod
                    .size(NavigationBarSurfaceHeight)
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
                            if (clampedSelected == items.lastIndex) io.github.neoruaa.glasmio.core.LocalGlassColors.current.accent
                            else io.github.neoruaa.glasmio.core.LocalGlassColors.current.content,
                        ),
                    )
                }
            }
        }

        if (useLiquidContact) {
            BottomNavigationContact(
                backdrop = backdrop ?: LocalGlassBackdrop.current,
                modifier = navModifier.then(modifier),
                mergedProgress = contactMergeState,
                smoothnessDp = 12.dp,
            ) {
                val owner = LocalBottomControlContact.current
                mainBar(Modifier.weight(1f))
                Spacer(Modifier.width(splitGap))
                detachedOrb(owner?.neighborRecordingModifier ?: Modifier)
            }
        } else {
            Row(
                modifier = navModifier.then(modifier),
                horizontalArrangement = Arrangement.spacedBy(if (split) splitGap else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                mainBar(Modifier.weight(1f))
                if (split) detachedOrb(Modifier)
            }
        }
    }
}
