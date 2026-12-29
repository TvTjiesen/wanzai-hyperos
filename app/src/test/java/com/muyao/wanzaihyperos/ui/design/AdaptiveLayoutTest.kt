package com.muyao.wanzaihyperos.ui.design

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {
    @Test fun compactUsesSinglePaneDefaults() {
        val layout = computeWanzaiWindowLayout(599.dp, 800.dp)
        assertEquals(WanzaiFormFactor.COMPACT, layout.formFactor)
        assertFalse(layout.useNavigationRail)
    }

    @Test fun xiaomiFoldInnerScreenUsesFoldDuoMetrics() {
        val hinge = DpRect(410.dp, 0.dp, 430.dp, 800.dp)
        val layout = computeWanzaiWindowLayout(720.dp, 800.dp, hinge, true)
        assertEquals(WanzaiFormFactor.FOLD_DUO, layout.formFactor)
        assertEquals(520.dp, layout.dockMaxWidthDp)
        assertEquals(20.dp, layout.paneGapDp)
        assertTrue(layout.isSeparatingHinge)
    }

    @Test fun tabletUsesNavigationRail() {
        val layout = computeWanzaiWindowLayout(840.dp, 900.dp)
        assertEquals(WanzaiFormFactor.TABLET, layout.formFactor)
        assertTrue(layout.useNavigationRail)
    }
}
