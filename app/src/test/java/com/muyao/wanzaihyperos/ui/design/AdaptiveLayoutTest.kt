package com.muyao.wanzaihyperos.ui.design

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {
    @Test fun allFormFactorsAndRightHandRail() {
        val phone = computeWanzaiWindowLayout(393.dp, 852.dp)
        assertEquals(WanzaiFormFactor.COMPACT, phone.formFactor)
        assertEquals(NavigationPlacement.FLOATING_BOTTOM, phone.navigation)

        val outerFold = computeWanzaiWindowLayout(425.dp, 622.dp)
        assertEquals(WanzaiFormFactor.PASSPORT, outerFold.formFactor)
        assertEquals(NavigationPlacement.FLOATING_BOTTOM, outerFold.navigation)

        val narrowFold = computeWanzaiWindowLayout(393.dp, 852.dp, DpRect(190.dp, 0.dp, 202.dp, 852.dp), true)
        assertEquals(NavigationPlacement.FLOATING_BOTTOM, narrowFold.navigation)

        val shortLandscape = computeWanzaiWindowLayout(844.dp, 390.dp)
        assertEquals(NavigationPlacement.FLOATING_BOTTOM, shortLandscape.navigation)
        assertFalse(shortLandscape.isCompactRail)

        val flatPortraitInner = computeWanzaiWindowLayout(608.dp, 860.dp, DpRect(0.dp, 425.dp, 608.dp, 435.dp), false, false)
        assertEquals(WanzaiFormFactor.FOLD_INNER, flatPortraitInner.formFactor)
        assertEquals(NavigationPlacement.FLOATING_END, flatPortraitInner.navigation)
        assertEquals(PaneArrangement.SINGLE, flatPortraitInner.arrangement)

        val landscapeInner = computeWanzaiWindowLayout(860.dp, 608.dp, DpRect(425.dp, 0.dp, 435.dp, 608.dp), true, false)
        assertEquals(WanzaiFormFactor.FOLD_INNER, landscapeInner.formFactor)
        assertEquals(NavigationPlacement.FLOATING_END, landscapeInner.navigation)
        assertEquals(PaneArrangement.SIDE_BY_SIDE, landscapeInner.arrangement)

        val tablet = computeWanzaiWindowLayout(1280.dp, 800.dp)
        assertEquals(WanzaiFormFactor.TABLET, tablet.formFactor)
        assertEquals(NavigationPlacement.FLOATING_END, tablet.navigation)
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
        assertEquals(IntRect(352, 0, 368, 800), reserved)
        assertTrue(layout.primaryPanePx.right <= 352 || layout.primaryPanePx.left >= 368)
        layout.secondaryPanePx?.let { assertTrue(it.right <= 352 || it.left >= 368) }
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
