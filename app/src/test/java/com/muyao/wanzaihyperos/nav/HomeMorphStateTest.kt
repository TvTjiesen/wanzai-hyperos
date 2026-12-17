package com.muyao.wanzaihyperos.nav

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeMorphStateTest {
    @Test fun `only a valid prepared source is consumed for one route`() {
        val state = HomeMorphState()
        val origin = HomeRouteOrigin(
            bounds = Rect(10f, 20f, 110f, 80f),
            viewport = Rect(0f, 0f, 400f, 800f),
            isValid = { true },
        )
        val capture: () -> HomeRouteOrigin? = { origin }
        state.register("todos", capture)

        state.prepare("todos")
        state.open("Route.TodoBoard")
        assertSame(origin, state.origin)
        assertEquals("Route.TodoBoard", state.target)

        state.open("Route.TodoBoard")
        assertNull("a second open must not reuse the previous click geometry", state.origin)
        assertNull(state.target)
    }

    @Test fun `invalid or missing source falls back without arming transition`() {
        val state = HomeMorphState()
        val invalid = HomeRouteOrigin(
            bounds = Rect(10f, 20f, 110f, 80f),
            viewport = Rect(0f, 0f, 400f, 800f),
            isValid = { false },
        )
        state.register("rollcall", { invalid })

        state.prepare("rollcall")
        state.open("Route.Rollcall")
        assertNull(state.origin)
        assertNull(state.target)

        state.prepare("missing-source")
        state.open("Route.Szty")
        assertNull(state.origin)
        assertNull(state.target)
    }

    @Test fun `armed press cannot be consumed by unrelated route without explicit open`() {
        val state = HomeMorphState()
        val origin = HomeRouteOrigin(Rect(10f, 20f, 110f, 80f), Rect(0f, 0f, 400f, 800f)) { true }
        state.register("quick-appearance") { origin }

        state.armPress("quick-appearance")
        assertNull(state.resolveFor(Route.Szty))
        assertNull(state.origin)
        assertNull(state.target)

        state.open("Route.Szty")
        assertSame(origin, state.origin)
        assertEquals("Route.Szty", state.target)
    }

    @Test fun `rollcall action uses button bounds while ball flight retains independent ball source`() {
        val state = HomeMorphState()
        val hero = HomeRouteOrigin(Rect(10f, 20f, 310f, 220f), Rect(0f, 0f, 400f, 800f)) { true }
        val button = HomeRouteOrigin(Rect(190f, 170f, 290f, 205f), Rect(0f, 0f, 400f, 800f)) { true }
        val ball = HomeRouteOrigin(Rect(24f, 90f, 120f, 186f), Rect(0f, 0f, 400f, 800f)) { true }
        state.register("focus", { hero })
        state.register("focus-rollcall", { button })
        state.register("home-ball", { ball })

        state.armPress("focus-rollcall")
        assertEquals(button.bounds, state.peekArmedBounds("focus-rollcall"))
        state.open("Route.Rollcall")

        assertSame(button, state.origin)
        assertSame(ball, state.ballOrigin)
        assertTrue(state.ballFlightInProgress)
        assertEquals("Route.Rollcall", state.target)
    }

    @Test fun `settled releases captured source and route`() {
        val state = HomeMorphState()
        val capture: () -> HomeRouteOrigin? = {
            HomeRouteOrigin(Rect(10f, 20f, 110f, 80f), Rect(0f, 0f, 400f, 800f)) { true }
        }
        state.register("todos", capture)
        state.prepare("todos")
        state.open("Route.TodoBoard")
        state.settled()

        assertNull(state.origin)
        assertNull(state.target)
        assertTrue(state.origin == null)
    }
}
