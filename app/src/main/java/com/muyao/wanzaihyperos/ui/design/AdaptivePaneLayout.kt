package com.muyao.wanzaihyperos.ui.design

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.floor

@Composable
fun AdaptiveTwoPane(
    modifier: Modifier = Modifier,
    layout: WanzaiWindowLayout = LocalWanzaiWindowLayout.current,
    primary: @Composable () -> Unit,
    secondary: @Composable () -> Unit,
) {
    Layout(content = {
        Box(Modifier.clipToBounds()) { primary() }
        if (layout.secondaryPanePx != null) Box(Modifier.clipToBounds()) { secondary() }
    }, modifier = modifier) { measurables, constraints ->
        val p = layout.primaryPanePx
        val s = layout.secondaryPanePx
        val useFallbackPrimary = p.width <= 0 || p.height <= 0
        val pW = if (useFallbackPrimary) constraints.maxWidth else p.width.coerceIn(0, constraints.maxWidth)
        val pH = if (useFallbackPrimary) constraints.maxHeight else p.height.coerceIn(0, constraints.maxHeight)
        val maxW = constraints.maxWidth
        val maxH = constraints.maxHeight
        val primaryPlaceable = measurables[0].measure(Constraints.fixed(pW, pH))
        val secondaryPlaceable = if (s != null && s.width > 0 && s.height > 0 && measurables.size > 1) {
            measurables[1].measure(
                Constraints.fixed(
                    s.width.coerceIn(0, maxW),
                    s.height.coerceIn(0, maxH),
                ),
            )
        } else null
        layout(maxW, maxH) {
            primaryPlaceable.place(if (useFallbackPrimary) 0 else p.left, if (useFallbackPrimary) 0 else p.top)
            if (secondaryPlaceable != null && s != null) secondaryPlaceable.place(s.left, s.top)
        }
    }
}

@Composable
fun AdaptivePaneSlot(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.clipToBounds()) { content() }
}

fun paneGridColumns(availableWidth: Dp, minimumCellWidth: Dp, gap: Dp): Int {
    if (minimumCellWidth <= 0.dp) return 1
    return floor((availableWidth + gap) / (minimumCellWidth + gap)).toInt().coerceAtLeast(1)
}
