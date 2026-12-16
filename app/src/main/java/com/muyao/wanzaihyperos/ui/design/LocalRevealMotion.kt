package com.muyao.wanzaihyperos.ui.design

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

internal fun revealGestureProgress(start: Float, first: Float, event: Float): Float {
    val p = if (start.isFinite()) start.coerceIn(0f, 1f) else 1f
    val anchor = if (first.isFinite()) first.coerceIn(0f, 1f) else 0f
    val value = if (event.isFinite()) event.coerceIn(0f, 1f) else anchor
    return if (value >= anchor) {
        if (anchor == 1f) p else p * (1f - (value - anchor) / (1f - anchor))
    } else p + (1f - p) * (anchor - value) / anchor
}

private class RevealOwner {
    var job: Job? = null
    var generation = 0
    var dragging = false
    var alive = true
    var releaseVelocity: Float? = null
}

/** One presentation value owns local entry, back preview, cancellation and final dismissal. */
@Composable
internal fun rememberLocalReveal(
    expanded: Boolean,
    enabled: Boolean,
    predictive: Boolean,
    onClose: () -> Unit,
    onClosed: suspend () -> Unit,
    progress: Animatable<Float, AnimationVector1D> = remember { Animatable(0f) },
    allowMotion: Boolean = true,
    completeOnInitialClose: Boolean = false,
    onGestureStart: (Int) -> Unit = {},
    openSpec: androidx.compose.animation.core.AnimationSpec<Float>? = null,
    closeSpec: androidx.compose.animation.core.AnimationSpec<Float>? = null,
): Animatable<Float, AnimationVector1D> {
    val motion = rememberMotion()
    var hasOpened by remember { mutableStateOf(expanded) }
    val owner = remember { RevealOwner() }
    val scope = rememberCoroutineScope()
    val latestExpanded by rememberUpdatedState(expanded)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestClose by rememberUpdatedState(onClose)
    val latestClosed by rememberUpdatedState(onClosed)
    val latestGestureStart by rememberUpdatedState(onGestureStart)
    val latestMove by rememberUpdatedState(motion.canMove)
    val systemEnabled = MotionPrefs.systemAnimationsEnabled
    val latestSystemEnabled by rememberUpdatedState(systemEnabled)
    val latestCompleteOnInitialClose by rememberUpdatedState(completeOnInitialClose)
    val latestAllowMotion by rememberUpdatedState(allowMotion)
    val latestHasOpened by rememberUpdatedState(hasOpened)

    suspend fun settle(open: Boolean, velocity: Float, token: Int) {
        if (!owner.alive || token != owner.generation) return
        val target = if (open) 1f else 0f
        val programmaticSpec = if (open) openSpec else closeSpec
        when {
            !latestSystemEnabled -> progress.snapTo(target)
            !latestMove || !latestAllowMotion -> progress.animateTo(target, tween(Motion.FAST_MS))
            velocity == 0f && programmaticSpec != null -> progress.animateTo(target, programmaticSpec)
            else -> progress.animateTo(target, spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = if (open) Motion.OVERLAY_IN_STIFFNESS else Motion.OVERLAY_OUT_STIFFNESS,
            ), initialVelocity = velocity.takeIf { it.isFinite() }?.coerceIn(-8f, 8f) ?: 0f)
        }
        currentCoroutineContext().ensureActive()
        if (owner.alive && token == owner.generation && !open && !latestExpanded &&
            (latestHasOpened || latestCompleteOnInitialClose)) latestClosed()
    }

    DisposableEffect(owner) {
        onDispose { owner.alive = false; owner.generation++; owner.job?.cancel() }
    }
    LaunchedEffect(expanded, motion.canMove, systemEnabled, enabled, predictive) {
        if (expanded) hasOpened = true
        if (owner.dragging && expanded && enabled && predictive && motion.canMove && allowMotion) return@LaunchedEffect
        owner.dragging = false
        val velocity = owner.releaseVelocity ?: progress.velocity
        owner.releaseVelocity = null
        val old = owner.job
        val token = ++owner.generation
        old?.cancel()
        owner.job = scope.launch { old?.join(); settle(expanded, velocity, token) }
    }
    val tracking = predictive && motion.canMove && allowMotion
    BackHandler(enabled = enabled && !tracking) {
        if (latestExpanded) { latestGestureStart(0); latestClose() }
    }
    PredictiveBackHandler(enabled = enabled && tracking) { events ->
        if (!latestExpanded) {
            events.collect { }
            return@PredictiveBackHandler
        }
        val old = owner.job
        val token = ++owner.generation
        owner.dragging = true
        var velocity = progress.velocity
        old?.cancel()
        val start = progress.value
        var first: Float? = null
        var previous = start
        var previousTime: Long? = null
        try {
            old?.join()
            events.collect { event ->
                if (owner.alive && token == owner.generation && latestExpanded && latestEnabled) {
                    val anchor = first ?: event.progress.also {
                        first = it
                        latestGestureStart(event.swipeEdge)
                    }
                    val value = revealGestureProgress(start, anchor, event.progress)
                    val now = SystemClock.uptimeMillis()
                    previousTime?.let { if (now > it) velocity = predictiveBackInitialVelocity(value, previous, now - it) }
                    previous = value
                    previousTime = now
                    progress.snapTo(value)
                }
            }
            if (owner.alive && token == owner.generation) {
                owner.dragging = false
                if (latestExpanded && latestEnabled) {
                    owner.releaseVelocity = velocity
                    if (first == null) latestGestureStart(0)
                    latestClose()
                } else if (latestExpanded) {
                    owner.job = scope.launch { settle(true, velocity, token) }
                }
            }
        } catch (cancelled: CancellationException) {
            if (owner.alive && token == owner.generation) {
                owner.dragging = false
                if (latestExpanded) owner.job = scope.launch { settle(true, velocity, token) }
            }
            throw cancelled
        }
    }
    return progress
}
