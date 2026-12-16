package com.muyao.wanzaihyperos.nav

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

class CardMorphPresentationTest {
    private val card = Rect(30f, 80f, 200f, 180f)
    private val page = Rect(0f, 0f, 400f, 800f)

    @Test fun lostSourceOnReturnFadesAtLastActualWindowBounds() {
        val motion = CardMorphPresentation()
        val shown = motion.frame(card, page, 26f, .4f, true)
        assertEquals(shown, motion.frame(card, page, 26f, .4f, false))
        val half = motion.frame(card, page, 26f, .2f, false)
        assertEquals(shown.boundsInWindow, half.boundsInWindow)
        assertEquals(shown.radius, half.radius, 0f)
        assertEquals(.5f, half.alpha, .0001f)
        assertEquals(0f, motion.frame(card, page, 26f, 0f, false).alpha, 0f)
    }

    @Test fun lostSourceCanContinueOpeningAndReverseWithoutEndpointJump() {
        val motion = CardMorphPresentation()
        val shown = motion.frame(card, page, 26f, .4f, true)
        motion.frame(card, page, 26f, .4f, false)
        val half = motion.frame(card, page, 26f, .7f, false)
        assertEquals(CardMorphFrame(page, 0f), motion.frame(card, page, 26f, 1f, false))
        assertEquals(half, motion.frame(card, page, 26f, .7f, false))
        assertEquals(shown, motion.frame(card, page, 26f, .4f, false))
    }

    @Test fun lostSourceAfterSettlingDoesNotShrinkTowardStaleCard() {
        val motion = CardMorphPresentation()
        motion.frame(card, page, 26f, 1f, true)
        assertEquals(CardMorphFrame(page, 0f), motion.frame(card, page, 26f, 1f, false))
        assertEquals(CardMorphFrame(page, 0f, .5f), motion.frame(card, page, 26f, .5f, false))
    }
}
