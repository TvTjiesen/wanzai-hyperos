package com.muyao.wanzaihyperos.ui.design.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs

/** Lifecycle of one visual scene. Different scenes own separate controllers. */
enum class MotionScenePhase {
    Idle,
    Dragging,
    Settling,
}

/** One owner for one scene's presentation progress, target and interruption lifecycle. */
@Stable
class MotionSceneController(initialProgress: Float = 0f) {
    private fun initial(value: Float): Float = if (value.isFinite()) value.coerceIn(0f, 1f) else 0f

    private val animation = Animatable(initial(initialProgress), visibilityThreshold = 0.001f)
    val progress: Float get() = animation.value
    val velocity: Float get() = animation.velocity

    var targetProgress by mutableFloatStateOf(initial(initialProgress))
        private set

    var phase by mutableStateOf(MotionScenePhase.Idle)
        private set

    private var generation = 0L

    /** Interrupt any settle and transfer ownership to the current input gesture. */
    suspend fun beginGesture() {
        generation++
        animation.stop()
        targetProgress = animation.value
        phase = MotionScenePhase.Dragging
    }

    /** Track a normalized gesture value. */
    suspend fun dragTo(value: Float) {
        if (phase != MotionScenePhase.Dragging) return
        val next = normalized(value)
        targetProgress = next
        animation.snapTo(next)
    }

    /** Settle from the currently presented value; reduced motion snaps to the semantic target. */
    suspend fun settleTo(
        target: Float,
        releaseVelocity: Float = animation.velocity,
        motionEnabled: Boolean = true,
        stiffness: Float = MotionSceneDefaults.STIFFNESS,
        dampingRatio: Float = Spring.DampingRatioNoBouncy,
    ) {
        val token = ++generation
        val destination = normalized(target)
        targetProgress = destination
        phase = MotionScenePhase.Settling
        if (!motionEnabled) {
            animation.snapTo(destination)
            if (token == generation) phase = MotionScenePhase.Idle
            return
        }

        try {
            animation.animateTo(
                targetValue = destination,
                animationSpec = spring(
                    dampingRatio = dampingRatio,
                    stiffness = stiffness.coerceAtLeast(1f),
                    visibilityThreshold = 0.001f,
                ),
                initialVelocity = releaseVelocity.takeIf(Float::isFinite)?.coerceIn(-8f, 8f) ?: 0f,
            )
        } finally {
            if (token == generation && abs(animation.value - destination) <= 0.001f) {
                phase = MotionScenePhase.Idle
            }
        }
    }

    /** Cancel a gesture and return to its semantic state. */
    suspend fun cancelGesture(
        returnTo: Float,
        motionEnabled: Boolean = true,
        releaseVelocity: Float = 0f,
    ) {
        if (phase != MotionScenePhase.Dragging) return
        settleTo(returnTo, releaseVelocity, motionEnabled)
    }

    private fun normalized(value: Float): Float =
        if (value.isFinite()) value.coerceIn(0f, 1f) else animation.value.coerceIn(0f, 1f)
}

internal object MotionSceneDefaults {
    const val STIFFNESS = 520f
}
