// SPDX-License-Identifier: Apache-2.0 | Original work by TvTjiesen (https://github.com/TvTjiesen/wanzai-hyperos) — retain attribution on reuse.
package com.muyao.wanzaihyperos.ui.design.liquid

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization
import com.muyao.wanzaihyperos.ui.design.rememberHaptics
import com.muyao.wanzaihyperos.ui.design.rememberMotion
import com.muyao.wanzaihyperos.ui.design.glass.BarOptics
import com.muyao.wanzaihyperos.ui.design.glass.rememberRailBloomHighlight
import com.muyao.wanzaihyperos.ui.design.glass.glasmioBloomStrokeOverlay
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlassSurfaceStyle
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.Backdrop
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun GlassNavRail(
    items: List<GlassNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    sampleReady: Boolean = true,
    explicitOptics: Boolean = false,
    bloomStrokeEnabled: Boolean = true,
) {
    val custom = LocalThemeCustomization.current
    val appearance = LocalGlassAppearance.current
    val glassColors = LocalGlassColors.current
    val motion = rememberMotion()
    val haptics = rememberHaptics()
    val effectiveBackdrop = backdrop ?: LocalGlassBackdrop.current
    val reduceTransparency = appearance.reduceTransparency || !custom.bottomBarGlass
    val sample = sampleReady && !reduceTransparency && backdropIsLive(effectiveBackdrop)
    val railAppearance = appearance.copy(
        reduceTransparency = reduceTransparency || !sample,
        materialAlphaMultiplier = (appearance.materialAlphaMultiplier * 0.78f).coerceAtMost(1f),
    )
    val surfaceColors = MiuixTheme.colorScheme
    val isDark = surfaceColors.background.luminance() < 0.5f
    val shape = RoundedCornerShape(if (compact) 26.dp else 30.dp)
    val width = if (compact) 64.dp else 76.dp
    val highlight = rememberRailBloomHighlight(bloomStrokeEnabled && sample, motion.canMove, isDark)
    val clampedSelected = if (items.isEmpty()) -1 else selected.coerceIn(items.indices)
    val itemStep = if (compact) 58.dp else 64.dp
    val selectedOffset by animateDpAsState(
        targetValue = if (clampedSelected < 0) 0.dp else itemStep * clampedSelected,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f),
        label = "railSelectedPill",
    )
    CompositionLocalProvider(LocalGlassAppearance provides railAppearance) {
        Box(
            modifier = modifier
                .width(width)
                .wrapContentHeight(),
            contentAlignment = Alignment.TopCenter,
        ) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth().wrapContentHeight()
                    .glasmioBloomStrokeOverlay(shape, highlight, enabled = bloomStrokeEnabled && sample),
                backdrop = effectiveBackdrop,
                shape = shape,
                style = GlassSurfaceStyle.Navigation,
                sampleBackdrop = sample,
                frostRadius = if (!custom.navigationBlur) 0.dp else if (explicitOptics) BarOptics.CONTAINER_BLUR else null,
                refractionHeight = if (explicitOptics) BarOptics.CONTAINER_LENS_HEIGHT else androidx.compose.ui.unit.Dp.Unspecified,
                refractionAmount = if (explicitOptics) BarOptics.CONTAINER_LENS_AMOUNT else androidx.compose.ui.unit.Dp.Unspecified,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (clampedSelected >= 0) {
                        Box(
                            Modifier.padding(top = 10.dp + selectedOffset)
                                .padding(horizontal = 6.dp)
                                .fillMaxWidth()
                                .height(if (compact) 50.dp else 56.dp)
                                .clip(RoundedCornerShape(if (compact) 18.dp else 22.dp))
                                .background(glassColors.accent.copy(alpha = 0.14f)),
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .selectableGroup().padding(vertical = 10.dp, horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        items.forEachIndexed { index, item ->
                            val isSelected = index == clampedSelected
                            val tint = if (isSelected) glassColors.accent else glassColors.content.copy(alpha = 0.78f)
                            val showLabel = !compact
                            Column(
                                modifier = Modifier.width(if (compact) 52.dp else 64.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .selectable(selected = isSelected, role = Role.Tab) {
                                        if (!isSelected) haptics.tick()
                                        onSelect(index)
                                    }
                                    .semantics { contentDescription = item.label }
                                    .padding(vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Image(
                                        imageVector = ImageVector.vectorResource(item.iconRes),
                                        contentDescription = null,
                                        modifier = Modifier.size(if (compact) 22.dp else 24.dp),
                                        colorFilter = ColorFilter.tint(tint),
                                    )
                                    if (item.badge > 0) {
                                        Box(
                                            Modifier.padding(start = 2.dp, bottom = 2.dp)
                                                .size(if (item.badge > 1) 16.dp else 8.dp)
                                                .clip(RoundedCornerShape(50))
                                            .background(glassColors.accent),
                                            contentAlignment = Alignment.Center,
                                        ) { if (item.badge > 1) Text(item.badge.coerceAtMost(99).toString(), color = glassColors.content, fontSize = Type.micro, maxLines = 1) }
                                    }
                                }
                                if (showLabel) Text(item.label, color = tint, fontSize = Type.micro, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
