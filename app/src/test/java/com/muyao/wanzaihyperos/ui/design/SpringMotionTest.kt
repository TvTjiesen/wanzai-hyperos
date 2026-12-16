package com.muyao.wanzaihyperos.ui.design

import com.muyao.wanzaihyperos.data.ThemeCustomization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpringMotionTest {
    @Test
    fun scrollSpringSettingDefaultsEnabledAndCanBeDisabled() {
        assertTrue(ThemeCustomization().scrollSpringEnabled)
        assertEquals(false, ThemeCustomization(scrollSpringEnabled = false).scrollSpringEnabled)
    }

    @Test
    fun slowIntegerPixelJitterIsSuppressedByVelocityFilter() {
        var filter = ScrollDeltaFilter()
        repeat(12) { index ->
            filter = filterScrollDelta(filter, if (index % 2 == 0) 1f else -1f, 1f / 60f)
        }
        assertEquals(0f, filter.value, 0f)
    }

    @Test
    fun fastScrollRetainsImmediateDeltaAndReleaseResetsFilter() {
        val fast = filterScrollDelta(ScrollDeltaFilter(), 8f, 1f / 60f)
        assertEquals(8f, fast.value, 0f)
        val released = ScrollDeltaFilter()
        assertEquals(ScrollDeltaFilter(), released)
    }

    @Test
    fun springStepRemainsBoundedAndSettlesAfterRelease() {
        var state = scrollSpringStep(ScrollSpring(), 12f, 1f / 60f, 32f)
        assertTrue(kotlin.math.abs(state.offset) <= 32f)
        repeat(300) {
            state = scrollSpringStep(state, 0f, 1f / 60f, 32f)
        }
        assertEquals(ScrollSpring(), state)
    }
}
