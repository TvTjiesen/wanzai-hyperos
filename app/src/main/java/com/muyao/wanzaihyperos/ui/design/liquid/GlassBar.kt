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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.round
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
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.core.LocalGlassColors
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
    compact: Boolean = false,
    onExpand: () -> Unit = {},
) {
    val custom = com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization.current
    val motion = com.muyao.wanzaihyperos.ui.design.rememberMotion()
    val haptics = com.muyao.wanzaihyperos.ui.design.rememberHaptics()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val inset = systemInset ?: WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val tabs = rememberGlassNavTabs(items)
    val appearance = LocalGlassAppearance.current
    val effectiveReduceTransparency = appearance.reduceTransparency || !custom.bottomBarGlass
    val clampedSelected = if (items.isEmpty()) -1 else selected.coerceIn(items.indices)
    val navModifier = modifier
        .fillMaxWidth()
        .padding(start = 18.dp,
            end = 18.dp,
            bottom = if (custom.floatingNavigation) { if (inset > 0.dp) inset + 6.dp else 16.dp } else inset)

    var barPullBridge by remember { mutableFloatStateOf(0f) }
    var orbPullBridge by remember { mutableFloatStateOf(0f) }
    var crossedSnapThreshold by remember { mutableStateOf(false) }

    val pagerBridgeLatest by rememberUpdatedState(pagerBridgeProgress)
    val pagerBridge by remember {
        derivedStateOf { pagerBridgeLatest().coerceIn(0f, 1f) }
    }
    // Only engage native Glasmio magnetic liquid contact during actual drag/swipe approach across the split gap.
    val rawProximity by remember(motion.canMove) {
        derivedStateOf {
            if (motion.canMove) {
                maxOf(barPullBridge, orbPullBridge, pagerBridge).coerceIn(0f, 1f)
            } else 0f
        }
    }
    val smoothProximityState = animateFloatAsState(
        targetValue = rawProximity,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 420f,
        ),
        label = "bottomBarMagneticSnap",
    )
    // Native Glasmio BottomNavigationContact smoothness ramp:
    // - At rest (gap=10dp, mergedProgress=0.15 -> smoothness=1.8dp): 100% crisp separated dual capsules.
    // - On approach (gap->1dp, mergedProgress->1.0 -> smoothness=12dp): native AGSL SDF liquid meniscus bridge.
    val contactMergeState = remember(smoothProximityState) {
        derivedStateOf {
            val p = smoothProximityState.value.coerceIn(0f, 1f)
            0.15f + 0.85f * p
        }
    }
    LaunchedEffect(rawProximity >= 0.58f) {
        val engaged = rawProximity >= 0.58f
        if (engaged && !crossedSnapThreshold) {
            haptics.tick()
        }
        crossedSnapThreshold = engaged
    }

    val onSelectLatest by rememberUpdatedState(onSelect)
    val split = items.size >= 5
    val useNativeLiquidContact = split && !effectiveReduceTransparency && custom.navigationBlur
    val effectiveCompact = motion.canMove && compact && !(split && clampedSelected == items.lastIndex)
    val compactProgressState = animateFloatAsState(
        targetValue = if (effectiveCompact) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 420f,
        ),
        label = "bottomBarCompact",
    )

    val barContent: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        val contactOwner = LocalBottomControlContact.current
        GlasmioNavigationBar(
            items = if (split) tabs.dropLast(1) else tabs,
            selectedKey = if (split && clampedSelected >= items.lastIndex) -1 else clampedSelected,
            onSelected = { idx ->
                if (effectiveCompact) onExpand()
                onSelect(idx)
            },
            onExpand = onExpand,
            compactProgress = compactProgressState,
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
            modifier = Modifier.weight(1f),
        )
        if (split) {
            val proximityState = smoothProximityState
            Spacer(Modifier.layout { measurable, constraints ->
                val gapPx = (10f - 9f * proximityState.value).coerceIn(1f, 10f).dp.roundToPx()
                val placeable = measurable.measure(constraints.copy(minWidth = gapPx, maxWidth = gapPx))
                layout(gapPx, placeable.height) { placeable.place(0, 0) }
            })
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
            val orbSize = androidx.compose.ui.unit.lerp(
                NavigationBarSurfaceHeight,
                48.dp,
                compactProgressState.value.coerceIn(0f, 1f),
            )
            Box(
                modifier = Modifier
                    .size(orbSize)
                    .then(contactOwner?.neighborRecordingModifier ?: Modifier)
                    .then(orbDragModifier),
                contentAlignment = Alignment.Center,
            ) {
                GlasmioIconButton(
                    onClick = {
                        if (effectiveCompact) onExpand()
                        onSelect(items.lastIndex)
                    },
                    size = orbSize,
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
                        imageVector = tabs.last().icon ?: ImageVector.vectorResource(detachedItem.iconRes),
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

    CompositionLocalProvider(LocalGlassAppearance provides appearance.copy(
        materialAlphaMultiplier = (appearance.materialAlphaMultiplier * 0.78f).coerceAtMost(1f),
        reduceTransparency = effectiveReduceTransparency,
    )) {
        if (useNativeLiquidContact) {
            BottomNavigationContact(
                backdrop = backdrop ?: LocalGlassBackdrop.current,
                modifier = navModifier,
                mergedProgress = contactMergeState,
                smoothnessDp = 12.dp,
                content = barContent,
            )
        } else {
            Row(
                modifier = navModifier,
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
                content = barContent,
            )
        }
    }
}

@Composable
private fun rememberGlassNavTabs(items: List<GlassNavItem>): List<GlasmioTabItem<Int>> {
    val icons = items.map { item -> ImageVector.vectorResource(item.iconRes) }
    return remember(items, icons) {
        items.mapIndexed { index, item ->
            GlasmioTabItem(
                key = index,
                label = item.label,
                symbol = SfSymbol.House,
                icon = icons[index],
                badge = item.badge.coerceAtLeast(0),
            )
        }
    }
}
