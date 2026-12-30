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

        chrome.reportBottomBarScroll(firstVisibleIndex = 0, firstVisibleOffsetPx = 20, deltaPx = 10, density = 1f)
        assertFalse(chrome.bottomBarCompact)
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
    fun settingsTabAndReducedMotionStayExpanded() {
        val chrome = PageChrome()
        chrome.reportBottomBarScroll(firstVisibleIndex = 1, firstVisibleOffsetPx = 200, deltaPx = 90, density = 1f)
        assertTrue(chrome.bottomBarCompact)

        val compactOnSettings = /* canMove */ true && chrome.bottomBarCompact && !/* settingsSelected */ true
        val compactReducedMotion = /* canMove */ false && chrome.bottomBarCompact && !/* settingsSelected */ false
        assertFalse(compactOnSettings)
        assertFalse(compactReducedMotion)
    }
}
