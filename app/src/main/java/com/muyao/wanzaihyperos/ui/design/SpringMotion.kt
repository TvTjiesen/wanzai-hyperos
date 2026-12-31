package com.muyao.wanzaihyperos.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization
import com.muyao.wanzaihyperos.ui.design.liquid.LocalPageActive
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object SpringMotion {
    const val Damping = 0.78f
    const val Stiffness = 380f
    const val StaggerMillis = 24L
}

internal class VisibleScrollDelta {
    private var keys = arrayOfNulls<Any>(0)
    private var offsets = IntArray(0)
    private var count = 0

    fun update(items: List<LazyListItemInfo>): Float {
        var delta = 0f
        match@ for (i in items.indices) {
            val item = items[i]
            for (j in 0 until count) {
                if (keys[j] == item.key) {
                    delta = (offsets[j] - item.offset).toFloat()
                    break@match
                }
            }
        }
        // Compose's scroll fast path reuses and shifts measured items in place.
        if (items.size > keys.size) {
            keys = arrayOfNulls(items.size)
            offsets = IntArray(items.size)
        }
        for (i in items.indices) {
            keys[i] = items[i].key
            offsets[i] = items[i].offset
        }
        for (i in items.size until count) keys[i] = null
        count = items.size
        return delta
    }
}

internal fun scrollMotionLag(current: Float, delta: Float, limit: Float): Float =
    (current + delta * .65f).coerceIn(-limit, limit)

internal data class ScrollSpring(val offset: Float = 0f, val velocity: Float = 0f)

internal fun scrollSpringStep(state: ScrollSpring, delta: Float, elapsed: Float, limit: Float): ScrollSpring {
    val dt = elapsed.coerceIn(.001f, .032f)
    val displaced = scrollMotionLag(state.offset, delta, limit)
    // Critically damped spring: c = 2 * sqrt(k * m), with unit mass.
    val velocity = state.velocity + (-120f * displaced - 24f * state.velocity) * dt
    val offset = (displaced + velocity * dt).coerceIn(-limit, limit)
    return if (kotlin.math.abs(offset) < .05f && kotlin.math.abs(velocity) < .5f && delta == 0f) ScrollSpring()
    else ScrollSpring(offset, velocity)
}

internal data class ScrollDeltaFilter(val value: Float = 0f, val velocity: Float = 0f)

/** Smooths slow integer-pixel layout jitter while leaving fast gesture deltas responsive. */
internal fun filterScrollDelta(
    state: ScrollDeltaFilter,
    delta: Float,
    elapsed: Float,
    deadZone: Float = 0.75f,
): ScrollDeltaFilter {
    val dt = elapsed.coerceIn(.001f, .032f)
    val rawVelocity = delta / dt
    val velocity = state.velocity + (rawVelocity - state.velocity) * (dt / (0.045f + dt))
    val filtered = if (kotlin.math.abs(velocity) < 36f) {
        val lowPassed = state.value + (delta - state.value) * (dt / (0.08f + dt))
        if (kotlin.math.abs(lowPassed) < deadZone) 0f else lowPassed
    } else delta
    return ScrollDeltaFilter(filtered, velocity)
}

class SpringListEntrance internal constructor(val list: LazyListState) {
    internal var lag by mutableFloatStateOf(0f)
}

