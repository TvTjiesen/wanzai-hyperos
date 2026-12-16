package com.muyao.wanzaihyperos.ui.design.ai

import com.muyao.wanzaihyperos.data.ListMeta
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.schedule.SlotSource
import com.muyao.wanzaihyperos.net.HzcuException
import org.junit.Assert.*
import org.junit.Test

class HomeHeroFeedbackTest {
    private fun observation(reading: Boolean = false, failed: Boolean = false, unknown: Boolean = false,
        waiting: Boolean = false, update: Long = 10L) =
        HomeBallObservation(reading, failed, unknown, waiting, listOf(update, 10L, 10L))

    private class Session {
        var snapshot = HomeBallSnapshot()
        var feedback = HomeFeedbackState()
        fun observe(next: HomeBallObservation, active: Boolean = true): HomeFeedbackState {
            snapshot = snapshot.observe(next)
            feedback = feedback.observe(next, snapshot.resultRevision, snapshot.errorRevision, active)
            return feedback
        }
    }

    @Test fun existingRevisionsOnMountAndReentryNeverReplay() {
        val initial = HomeFeedbackState().observe(observation(), 9, 4, true)
        assertNull(initial.successRevision)
        assertEquals(AiBallResponse.None, initial.response)
        val hidden = initial.observe(observation(reading = true), 9, 4, false)
        val returned = hidden.observe(observation(update = 20), 10, 4, true)
        assertNull(returned.successRevision)
        assertEquals(AiBallResponse.None, returned.response)
        assertNull(HomeFeedbackState().observe(observation(), 10, 4, true).successRevision)
        val failedMount = HomeFeedbackState().observe(observation(failed = true), 10, 5, true)
        assertEquals(AiBallResponse.None, failedMount.response)
    }

    @Test fun confirmationRequiresAnObservedReadAndNewSuccessfulTimestamp() {
        val session = Session()
        session.observe(observation())
        session.observe(observation(update = 11))
        assertNull(session.feedback.successRevision)
        session.observe(observation(reading = true, update = 11))
        assertNull(session.observe(observation(update = 11)).successRevision)
        assertEquals(0L, session.snapshot.resultRevision)
        session.observe(observation(reading = true, update = 11))
        assertEquals(1L, session.observe(observation(update = 12)).successRevision)
        assertEquals(AiBallResponse.Success, session.feedback.response)
        assertEquals(1L, session.feedback.ticket)
    }

    @Test fun failuresWaitingAndUnknownNeverCelebrateEvenWhenAnotherSourceUpdates() {
        for (terminal in listOf(observation(failed = true, update = 20), observation(waiting = true, update = 20),
                observation(unknown = true, update = 20))) {
            val session = Session()
            session.observe(observation())
            session.observe(observation(reading = true))
            assertNull(session.observe(terminal).successRevision)
            assertEquals(0L, session.snapshot.resultRevision)
            assertNull(session.observe(observation(update = 20)).successRevision)
        }
    }

    @Test fun waitingTakesPriorityOverConcurrentReadingAndErrors() {
        assertEquals(AiBallWorkPhase.Waiting, observation(reading = true, failed = true, waiting = true).phase)
        val session = Session()
        session.observe(observation(reading = true))
        val result = session.observe(observation(waiting = true, failed = true, update = 20))
        assertEquals(AiBallResponse.None, result.response)
        assertNull(result.successRevision)
    }

    @Test fun confirmationClearsOnceAndANewerAttemptInterruptsItsTimer() {
        val session = Session()
        session.observe(observation(reading = true))
        val first = session.observe(observation(update = 20)).successRevision!!
        session.feedback = session.feedback.expire(first)
        assertNull(session.observe(observation(update = 20)).successRevision)
        assertEquals(1L, session.feedback.ticket)
        session.observe(observation(reading = true, update = 20))
        assertEquals(AiBallResponse.None, session.feedback.response)
        assertNull(session.feedback.successRevision)
        val second = session.observe(observation(update = 30)).successRevision!!
        assertNotEquals(first, second)
        assertEquals(second, session.feedback.expire(first).successRevision)
        assertNull(session.feedback.expire(second).successRevision)
    }

    @Test fun repeatedFailureKeepsFactsButPulsesOncePerErrorRevision() {
        val session = Session()
        session.observe(observation())
        session.observe(observation(reading = true))
        assertEquals(AiBallResponse.Error, session.observe(observation(failed = true)).response)
        val ticket = session.feedback.ticket
        repeat(5) { assertEquals(ticket, session.observe(observation(failed = true)).ticket) }
        session.observe(observation(reading = true, failed = true))
        assertEquals(AiBallResponse.None, session.feedback.response)
        assertEquals(ticket + 1L, session.observe(observation(failed = true)).ticket)
    }

