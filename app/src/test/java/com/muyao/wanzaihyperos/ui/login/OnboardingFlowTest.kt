package com.muyao.wanzaihyperos.ui.login

import com.muyao.wanzaihyperos.data.DeviceCapability
import com.muyao.wanzaihyperos.data.RenderTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure state & contract tests for the 5-step onboarding flow. */
class OnboardingFlowTest {

    @Test
    fun `five steps progress strictly within bounds`() {
        assertEquals(5, OnboardingFlowRules.TOTAL_STEPS)
        assertEquals(5, OnboardingFlowRules.STEP_TITLES.size)
        assertEquals(0, OnboardingFlowRules.prevStep(0))
        assertEquals(1, OnboardingFlowRules.nextStep(0))
        assertEquals(4, OnboardingFlowRules.nextStep(4))
        assertEquals(3, OnboardingFlowRules.prevStep(4))
    }

    @Test
    fun `legal step blocks advance until accepted unless in replay mode`() {
        assertFalse(OnboardingFlowRules.canAdvance(OnboardingFlowRules.STEP_LEGAL, legalAccepted = false, replayMode = false))
        assertTrue(OnboardingFlowRules.canAdvance(OnboardingFlowRules.STEP_LEGAL, legalAccepted = true, replayMode = false))
        assertTrue(OnboardingFlowRules.canAdvance(OnboardingFlowRules.STEP_LEGAL, legalAccepted = false, replayMode = true))
    }

    @Test
    fun `szty coexistence warning explicitly states session kickout and safe skip`() {
        val warning = OnboardingFlowRules.SZTY_COEXISTENCE_WARNING
        assertTrue(warning.contains("数智体育"))
        assertTrue(warning.contains("顶掉"))
        assertTrue(warning.contains("无法共存"))
        assertTrue(warning.contains("跳过"))
    }

    @Test
    fun `all five campus account targets are exposed for onboarding hub`() {
        assertEquals(
            setOf(
                OnboardingAccountTarget.UNIFIED_CAS,
                OnboardingAccountTarget.TRONCLASS,
                OnboardingAccountTarget.JW,
                OnboardingAccountTarget.CJH52,
                OnboardingAccountTarget.SZTY,
            ),
            OnboardingAccountTarget.entries.toSet(),
        )
    }

    @Test
    fun `hardware recommendation for 8E+ selects highest liquid glass tier`() {
        val report = DeviceCapability.evaluate("Xiaomi", "18 Pro", "17", 37, 16_000, "SM8950", "", "")
        assertTrue(report.isFlagship8EliteOrAbove)
        assertEquals(RenderTier.HIGH, report.recommendedTier)
        assertEquals("liquid", report.recommendedGlassMode)
        assertEquals("max", report.recommendedGlassQuality)
    }

    @Test
    fun `onboarding glass mode pills and intensity slider stay bidirectionally synced`() {
        assertEquals("max", onboardingQualityForMode("liquid"))
        assertEquals("low", onboardingQualityForMode("frost"))
        assertEquals("off", onboardingQualityForMode("off"))

        assertEquals("off", onboardingModeForQuality("off"))
        assertEquals("frost", onboardingModeForQuality("low"))
        assertEquals("liquid", onboardingModeForQuality("default"))
        assertEquals("liquid", onboardingModeForQuality("high"))
        assertEquals("liquid", onboardingModeForQuality("xhigh"))
        assertEquals("liquid", onboardingModeForQuality("max"))
    }
}
