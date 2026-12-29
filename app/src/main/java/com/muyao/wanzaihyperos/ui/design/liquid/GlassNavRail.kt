// SPDX-License-Identifier: Apache-2.0 | Original work by TvTjiesen (https://github.com/TvTjiesen/wanzai-hyperos) — retain attribution on reuse.
package com.muyao.wanzaihyperos.ui.design.liquid

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.rememberHaptics
import io.github.neoruaa.glasmio.core.LocalGlassColors
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun GlassNavRail(
    items: List<GlassNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: io.github.neoruaa.glasmio.glass.render.Backdrop?,
    modifier: Modifier = Modifier,
) {
    val glassColors = LocalGlassColors.current
    val surfaceColors = MiuixTheme.colorScheme
    val haptics = rememberHaptics()
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .width(76.dp)
            .fillMaxHeight(0.72f)
            .clip(shape)
            .background(surfaceColors.surface.copy(alpha = 0.82f), shape)
            .border(1.dp, surfaceColors.dividerLine.copy(alpha = 0.7f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selected
                val tint = if (isSelected) glassColors.accent else glassColors.content.copy(alpha = 0.78f)
                Column(
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isSelected) glassColors.accent.copy(alpha = 0.14f) else surfaceColors.surface.copy(alpha = 0f),
                        )
                        .semantics {
                            role = Role.Tab
                            this.selected = isSelected
                            contentDescription = item.label
                        }
                        .clickable {
                            if (!isSelected) haptics.tick()
                            onSelect(index)
                        }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    androidx.compose.foundation.Image(
                        imageVector = ImageVector.vectorResource(item.iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        colorFilter = ColorFilter.tint(tint),
                    )
                    Text(
                        text = item.label,
                        color = tint,
                        fontSize = Type.micro,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
