// SPDX-License-Identifier: Apache-2.0 | Original work by TvTjiesen (https://github.com/TvTjiesen/wanzai-hyperos) — retain attribution on reuse.
package com.muyao.wanzaihyperos.ui.main

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionNavigationReducerTest {

    @Test
    fun `tapping already settled tab while idle is idempotent`() {
        val initial = SectionNavigationState(settled = MainSection.Home)
        val t = reduceSectionNavigation(
            initial,
            SectionNavigationEvent.Request(MainSection.Home, NavigationOrigin.BAR),
        )
        assertEquals(initial, t.state)
        assertNull(t.startProgrammatic)
        assertNull(t.committedChange)
    }

    @Test
    fun `rapid consecutive taps follow latest-wins and ignore stale completions`() {
        var state = SectionNavigationState(settled = MainSection.Home)

        val t1 = reduceSectionNavigation(
            state,
            SectionNavigationEvent.Request(MainSection.Settings, NavigationOrigin.RAIL),
        )
        state = t1.state
        val req1 = requireNotNull(t1.startProgrammatic)
        assertEquals(MainSection.Settings, state.selected)
        assertEquals(MainSection.Home, state.settled)

        val t2 = reduceSectionNavigation(
            state,
            SectionNavigationEvent.Request(MainSection.Notify, NavigationOrigin.RAIL),
        )
        state = t2.state
        val req2 = requireNotNull(t2.startProgrammatic)
        assertEquals(MainSection.Notify, state.selected)
        assertTrue(req2.id > req1.id)

        // Late cancellation or completion of req1 must be ignored
        val staleCancel = reduceSectionNavigation(
            state,
            SectionNavigationEvent.ProgrammaticCancelled(req1.id),
        )
        assertEquals(state, staleCancel.state)
        assertNotNull(staleCancel.state.pending)

        val staleSettle = reduceSectionNavigation(
            state,
            SectionNavigationEvent.ProgrammaticSettled(req1.id, MainSection.Settings),
        )
        assertEquals(state, staleSettle.state)
        assertEquals(MainSection.Home, staleSettle.state.settled)

        // Only req2 commits
        val finalSettle = reduceSectionNavigation(
            state,
            SectionNavigationEvent.ProgrammaticSettled(req2.id, MainSection.Notify),
        )
        assertEquals(MainSection.Notify, finalSettle.state.settled)
        assertEquals(MainSection.Notify, finalSettle.state.selected)
        assertNull(finalSettle.state.pending)
        assertEquals(NavigationPhase.IDLE, finalSettle.state.phase)
        assertEquals(MainSection.Notify, finalSettle.committedChange)
    }

    @Test
    fun `user gesture takeover cancels programmatic request and commits landed page`() {
        var state = SectionNavigationState(settled = MainSection.Home)
        state = reduceSectionNavigation(
            state,
            SectionNavigationEvent.Request(MainSection.Settings, NavigationOrigin.BAR),
        ).state
        val reqId = requireNotNull(state.pending).id

        state = reduceSectionNavigation(state, SectionNavigationEvent.GestureStarted).state
        assertEquals(NavigationPhase.DRAGGING, state.phase)
        assertNull(state.pending)

        // Stale programmatic settle is ignored during drag
        assertEquals(
            state,
            reduceSectionNavigation(
                state,
                SectionNavigationEvent.ProgrammaticSettled(reqId, MainSection.Settings),
            ).state,
        )

        // User cancels swipe back to Home -> no committedChange
        val cancelSwipe = reduceSectionNavigation(
            state,
            SectionNavigationEvent.GestureSettled(MainSection.Home),
        )
        assertEquals(MainSection.Home, cancelSwipe.state.settled)
        assertNull(cancelSwipe.committedChange)
        assertEquals(NavigationPhase.IDLE, cancelSwipe.state.phase)
    }

    @Test
    fun `geometry change preserves pending target during programmatic transition and resets drag`() {
        var state = SectionNavigationState(settled = MainSection.Home)
        state = reduceSectionNavigation(
            state,
            SectionNavigationEvent.Request(MainSection.Timetable, NavigationOrigin.EXTERNAL),
        ).state
        val geoProg = reduceSectionNavigation(state, SectionNavigationEvent.GeometryChanged)
        assertEquals(MainSection.Timetable, geoProg.state.selected)
        assertNotNull(geoProg.startProgrammatic)

        val dragging = reduceSectionNavigation(
            SectionNavigationState(settled = MainSection.Notify),
            SectionNavigationEvent.GestureStarted,
        ).state
        val geoDrag = reduceSectionNavigation(dragging, SectionNavigationEvent.GeometryChanged)
        assertEquals(NavigationPhase.IDLE, geoDrag.state.phase)
        assertEquals(MainSection.Notify, geoDrag.state.settled)
        assertNull(geoDrag.committedChange)
    }

    @Test
    fun `shell chrome policy only freezes on blocking overlays and gives chrome solely to settled page`() {
        assertFalse(
            ShellChromePolicy.hasBlockingOverlay(
                secondaryStackNotEmpty = true,
                embedSecondaryInDetailPane = true,
                navDepth = 0,
                navTransitionRunning = false,
            ),
        )
        assertTrue(
            ShellChromePolicy.hasBlockingOverlay(
                secondaryStackNotEmpty = true,
                embedSecondaryInDetailPane = false,
                navDepth = 0,
                navTransitionRunning = false,
            ),
        )

        val nav = SectionNavigationState(
            settled = MainSection.Home,
            pending = TabRequest(1L, MainSection.Settings, NavigationOrigin.RAIL),
            phase = NavigationPhase.PROGRAMMATIC,
            generation = 1L,
        )
        val homePres = ShellChromePolicy.pagePresentation(
            section = MainSection.Home,
            navigation = nav,
            isPagerScrolling = true,
            overlaysVisible = false,
            returnFrameReady = false,
            currentPagerPage = 1,
            pagerOffsetFraction = 0.2f,
        )
        val settingsPres = ShellChromePolicy.pagePresentation(
            section = MainSection.Settings,
            navigation = nav,
            isPagerScrolling = true,
            overlaysVisible = false,
            returnFrameReady = false,
            currentPagerPage = 1,
            pagerOffsetFraction = 0.2f,
        )
        assertTrue(homePres.ownsChrome)
        assertFalse(homePres.active)
        assertFalse(settingsPres.ownsChrome)
        assertFalse(settingsPres.active)
    }
}
