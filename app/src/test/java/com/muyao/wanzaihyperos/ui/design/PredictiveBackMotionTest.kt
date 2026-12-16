package com.muyao.wanzaihyperos.ui.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PredictiveBackMotionTest {
    @Test
    fun `new swipe rebases continuously within normalized range`() {
        assertEquals(0.35f, predictiveBackGestureProgress(0.35f, 0.2f, 0.2f), 0.0001f)
        assertEquals(0.75f, predictiveBackGestureProgress(0.35f, 0.2f, 0.6f), 0.0001f)
        assertEquals(0.15f, predictiveBackGestureProgress(0.35f, 0.2f, 0f), 0.0001f)
        assertEquals(1f, predictiveBackGestureProgress(0.35f, 0.2f, 1f), 0f)
        assertEquals(0.35f, predictiveBackGestureProgress(0.35f, 1f, 1f), 0.0001f)
    }

    @Test
    fun `system owner cancels stale recovery and clears callback on mode changes and dispose`() {
        val source = File("src/main/java/com/muyao/wanzaihyperos/ui/design/PredictiveBack.kt").readText()
        val globalOwner = source.substringAfter("fun GlobalPredictiveBack(").substringBefore("@Composable\nfun Modifier.predictiveBackTransform")
        assertTrue(globalOwner.contains("LaunchedEffect(enabled, tracking)"))
        assertTrue(globalOwner.contains("recovery.job?.cancelAndJoin()"))
        assertTrue(globalOwner.contains("latestProgress(0f, 0)"))
        assertTrue(globalOwner.contains("DisposableEffect(enabled, tracking, recovery)"))
        assertTrue(globalOwner.contains("recovery.disposed = true"))
        assertTrue(globalOwner.contains("initialVelocity = releaseVelocity"))
        assertFalse(globalOwner.contains("event.timeMillis"))
    }

    @Test
    fun `transform clears translation and fades when movement is disabled`() {
        val source = File("src/main/java/com/muyao/wanzaihyperos/ui/design/PredictiveBack.kt").readText()
        val transform = source.substringAfter("fun Modifier.predictiveBackTransform(progress: () -> Float")
            .substringBefore("@Composable\nfun Modifier.predictiveBackEdgeGesture")
        assertTrue(transform.contains("translationX = 0f"))
        assertTrue(transform.contains("alpha = 1f - raw"))
    }

    @Test
    fun `release velocity uses sampled progress delta and is bounded`() {
        assertEquals(1f, predictiveBackInitialVelocity(0.4f, 0.3f, 100), 0.0001f)
        assertEquals(4f, predictiveBackInitialVelocity(1f, 0f, 1), 0f)
        assertEquals(0f, predictiveBackInitialVelocity(0.4f, 0.3f, 0), 0f)
        assertEquals(-2f, predictiveBackInitialVelocity(0.2f, 0.4f, 100), 0.0001f)
    }

    @Test
    fun `system owner retains progress on commit and guards cancel recovery`() {
        val source = File("src/main/java/com/muyao/wanzaihyperos/ui/design/PredictiveBack.kt").readText()
        assertTrue(source.contains("initialVelocity = releaseVelocity"))
        assertTrue(source.contains("LaunchedEffect(enabled, tracking)"))
        assertTrue(source.contains("recovery.job?.cancelAndJoin()"))
        assertTrue(source.contains("generation == recovery.generation"))
        val globalOwner = source.substringAfter("fun GlobalPredictiveBack(").substringBefore("@Composable\nfun Modifier.predictiveBackTransform")
        assertTrue(globalOwner.contains("latestBack()"))
        assertTrue(globalOwner.contains("if (isCurrent())"))
        val appearance = File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt").readText()
        assertTrue(appearance.contains("currentCoroutineContext().ensureActive()"))
        assertTrue(!appearance.contains("finally {\n                closePage()"))
    }

    @Test
    fun `system local handler is sole overlay animation owner`() {
        val root = File("src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt").readText()
        val periods = root.substringAfter("if (ShellSecondaryPage.Periods in secondaryStack) {").substringBefore("if (ShellSecondaryPage.Reminders in secondaryStack) {")
        val reminders = root.substringAfter("if (ShellSecondaryPage.Reminders in secondaryStack) {").substringBefore("/** The content")
        val appearanceOverlay = root.substringAfter("if (ShellSecondaryPage.Appearance in secondaryStack) {").substringBefore("if (ShellSecondaryPage.Periods in secondaryStack) {")
        assertTrue(appearanceOverlay.contains("SettingsMotionPage("))
        assertTrue(periods.contains("SettingsMotionPage("))
        assertTrue(reminders.contains("SettingsMotionPage("))
        assertTrue(File("src/main/java/com/muyao/wanzaihyperos/ui/main/SettingsMotionPage.kt").readText().contains("rememberLocalReveal(") ||
            File("src/main/java/com/muyao/wanzaihyperos/ui/main/SettingsMotionPage.kt").readText().contains("rememberSecondaryScene("))
        assertTrue(File("src/main/java/com/muyao/wanzaihyperos/ui/main/SecondaryScene.kt").readText().contains("rememberLocalReveal("))
        assertTrue(!root.contains("periodsGestureExit"))
        assertTrue(!root.contains("remindersGestureExit"))
        assertTrue(!periods.contains("predictiveBackEdgeGesture("))
        assertTrue(!reminders.contains("predictiveBackEdgeGesture("))

        val appearance = File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt").readText()
        assertTrue(appearance.contains("onBackBlockedChange("))
        assertTrue(!appearance.contains(".themeSwipeDismiss("))
    }
}