    @Test fun sourceTruthKeepsUnknownDistinctFromConfirmedEmptyAndIgnoresTronClassCourseFailure() {
        fun facts(jw: ListState<*>, requests: Int = 0) =
            HomeBallFacts.observe(SlotSource.JIAOWU, jw, ListState.Empty(), ListState.Empty(),
                HomeTaskFacts.Empty, HomeTaskFacts.Empty, false, requests, false)
        val failed = ListState.Failed(HzcuException.Transport("synthetic-offline"))
        assertTrue(facts(failed).failed)
        assertTrue(facts(ListState.FirstLoad).unknown)
        assertFalse(facts(ListState.Empty()).unknown)
        val failedWithoutSelectedSource = HomeBallFacts.observe(SlotSource.NONE, ListState.Failed(HzcuException.Transport("offline")),
            ListState.Empty(), ListState.Empty(), HomeTaskFacts.Empty, HomeTaskFacts.Empty, false, 0, false)
        assertTrue("唯一课表源教务失败时必须报告失败", failedWithoutSelectedSource.failed)
        val firstLoadWithoutSelectedSource = HomeBallFacts.observe(SlotSource.NONE, ListState.FirstLoad,
            ListState.Empty(), ListState.Empty(), HomeTaskFacts.Empty, HomeTaskFacts.Empty, false, 0, false)
        assertFalse("教务尚未加载且没有选中课表源时不能报告失败", firstLoadWithoutSelectedSource.failed)
        assertTrue("教务尚未加载且没有选中课表源时必须保持未知", firstLoadWithoutSelectedSource.unknown)
        assertTrue(facts(ListState.FirstLoad, 1).reading)
    }

    @Test fun sourceTextNamesOnlyKnownReadersAndPreservesFailureWithoutInventingCache() {
        val reading = HomeFeedbackSource.of("待办", ListState.Empty(ListMeta(refreshing = true)))
        val unknown = HomeFeedbackSource.of("签到", ListState.FirstLoad)
        assertEquals("正在更新待办…", HomeFeedbackSource.readingTitle(listOf(reading, unknown)))
        assertEquals("正在更新首页数据…", HomeFeedbackSource.readingTitle(listOf(unknown)))
        val error = HzcuException.Transport("synthetic-offline")
        val firstLoadFailure = HomeFeedbackSource.of("教务", ListState.Failed(error))
        val cachedFailure = HomeFeedbackSource.of("教务", ListState.Content(listOf("old"), ListMeta(lastRefreshError = error)))
        assertEquals("教务：${error.userText}", firstLoadFailure.failureDetail)
        assertEquals(firstLoadFailure.failureDetail, cachedFailure.failureDetail)
        assertFalse(firstLoadFailure.failureDetail!!.contains("已有内容"))
        assertNull(firstLoadFailure.detailUnlessReported("教务那份没取到：${error.userText}"))
        assertNotNull(firstLoadFailure.detailUnlessReported("学在城院那份没取到：${error.userText}"))
        assertTrue(HomeFeedbackSource.of("签到", ListState.SessionExpired).failureDetail!!.contains("登录已失效"))
    }

    @Test fun motionRetiresOnDisabledReducedMotionAndInvalidDensity() {
        for ((enabled, canMove) in listOf(false to true, true to false, false to false)) {
            assertEquals(HomeHeroMotion.Zero, HomeHeroMotion.fromPx(12f, 8f, 1f, 2f, enabled, canMove))
        }
        for (density in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY, Float.MAX_VALUE)) {
            assertEquals(HomeHeroMotion.Zero, HomeHeroMotion.fromPx(12f, 8f, 1f, density, true, true))
        }
        assertEquals(HomeHeroMotion.Zero, HomeHeroMotion.fromPx(0f, 0f, 0f, 1f, true, true))
    }

    @Test fun motionUsesPixelsOnceWithFiniteBoundedContraParallaxAndUpwardContact() {
        val unit = HomeHeroMotion.fromPx(12f, 0f, 1f, 1f, true, true)
        val triple = HomeHeroMotion.fromPx(36f, 0f, 1f, 3f, true, true)
        assertEquals(unit.cardXPx * 3f, triple.cardXPx, .0001f)
        assertEquals(unit.liftPx * 3f, triple.liftPx, .0001f)
        assertTrue(unit.liftPx < 0f)
        assertEquals(-unit.cardXPx, unit.dateXPx, 0f)
        for (x in listOf(-1000f, 1000f, Float.NaN, Float.POSITIVE_INFINITY, Float.MAX_VALUE)) {
            val motion = HomeHeroMotion.fromPx(x, x, x, 2f, true, true)
            assertTrue(motion.xPx.isFinite() && motion.yPx.isFinite())
            assertTrue(kotlin.math.hypot(motion.xPx, motion.yPx) <= 24.001f)
            for (value in listOf(motion.cardXPx, motion.cardYPx, motion.dateXPx, motion.dateYPx)) {
                assertTrue(value.isFinite() && kotlin.math.abs(value) <= 2f)
            }
        }
    }
}
