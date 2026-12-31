package com.muyao.wanzaihyperos.ui.design

import androidx.compose.foundation.lazy.LazyListItemInfo
import org.junit.Assert.*
import org.junit.Test

class ScrollMotionTest {
    private class Item(override val key: Any, override var offset: Int) : LazyListItemInfo {
        override val index = 0
        override val size = 100
    }

    @Test fun `shared item keeps motion continuous when first item leaves`() {
        val delta = VisibleScrollDelta()
        delta.update(listOf(Item("a", -90), Item("b", 100)))
        assertEquals(30f, delta.update(listOf(Item("b", 70), Item("c", 200))), .001f)
    }

    @Test fun `reverse scroll reverses lag without resetting it`() {
        val delta = VisibleScrollDelta()
        delta.update(listOf(Item("b", 70)))
        assertEquals(-25f, delta.update(listOf(Item("b", 95))), .001f)
        assertTrue(scrollMotionLag(8f, -60f, 18f) < 0f)
    }

    @Test fun `new page or unrelated items cannot produce entrance movement`() {
        val delta = VisibleScrollDelta()
        assertEquals(0f, delta.update(listOf(Item("a", 100))), 0f)
        assertEquals(0f, delta.update(listOf(Item("z", 0))), 0f)
        assertEquals(0f, delta.update(emptyList()), 0f)
        assertEquals(0f, delta.update(listOf(Item("z", 50))), 0f)
        assertEquals(0f, scrollMotionLag(0f, 0f, 18f), 0f)
    }

    @Test fun `frame spring preserves momentum and settles after scrolling`() {
        var state = scrollSpringStep(ScrollSpring(), 40f, 1f / 60f, 32f)
        assertTrue(state.offset > 18f)
        val moving = state.offset
        state = scrollSpringStep(state, 0f, 1f / 60f, 32f)
        assertTrue(state.offset < moving)
        repeat(300) { state = scrollSpringStep(state, 0f, 1f / 60f, 32f) }
        assertEquals(0f, state.offset, .05f)
    }

    @Test fun `displacement is bounded in both directions`() {
        assertEquals(18f, scrollMotionLag(0f, 10000f, 18f), 0f)
        assertEquals(-18f, scrollMotionLag(0f, -10000f, 18f), 0f)
    }

    @Test fun `delta uses the previous offsets even if Compose reuses and mutates the visible list`() {
        val delta = VisibleScrollDelta()
        val item = Item("a", 0)
        val window = listOf(item)
        delta.update(window)
        item.offset = -20
        assertEquals(20f, delta.update(window), .001f)
        item.offset = -5
        assertEquals(-15f, delta.update(window), .001f)
    }

    @Test fun `delta follows a shared item after the first two items leave`() {
        val delta = VisibleScrollDelta()
        delta.update(listOf(Item("a", -90), Item("b", 100), Item("c", 200), Item("d", 300)))
        assertEquals(130f, delta.update(listOf(Item("c", 70), Item("d", 170), Item("e", 270))), .001f)
        assertEquals(-130f, delta.update(listOf(Item("a", -90), Item("b", 100), Item("c", 200), Item("d", 300))), .001f)
    }
}
