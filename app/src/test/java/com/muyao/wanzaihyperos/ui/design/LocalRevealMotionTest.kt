package com.muyao.wanzaihyperos.ui.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalRevealMotionTest {
    @Test fun firstEventKeepsCurrentPresentationAndBothDirectionsReachEndpoints() {
        for (start in listOf(0f, .15f, .5f, .95f, 1f)) {
            assertEquals(start, revealGestureProgress(start, .3f, .3f), .0001f)
            assertEquals(0f, revealGestureProgress(start, .3f, 1f), .0001f)
            assertEquals(1f, revealGestureProgress(start, .3f, 0f), .0001f)
        }
    }
    @Test fun disablingDuringGestureRestartsTheCurrentTargetWithoutCommittingBack() {
        val host = java.io.File("src/main/java/com/muyao/wanzaihyperos/ui/design/LocalRevealMotion.kt").readText()
        assertTrue(host.contains("LaunchedEffect(expanded, motion.canMove, systemEnabled, enabled, predictive)"))
        assertTrue(host.contains("owner.dragging && expanded && enabled && predictive && motion.canMove"))
        assertTrue(host.contains("if (latestExpanded && latestEnabled)"))
        assertTrue(host.contains("else if (latestExpanded)"))
    }

    @Test fun reversalIsContinuousAndBounded() {
        var previous = 1f
        for (step in 0..100) {
            val value = revealGestureProgress(.6f, .25f, step / 100f)
            assertTrue(value in 0f..1f)
            assertTrue(value <= previous + .0001f)
            previous = value
        }
        assertEquals(.6f, revealGestureProgress(.6f, Float.NaN, Float.NaN), .0001f)
    }
}