@Composable
fun rememberSpringListEntrance(list: LazyListState): SpringListEntrance {
    val entrance = remember(list) { SpringListEntrance(list) }
    val active = LocalPageActive.current
    val motion = rememberMotion()
    val springEnabled = LocalThemeCustomization.current.scrollSpringEnabled
    val limit = with(LocalDensity.current) { 32.dp.toPx() }
    LaunchedEffect(entrance, active, motion.canMove, springEnabled, limit) {
        entrance.lag = 0f
        if (!springEnabled || !active || !motion.canMove) return@LaunchedEffect
        coroutineScope {
            var pendingDelta = 0f
            val wake = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
            launch {
                val scrollDelta = VisibleScrollDelta()
                // Observe the measure result, not the possibly unchanged visible-items list.
                snapshotFlow { list.layoutInfo }.collect { layout ->
                    val delta = scrollDelta.update(layout.visibleItemsInfo)
                    if (list.isScrollInProgress && delta != 0f) {
                        pendingDelta += delta
                        wake.trySend(Unit)
                    }
                }
            }
            var state = ScrollSpring()
            var deltaFilter = ScrollDeltaFilter()
            while (isActive) {
                wake.receive()
                var previousFrame = withFrameNanos { it }
                do {
                    val frame = withFrameNanos { it }
                    val delta = pendingDelta
                    pendingDelta = 0f
                    val elapsed = (frame - previousFrame) / 1_000_000_000f
                    deltaFilter = if (delta == 0f && !list.isScrollInProgress) ScrollDeltaFilter()
                    else filterScrollDelta(deltaFilter, delta, elapsed)
                    state = scrollSpringStep(state, deltaFilter.value, elapsed, limit)
                    previousFrame = frame
                    entrance.lag = state.offset
                } while (state != ScrollSpring() || pendingDelta != 0f || list.isScrollInProgress)
            }
        }
    }
    return entrance
}

/**
 * 列表滚动惯性拖尾：保留手势顺滑感，不重播透明度/位移动画，回到首页不闪烁。
 */
@Composable
fun Modifier.springListEntrance(entrance: SpringListEntrance, key: Any, index: Int = 0): Modifier {
    if (index >= 8) return this
    val motion = rememberMotion()
    val active = LocalPageActive.current
    if (!LocalThemeCustomization.current.scrollSpringEnabled || !motion.canMove || !active) return this
    return graphicsLayer {
        val info = entrance.list.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.key == key }
        val height = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
        val position = item?.let { ((it.offset + it.size * .5f - info.viewportStartOffset) / height).coerceIn(0f, 1f) } ?: .5f
        translationY = entrance.lag * (.15f + .85f * position)
    }
}

@Composable
fun Modifier.springPress(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val motion = rememberMotion()
    val scale = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed && motion.canMove) 0.96f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, SpringMotion.Stiffness),
        label = "springPress",
    )
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

private const val PRESS_DOWN_SCALE = 0.955f
private const val PRESS_DOWN_MS = 45
private const val PRESS_RELEASE_DAMPING = 0.80f
private const val PRESS_RELEASE_STIFFNESS = 820f
private const val PRESS_INACTIVE_RESET_MS = 140L

private val CrispPressReleaseSpring = spring<Float>(PRESS_RELEASE_DAMPING, PRESS_RELEASE_STIFFNESS)

/**
 * 统一的干脆等比按压缩放（不阻塞事件、无原生水波纹残留）：
 * - 按下 45ms 快速收紧至 0.955f，跟手不发软；
 * - 切离当前页时延迟 140ms 后静默归零，既不打断起跳第一帧，回首页也不会卡在压缩态。
 */
@Composable
fun Modifier.pressScaleFeedback(
    enabled: Boolean = true,
    active: Boolean = LocalPageActive.current,
): Modifier {
    val motion = rememberMotion()
    if (!enabled || !motion.canMove) return this
    val scope = rememberCoroutineScope()
    val press = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (!active) {
            delay(PRESS_INACTIVE_RESET_MS)
            press.snapTo(0f)
        }
    }
    return this
        .graphicsLayer {
            val scale = 1f - (1f - PRESS_DOWN_SCALE) * press.value
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin.Center
        }
        .pointerInput(motion.canMove) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                scope.launch { press.animateTo(1f, tween(PRESS_DOWN_MS, easing = FastOutSlowInEasing)) }
                try {
                    waitForUpOrCancellation()
                } finally {
                    scope.launch { press.animateTo(0f, CrispPressReleaseSpring) }
                }
            }
        }
}
