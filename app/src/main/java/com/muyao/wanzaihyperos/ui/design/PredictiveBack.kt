package com.muyao.wanzaihyperos.ui.design

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch

private class PredictiveBackRecovery {
    var job: Job? = null
    var generation: Int = 0
    var disposed = false
}

internal fun predictiveBackInitialVelocity(progress: Float, previousProgress: Float, elapsedMillis: Long): Float {
    if (elapsedMillis <= 0L) return 0f
    val velocity = (progress - previousProgress) * 1000f / elapsedMillis
    return if (velocity.isFinite()) velocity.coerceIn(-4f, 4f) else 0f
}

/** Rebase a new predictive-back stream onto the currently presented progress. */
internal fun predictiveBackGestureProgress(start: Float, firstEvent: Float, event: Float): Float {
    val origin = if (start.isFinite()) start.coerceIn(0f, 1f) else 0f
    val first = if (firstEvent.isFinite()) firstEvent.coerceIn(0f, 1f) else 0f
    val current = if (event.isFinite()) event.coerceIn(0f, 1f) else first
    val delta = current - first
    return (origin + delta).coerceIn(0f, 1f)
}

@Composable
fun GlobalPredictiveBack(
    enabled: Boolean = true,
    predictive: Boolean = com.muyao.wanzaihyperos.data.UiPrefs.themeCustomization.predictiveBack,
    completeToTwo: Boolean = true,
    onProgress: (progress: Float, swipeEdge: Int) -> Unit = { _, _ -> },
    onBack: () -> Unit,
) {
    val tracking = predictive && rememberMotion().animationsEnabled
    val latestEnabled by rememberUpdatedState(enabled)
    val latestTracking by rememberUpdatedState(tracking)
    val latestCompleteToTwo by rememberUpdatedState(completeToTwo)
    val latestProgress by rememberUpdatedState(onProgress)
    val latestBack by rememberUpdatedState(onBack)
    val progress = remember { Animatable(0f) }
    val recovery = remember { PredictiveBackRecovery() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(enabled, tracking) {
        val generation = ++recovery.generation
        recovery.job?.cancelAndJoin()
        if (!enabled || !tracking) {
            progress.snapTo(0f)
            latestProgress(0f, 0)
        }
        if (generation == recovery.generation) recovery.disposed = false
    }
    DisposableEffect(enabled, tracking, recovery) {
        onDispose {
            recovery.generation++
            recovery.job?.cancel()
            latestProgress(0f, 0)
        }
    }
    DisposableEffect(recovery) {
        onDispose {
            recovery.disposed = true
            recovery.generation++
            recovery.job?.cancel()
            latestProgress(0f, 0)
        }
    }
    BackHandler(enabled = enabled && !tracking, onBack = { latestBack() })
    PredictiveBackHandler(enabled = enabled && tracking) { events ->
        if (recovery.disposed || !latestEnabled || !latestTracking) return@PredictiveBackHandler
        val generation = ++recovery.generation
        fun isCurrent() =
            generation == recovery.generation && !recovery.disposed && latestEnabled && latestTracking

        fun publish(value: Float, edge: Int) {
            if (isCurrent()) latestProgress(value.coerceIn(0f, 1f), edge)
        }

        recovery.job?.cancelAndJoin()
        val start = progress.value.coerceIn(0f, 1f)
        var firstEvent: Float? = null
        var edge = 0
        var previousProgress = start
        var previousTime: Long? = null
        var releaseVelocity = 0f
        try {
            events.collect { event ->
                if (!isCurrent()) return@collect
                val first = firstEvent ?: event.progress.also {
                    firstEvent = it
                    edge = event.swipeEdge
                }
                val now = SystemClock.uptimeMillis()
                val next = predictiveBackGestureProgress(start, first, event.progress)
                val lastTime = previousTime
                if (lastTime == null || now > lastTime) {
                    if (lastTime != null) {
                        releaseVelocity = predictiveBackInitialVelocity(next, previousProgress, now - lastTime)
                    }
                    previousProgress = next
                    previousTime = now
                    progress.snapTo(next)
                    publish(progress.value, edge)
                }
            }
                if (isCurrent() && latestCompleteToTwo) {
                    // Continue from the live presentation; the gesture edge only controls horizontal direction.
                    progress.animateTo(
                        1f,
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Motion.OVERLAY_OUT_STIFFNESS),
                        initialVelocity = releaseVelocity,
                    ) {
                        publish(value, edge)
                    }
                }
            if (isCurrent()) latestBack()
        } catch (cancelled: CancellationException) {
            if (isCurrent()) {
                recovery.job = scope.launch {
                    if (!isCurrent()) return@launch
                    progress.animateTo(
                        0f,
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Motion.OVERLAY_IN_STIFFNESS),
                        initialVelocity = releaseVelocity,
                    ) {
                        publish(value, edge)
                    }
                    publish(0f, edge)
                }
            }
            throw cancelled
        }
    }
}

@Composable
fun Modifier.predictiveBackTransform(progress: Float, swipeEdge: Int = 0): Modifier =
    predictiveBackTransform(progress = { progress }, swipeEdge = { swipeEdge })

