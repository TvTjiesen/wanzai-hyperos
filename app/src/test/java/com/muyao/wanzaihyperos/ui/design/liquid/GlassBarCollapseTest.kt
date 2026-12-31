package com.muyao.wanzaihyperos.ui.design.liquid

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassBarCollapseTest {
    @Test
    fun scrollDownPastThresholdCollapsesAndScrollUpOrNearTopExpands() {
        val chrome = PageChrome()
        chrome.reportBottomBarScroll(firstVisibleIndex = 1, firstVisibleOffsetPx = 0, deltaPx = 73, density = 1f)
        assertTrue(chrome.bottomBarCompact)

        chrome.reportBottomBarScroll(firstVisibleIndex = 1, firstVisibleOffsetPx = 120, deltaPx = -17, density = 1f)
        assertFalse(chrome.bottomBarCompact)

        chrome.reportBottomBarScroll(firstVisibleIndex = 1, firstVisibleOffsetPx = 120, deltaPx = 80, density = 1f)
        assertTrue(chrome.bottomBarCompact)

        chrome.reportBottomBarScroll(firstVisibleIndex = 0, firstVisibleOffsetPx = 20, deltaPx = -10, density = 1f)
        assertFalse(chrome.bottomBarCompact)
    }

    @Test
    fun smoothIncrementalScrollFromTopPastThresholdCollapsesOnceLeavingTopZone() {
        val chrome = PageChrome()
        // Smoothly scroll from 0dp to 80dp in 10dp steps:
        // Must remain expanded inside the 48dp top zone, and collapse once accumulated > 72dp beyond top zone.
        for (step in 1..4) {
            chrome.reportBottomBarScroll(firstVisibleIndex = 0, firstVisibleOffsetPx = step * 10, deltaPx = 10, density = 1f)
            assertFalse("Must stay expanded within top 48dp (offset=${step * 10})", chrome.bottomBarCompact)
        }
        for (step in 5..8) {
            chrome.reportBottomBarScroll(firstVisibleIndex = 0, firstVisibleOffsetPx = step * 10, deltaPx = 10, density = 1f)
        }
        assertTrue("Smooth 0->80dp downward scroll should collapse bottom bar", chrome.bottomBarCompact)
    }

    @Test
    fun expandBottomBarResetsCompactState() {
        val chrome = PageChrome()
        chrome.reportBottomBarScroll(firstVisibleIndex = 1, firstVisibleOffsetPx = 200, deltaPx = 90, density = 1f)
        assertTrue(chrome.bottomBarCompact)

        chrome.expandBottomBar()
        assertFalse(chrome.bottomBarCompact)
    }

    @Test
    fun productionShouldCompactHelperRespectsSettingsRailAndReducedMotion() {
        assertTrue(
            shouldCompactBottomBar(
                useNavigationRail = false,
                canMove = true,
                bottomBarCompact = true,
                isSettingsSelected = false,
            ),
        )
        assertFalse(
            shouldCompactBottomBar(
                useNavigationRail = false,
                canMove = true,
                bottomBarCompact = true,
                isSettingsSelected = true,
            ),
        )
        assertFalse(
            shouldCompactBottomBar(
                useNavigationRail = false,
                canMove = false,
                bottomBarCompact = true,
                isSettingsSelected = false,
            ),
        )
        assertFalse(
            shouldCompactBottomBar(
                useNavigationRail = true,
                canMove = true,
                bottomBarCompact = true,
                isSettingsSelected = false,
            ),
        )
    }
}
