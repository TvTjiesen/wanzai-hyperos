package com.muyao.wanzaihyperos.ui.design

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {
    @Test fun allFormFactors() {
        assertEquals(WanzaiFormFactor.COMPACT, computeWanzaiWindowLayout(393.dp, 852.dp).formFactor)
        assertEquals(WanzaiFormFactor.PASSPORT, computeWanzaiWindowLayout(412.dp, 604.dp).formFactor)
        assertEquals(WanzaiFormFactor.PASSPORT, computeWanzaiWindowLayout(520.dp, 534.dp).formFactor)
        assertEquals(WanzaiFormFactor.FOLD_INNER, computeWanzaiWindowLayout(720.dp, 800.dp, DpRect(350.dp, 0.dp, 370.dp, 800.dp), true).formFactor)
        assertEquals(WanzaiFormFactor.FOLD_INNER, computeWanzaiWindowLayout(848.dp, 600.dp, DpRect(410.dp, 0.dp, 430.dp, 600.dp), true).formFactor)
        assertEquals(WanzaiFormFactor.TABLET, computeWanzaiWindowLayout(1280.dp, 800.dp).formFactor)
    }

    @Test fun offCenterCreaseIsReserved() {
        val layout = computeWanzaiWindowLayout(720.dp, 800.dp, DpRect(410.dp, 0.dp, 430.dp, 800.dp), true)
        val reserved = layout.reservedRegionsPx.first()
        assertTrue(layout.primaryPanePx.right <= reserved.left || layout.primaryPanePx.left >= reserved.right)
        assertTrue(layout.secondaryPanePx!!.right <= reserved.left || layout.secondaryPanePx.left >= reserved.right)
    }

    @Test fun zeroWidthCreaseExpandsToTwentyFourDpBand() {
        val layout = computeWanzaiWindowLayout(720.dp, 800.dp, DpRect(360.dp, 0.dp, 360.dp, 800.dp), true)
        val reserved = layout.reservedRegionsPx.first()
        assertEquals(IntRect(348, 0, 372, 800), reserved)
        assertTrue(layout.primaryPanePx.right <= 348 || layout.primaryPanePx.left >= 372)
        layout.secondaryPanePx?.let { assertTrue(it.right <= 348 || it.left >= 372) }
    }

    @Test fun tabletopFoldStacksPanes() {
        val layout = computeWanzaiWindowLayout(800.dp, 720.dp, DpRect(0.dp, 350.dp, 800.dp, 370.dp), true, true)
        assertEquals(WindowPosture.TABLETOP, layout.posture)
        assertEquals(PaneArrangement.STACKED, layout.arrangement)
        val reserved = layout.reservedRegionsPx.first()
        assertTrue(layout.primaryPanePx.bottom <= reserved.top || layout.primaryPanePx.top >= reserved.bottom)
        assertTrue(layout.secondaryPanePx!!.bottom <= reserved.top || layout.secondaryPanePx.top >= reserved.bottom)
    }

    @Test fun contentInsetsFollowNavigationMode() {
        val rail = computeWanzaiContentInsets(computeWanzaiWindowLayout(1280.dp, 800.dp), 56.dp)
        val compact = computeWanzaiContentInsets(computeWanzaiWindowLayout(393.dp, 852.dp), 56.dp)
        assertFalse(rail.useBottomNavigation)
        assertTrue(compact.useBottomNavigation)
    }
}
