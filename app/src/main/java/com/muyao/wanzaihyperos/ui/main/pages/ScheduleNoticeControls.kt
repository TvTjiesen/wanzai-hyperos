package com.muyao.wanzaihyperos.ui.main.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.ui.main.HorizontalDragZones
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl

/** The timetable and notices share Glasmio's track, lens, drag and spring. */
@Composable
internal fun <T> ScheduleNoticeSelector(
    items: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    selectOnIndicatorTap: Boolean = false,
    itemContent: (@Composable BoxScope.(T, Boolean) -> Unit)? = null,
) {
    val zoneKey = remember { "schedule-notice-selector-${System.identityHashCode(items)}" }
    val horizontalScrollGuard = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                Offset(available.x, 0f)

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                Velocity(available.x, 0f)
        }
    }
    DisposableEffect(zoneKey) {
        onDispose {
            HorizontalDragZones.set(zoneKey, null)
            HorizontalDragZones.releasePointers(zoneKey)
        }
    }
    GlasmioSegmentedControl(
        items = items,
        selected = selected,
        onSelected = onSelected,
        modifier = modifier
            .nestedScroll(horizontalScrollGuard)
            .onGloballyPositioned { HorizontalDragZones.set(zoneKey, it.boundsInRoot()) }
            .pointerInput(zoneKey) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                    var dx = 0f
                    var dy = 0f
                    var horizontalClaimed = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            if (!horizontalClaimed) {
                                dx += change.position.x - change.previousPosition.x
                                dy += change.position.y - change.previousPosition.y
                                if (kotlin.math.abs(dy) > slop && kotlin.math.abs(dy) > kotlin.math.abs(dx) * 1.35f) break
                                // Early cross-axis claim only prevents SwipeToSwitchSection; never consume
                                // before full touchSlop so DampedDragAnimation can start its own pill drag.
                                if (kotlin.math.abs(dx) > slop * 0.45f && kotlin.math.abs(dx) >= kotlin.math.abs(dy) * 0.65f) {
                                    HorizontalDragZones.claimPointer(down.id.value, zoneKey)
                                }
                                if (kotlin.math.abs(dx) > slop && kotlin.math.abs(dx) >= kotlin.math.abs(dy) * 0.65f) {
                                    horizontalClaimed = true
                                    HorizontalDragZones.claimPointer(down.id.value, zoneKey)
                                    if (!change.isConsumed) change.consume()
                                }
                            } else if (!change.isConsumed) {
                                change.consume()
                            }
                        }
                    } finally {
                        HorizontalDragZones.releasePointers(zoneKey)
                    }
                }
            },
        height = height,
        itemContent = itemContent,
        selectOnIndicatorTap = selectOnIndicatorTap,
    )
}

/** Keep the action, keyboard focus and role without a rectangular theme indication. */
internal fun Modifier.scheduleNoticeClick(
    onClickLabel: String,
    onClick: () -> Unit,
): Modifier = clickable(
    interactionSource = null,
    indication = null,
    onClickLabel = onClickLabel,
    role = Role.Button,
    onClick = onClick,
)

/** The row owns the click; this cue must not introduce another focusable button. */
@Composable
internal fun ScheduleNoticeActionCue(text: String, prominent: Boolean) {
    GlassSurface(
        modifier = Modifier.clearAndSetSemantics { },
        shape = CircleShape,
        emphasis = if (prominent) GlassEmphasis.Prominent else GlassEmphasis.Regular,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
