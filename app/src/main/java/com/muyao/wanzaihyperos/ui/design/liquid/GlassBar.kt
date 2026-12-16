package com.muyao.wanzaihyperos.ui.design.liquid

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.GlassSurfaceStyle
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBar
import io.github.neoruaa.glasmio.ui.GlasmioTabItem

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
) {
    val custom = com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization.current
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

    CompositionLocalProvider(LocalGlassAppearance provides appearance.copy(
        materialAlphaMultiplier = appearance.materialAlphaMultiplier * 0.45f,
        reduceTransparency = effectiveReduceTransparency,
    )) {
        val split = items.size >= 5
        Row(
            modifier = navModifier.then(modifier),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                modifier = Modifier.weight(1f),
            )
            if (split) {
                val detachedItem = items.last()
                GlasmioIconButton(
                    onClick = { onSelect(items.lastIndex) },
                    size = io.github.neoruaa.glasmio.ui.NavigationBarSurfaceHeight,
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
    }
}