/** Reads predictive-back progress strictly in the graphicsLayer draw phase (0 recompositions/frame).
 *  Range `0f..1f` tracks the live finger and glides continuously to `1f` (100% width off-screen) on commit. */
@Composable
fun Modifier.predictiveBackTransform(progress: () -> Float, swipeEdge: () -> Int = { 0 }): Modifier {
    val canMove = rememberMotion().canMove
    return graphicsLayer {
        val raw = progress().coerceIn(0f, 1f)
        if (raw <= 0.001f) {
            alpha = 1f
            translationX = 0f
            scaleX = 1f
            scaleY = 1f
            clip = false
            return@graphicsLayer
        }
        // Official MiuixDefault continuous horizontal slide: 1:1 full-width glide,
        // alpha=1f, scale=1f, clip=false (zero saveLayerAlpha FBO, zero release discontinuity).
        // Exit direction is always left-to-right regardless of which screen edge starts the back gesture.
        alpha = 1f
        scaleX = 1f
        scaleY = 1f
        clip = false
        if (canMove) {
            translationX = kotlin.math.round(size.width * raw)
        } else {
            translationX = 0f
            alpha = 1f - raw
        }
    }
}

@Composable
fun Modifier.predictiveBackEdgeGesture(
    enabled: Boolean = true,
    predictive: Boolean = com.muyao.wanzaihyperos.data.UiPrefs.themeCustomization.predictiveBack,
    completeToTwo: Boolean = true,
    onProgress: (progress: Float, swipeEdge: Int) -> Unit,
    onBack: () -> Unit,
): Modifier {
    val density = LocalDensity.current
    val widthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }.coerceAtLeast(1f)
    val edgePx = with(density) { 32.dp.toPx() }
    val flickVelocityPx = with(density) { 650.dp.toPx() }
    val slop = LocalViewConfiguration.current.touchSlop
    val latestProgress by rememberUpdatedState(onProgress)
    val latestBack by rememberUpdatedState(onBack)
    val latestCompleteToTwo by rememberUpdatedState(completeToTwo)
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    val recovery = remember { PredictiveBackRecovery() }
    val active = enabled && predictive
    LaunchedEffect(active) {
        if (!active) {
            recovery.generation++
            recovery.job?.cancelAndJoin()
            return@LaunchedEffect
        }
        recovery.generation++
        recovery.job?.cancelAndJoin()
        progress.snapTo(0f)
        latestProgress(0f, 0)
    }
    return pointerInput(active, widthPx, edgePx, slop) {
        if (!active) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.position.x > edgePx) return@awaitEachGesture
            val pointer = awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                if (dx > slop && dx > abs(dy) * 1.4f && overSlop >= 0f) change.consume()
            } ?: return@awaitEachGesture
            recovery.generation++
            recovery.job?.cancel()
            val gestureGeneration = recovery.generation
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            tracker.addPosition(pointer.uptimeMillis, pointer.position)
            var dragProgress = ((pointer.position.x - down.position.x) / (widthPx * 0.5f)).coerceIn(0f, 1f)
            latestProgress(dragProgress, 0)
            var released = false
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == pointer.id } ?: break
                tracker.addPosition(change.uptimeMillis, change.position)
                val p = ((change.position.x - down.position.x) / (widthPx * 0.5f)).coerceIn(0f, 1f)
                dragProgress = p
                latestProgress(p, 0)
                if (!change.pressed) { released = true; change.consume(); break }
            }
            val vx = tracker.calculateVelocity().x
            val releaseProgressVelocity = (vx / (widthPx * 0.5f)).takeIf { it.isFinite() }?.coerceIn(-4f, 4f) ?: 0f
            val committed = released && (dragProgress >= 0.24f || (vx >= flickVelocityPx && dragProgress >= 0.08f))
            if (committed) {
                if (latestCompleteToTwo) {
                    // Smoothly finish sliding off-screen continuously from dragProgress -> 1f, then unmount cleanly.
                    recovery.job = scope.launch {
                        if (gestureGeneration != recovery.generation || !active) return@launch
                        progress.snapTo(dragProgress)
                        progress.animateTo(
                            1f,
                            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Motion.OVERLAY_OUT_STIFFNESS),
                            initialVelocity = releaseProgressVelocity,
                        ) {
                            if (gestureGeneration == recovery.generation && active) latestProgress(value.coerceIn(0f, 1f), 0)
                        }
                        if (gestureGeneration == recovery.generation && active) latestBack()
                    }
                } else if (gestureGeneration == recovery.generation && active) {
                    latestBack()
                }
            } else {
                recovery.job = scope.launch {
                    if (gestureGeneration != recovery.generation || !active) return@launch
                    progress.snapTo(dragProgress)
                    progress.animateTo(
                        0f,
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Motion.OVERLAY_IN_STIFFNESS),
                    ) {
                        if (gestureGeneration == recovery.generation && active) latestProgress(value.coerceIn(0f, 1f), 0)
                    }
                    if (gestureGeneration == recovery.generation && active) latestProgress(0f, 0)
                }
            }
        }
    }
}
