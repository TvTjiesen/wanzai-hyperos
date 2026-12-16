package com.muyao.wanzaihyperos.ui.design.motion

import androidx.compose.runtime.BroadcastFrameClock
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionSceneControllerTest {
    @Test fun `gesture owns current presentation and reduced motion snaps to endpoint`() = runBlocking {
        val scene = MotionSceneController(0.35f)
        scene.beginGesture()
        assertEquals(MotionScenePhase.Dragging, scene.phase)
        scene.dragTo(0.72f)
        assertEquals(0.72f, scene.progress, 0.0001f)
        assertEquals(0.72f, scene.targetProgress, 0.0001f)
        scene.settleTo(target = 0f, releaseVelocity = -2f, motionEnabled = false)
        assertEquals(0f, scene.progress, 0.0001f)
        assertEquals(0f, scene.targetProgress, 0.0001f)
        assertEquals(MotionScenePhase.Idle, scene.phase)
    }

    @Test fun `cancel during gesture settles to the requested semantic state`() = runBlocking {
        val scene = MotionSceneController(1f)
        scene.beginGesture()
        scene.dragTo(0.4f)
        scene.cancelGesture(returnTo = 1f, motionEnabled = false)
        assertEquals(1f, scene.progress, 0.0001f)
        assertEquals(MotionScenePhase.Idle, scene.phase)
    }

    @Test fun `retarget preserves the presented value and inherits spring velocity`() = runBlocking {
        withTimeout(3_000) {
            val scene = MotionSceneController()
            val clock = BroadcastFrameClock()
            val opening = launch(clock, start = CoroutineStart.UNDISPATCHED) { scene.settleTo(1f) }
            clock.sendFrame(1_000_000)
            yield()
            clock.sendFrame(41_000_000)
            yield()
            val before = scene.progress
            assertTrue(before in 0.05f..0.8f)
            assertTrue(scene.velocity > 0f)

            val closing = launch(clock, start = CoroutineStart.UNDISPATCHED) { scene.settleTo(0f) }
            opening.join()
            assertTrue(opening.isCancelled)
            assertEquals(before, scene.progress, 0.001f)
            clock.sendFrame(42_000_000)
            yield()
            clock.sendFrame(46_000_000)
            yield()
            assertTrue("The retargeted spring must conserve its incoming direction initially", scene.progress > before)
            clock.sendFrame(1_046_000_000)
            closing.join()
            assertEquals(0f, scene.progress, 0.001f)
            assertEquals(MotionScenePhase.Idle, scene.phase)
        }
    }

    @Test fun `invalid progress is clamped or retains current presentation`() = runBlocking {
        val scene = MotionSceneController(Float.POSITIVE_INFINITY)
        assertEquals(0f, scene.progress, 0.0001f)
        scene.beginGesture()
        scene.dragTo(Float.NaN)
        assertEquals(0f, scene.progress, 0.0001f)
        scene.dragTo(2f)
        assertEquals(1f, scene.progress, 0.0001f)
        scene.settleTo(Float.NaN, motionEnabled = false)
        assertEquals(1f, scene.progress, 0.0001f)
        assertTrue(scene.progress in 0f..1f)
        assertFalse(scene.phase == MotionScenePhase.Dragging)
    }
}
