package com.muyao.wanzaihyperos.ui.home

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect as AndroidRect
import android.os.Build
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.muyao.wanzaihyperos.data.AppearanceSettings
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.dev.UiRepairLabActivity
import com.muyao.wanzaihyperos.ui.AppThemeMode
import com.muyao.wanzaihyperos.ui.WanzaiTheme
import com.muyao.wanzaihyperos.ui.design.*
import com.muyao.wanzaihyperos.ui.design.motion.MotionSceneController
import com.muyao.wanzaihyperos.ui.design.motion.MotionScenePhase
import com.muyao.wanzaihyperos.ui.design.liquid.LocalPageActive
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.render.rememberBackdropLuminance
import io.github.neoruaa.glasmio.glass.render.sampleBackdropLuminance
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Collections
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

/** Real devices supported. All fixtures are synthetic; no screenshot or assertion prints account content. */
@RunWith(AndroidJUnit4::class)
class UiRepairDeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation get() = instrumentation.uiAutomation
    private fun main(block: () -> Unit) = instrumentation.runOnMainSync(block)
    private fun eventually(message: String, timeout: Long = 12_000, predicate: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + timeout
        while (SystemClock.uptimeMillis() < deadline) {
            if (predicate()) return
            SystemClock.sleep(25)
        }
        fail(message)
    }
    private fun eventuallyWithTelemetry(
        message: String,
        events: List<HomeLayoutDragTelemetryEvent>,
        diagnostic: () -> String = { "" },
        timeout: Long = 12_000,
        predicate: () -> Boolean,
    ) {
        val deadline = SystemClock.uptimeMillis() + timeout
        while (SystemClock.uptimeMillis() < deadline) {
            if (predicate()) return
            SystemClock.sleep(25)
        }
        fail("$message; ${diagnostic()}; dragEvents=${events.joinToString()}")
    }
    private fun launch(screen: String): UiRepairLabActivity {
        check(Application.getProcessName() == UiRepairAndroidJUnitRunner.LAB_PROCESS) {
            "Use the dedicated UI repair instrumentation runner; production process is forbidden"
        }
        val activity = launchUiRepair(screen)
        try {
            eventually("Offline lab did not finish isolated graph creation", 20_000) { activity.ready }
            return activity
        } catch (failure: Throwable) {
            finish(activity)
            throw failure
        }
    }
    private fun nodes(node: AccessibilityNodeInfo?): List<AccessibilityNodeInfo> {
        if (node == null) return emptyList()
        node.refresh()
        return listOf(node) + (0 until node.childCount).flatMap { nodes(node.getChild(it)) }
    }
    private fun find(label: String): AccessibilityNodeInfo? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            automation.clearCache()
        }
        val root = automation.rootInActiveWindow
        root?.refresh()
        return nodes(root)
            .firstOrNull { it.isVisibleToUser && (it.text?.toString() == label || it.contentDescription?.toString() == label) }
    }
    private fun await(label: String): AccessibilityNodeInfo {
        var found: AccessibilityNodeInfo? = null
        eventually("Missing synthetic UI control: $label") {
            found = find(label)
            found != null
        }
        return checkNotNull(found)
    }
    private fun countLabel(label: String): Int = nodes(automation.rootInActiveWindow).count {
        it.text?.toString() == label || it.contentDescription?.toString() == label
    }
    private fun bounds(node: AccessibilityNodeInfo): AndroidRect = AndroidRect().also { node.getBoundsInScreen(it) }
    private fun touch(action: Int, x: Float, y: Float, start: Long) {
        val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x, y, 0)
        try { event.source = InputDevice.SOURCE_TOUCHSCREEN; assertTrue("Touch injection rejected", automation.injectInputEvent(event, true)) }
        finally { event.recycle() }
    }
    private fun tap(label: String) {
        var node: AccessibilityNodeInfo? = await(label)
        while (node != null && !node.isClickable) node = node.parent
        assertTrue("Control has no enabled click action: $label", node?.isEnabled == true &&
            node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
        automation.waitForIdle(100, 2_000)
    }
    private fun <T> readMain(block: () -> T): T {
        val value = AtomicReference<T>()
        main { value.set(block()) }
        return value.get()
    }
    private fun gfxinfo(): String = instrumentation.uiAutomation.executeShellCommand(
        "dumpsys gfxinfo ${UiRepairAndroidJUnitRunner.LAB_PROCESS} framestats",
    ).use { descriptor ->
        android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText() }
    }

    private fun newFrameDurationsMs(before: String, after: String): List<Double> {
        fun rows(raw: String): Map<String, Double> {
            val lines = raw.lineSequence().toList()
            val header = lines.firstOrNull { it.startsWith("Flags,") && it.contains("IntendedVsync") }
                ?.split(',') ?: return emptyMap()
            val flagsIndex = header.indexOf("Flags")
            val intendedIndex = header.indexOf("IntendedVsync")
            val completedIndex = header.indexOf("FrameCompleted")
            if (minOf(flagsIndex, intendedIndex, completedIndex) < 0) return emptyMap()
            return lines.asSequence().filter { it.firstOrNull()?.isDigit() == true }.mapNotNull { line ->
                val cols = line.split(',')
                if (maxOf(flagsIndex, intendedIndex, completedIndex) >= cols.size) return@mapNotNull null
                val flags = cols[flagsIndex].toIntOrNull() ?: return@mapNotNull null
                val start = cols[intendedIndex].toLongOrNull() ?: return@mapNotNull null
                val end = cols[completedIndex].toLongOrNull() ?: return@mapNotNull null
                if (flags != 0 || start <= 0L || end < start || end >= Long.MAX_VALUE) return@mapNotNull null
                start.toString() to ((end - start) / 1_000_000.0)
            }.toMap()
        }
        val oldRows = rows(before)
        return rows(after).filterKeys { it !in oldRows }.values.sorted()
    }

    private fun percentileMs(sortedValues: List<Double>, percentile: Double): Double {
        require(sortedValues.isNotEmpty() && percentile in 0.0..1.0)
        val index = (sortedValues.size - 1) * percentile
        val lower = index.toInt()
        val upper = minOf(lower + 1, sortedValues.lastIndex)
        return sortedValues[lower] + (sortedValues[upper] - sortedValues[lower]) * (index - lower)
    }

    private fun finish(activity: UiRepairLabActivity) {
        main { activity.finish() }
        eventually("Isolated lab activity must close") { activity.isDestroyed }
    }


    @Test fun actualEditorHidesRestoresDragsCancelsAndCommitsOnlyOnDone() {
        var activity: UiRepairLabActivity? = null
        val telemetry = Collections.synchronizedList(mutableListOf<HomeLayoutDragTelemetryEvent>())
        HomeLayoutDragTelemetry.listener = { event ->
            if (event.phase == "layout") {
                if (event.id == "hero" || event.id == "quick-actions") {
                    synchronized(telemetry) {
                        telemetry.removeAll { it.phase == "layout" && it.id == event.id }
                        telemetry.add(event)
                    }
                }
            } else {
                telemetry.add(event)
            }
        }
        try {
            repeat(2) { attempt ->
                val current = launch("editor")
                activity = current
                val baseline = readMain {
                    UiPrefs.appearanceSnapshot().copy(
                        homeOrder = listOf("hero", "quick-actions", "todos", "rollcall", "szty", "timeline"),
                        hiddenHomeSections = emptySet(),
                    ).also { UiPrefs.applyAppearance(it) }
                    UiPrefs.appearanceSnapshot()
                }
                await("排序手柄，日期与此刻")
                tap("隐藏日期与此刻")
                await("恢复日期与此刻")
                assertEquals("Hiding must remain a local draft", baseline, readMain { UiPrefs.appearanceSnapshot() })
                tap("恢复日期与此刻")
                await("隐藏日期与此刻")
                tap("隐藏日期与此刻")
                await("恢复日期与此刻")
                automation.waitForIdle(250, 2_000)
                SystemClock.sleep(350)
                val handle = bounds(await("排序手柄，快捷入口"))
                val target = bounds(await("排序手柄，日期与此刻"))
                val destinationY = target.exactCenterY()
                val start = SystemClock.uptimeMillis()
                touch(MotionEvent.ACTION_DOWN, handle.exactCenterX(), handle.exactCenterY(), start)
                SystemClock.sleep(ViewConfiguration.getLongPressTimeout().toLong() + 180)
                if (attempt == 0) {
                    for (step in 1..18) {
                        val y = handle.exactCenterY() + (destinationY - handle.exactCenterY()) * step / 18f
                        touch(MotionEvent.ACTION_MOVE, handle.exactCenterX(), y, start)
                        SystemClock.sleep(24)
                    }
                } else {
                    val touchSlop = readMain { ViewConfiguration.get(current).scaledTouchSlop }
                    assertTrue("Fast first move must exceed scrolling touch slop", abs(destinationY - handle.exactCenterY()) > touchSlop * 2)
                    touch(MotionEvent.ACTION_MOVE, handle.exactCenterX(), destinationY, start)
                    SystemClock.sleep(100)
                }
                touch(MotionEvent.ACTION_UP, handle.exactCenterX(), destinationY, start)
                eventuallyWithTelemetry(
                    "Quick actions must move above the hidden date block",
                    telemetry,
                    diagnostic = {
                        val first = runCatching { bounds(await("排序手柄，快捷入口")) }.getOrNull()
                        val second = runCatching { bounds(await("排序手柄，日期与此刻")) }.getOrNull()
                        "draftOrder=${readMain { UiPrefs.appearanceSnapshot().homeOrder }} " +
                            "quickBounds=$first dateBounds=$second"
                    },
                ) {
                    val first = bounds(await("排序手柄，快捷入口"))
                    val second = bounds(await("排序手柄，日期与此刻"))
                    first.top < second.top
                }
                assertEquals("Drag must not save before Done", baseline, readMain { UiPrefs.appearanceSnapshot() })
                if (attempt == 0) {
                    tap("返回")
                } else {
                    tap("完成")
                }
                eventually("Editor close action was ignored") { readMain { current.editorClosed } }
                val saved = readMain { UiPrefs.appearanceSnapshot() }
                if (attempt == 0) assertEquals("Cancel must discard visibility and order", baseline, saved)
                else {
                    assertEquals("Done must save the drag order", "quick-actions", saved.homeOrder.first())
                    assertTrue("Done must save the hidden date block", "hero" in saved.hiddenHomeSections)
                }
                finish(current)
                activity = null
            }
            assertTrue("Drag telemetry must record the drag start", telemetry.any { it.phase == "start" && it.id == "quick-actions" })
            assertTrue("Drag telemetry must record a target crossing", telemetry.any { it.phase == "target" && it.id == "quick-actions" && it.target == "hero" })
            val heroLayout = telemetry.lastOrNull { it.phase == "layout" && it.id == "hero" }
            val quickLayout = telemetry.lastOrNull { it.phase == "layout" && it.id == "quick-actions" }
            assertNotNull("Final hero layout must be observed", heroLayout)
            assertNotNull("Final quick-action layout must be observed", quickLayout)
            assertEquals("Final composition must place quick actions before hero", "quick-actions", quickLayout?.order?.first())
            assertTrue("Measured layout must place quick actions above hero",
                checkNotNull(quickLayout).boundsTop!! < checkNotNull(heroLayout).boundsTop!!)
        } finally {
            HomeLayoutDragTelemetry.listener = null
            activity?.let { if (!it.isDestroyed) finish(it) }
        }
    }

    private data class Frame(val time: Long, val width: Float, val height: Float)

    @Test fun actualBallTooltipReversesFromItsCurrentSpringPresentation() {
        val activity = launch("feedback")
        try {
            eventually("Production ball fixture was not positioned") {
                activity.ballBounds?.let { it.width() > 0 && it.height() > 0 } == true
            }
            val bounds = checkNotNull(activity.ballBounds)
            val x = bounds.exactCenterX()
            val y = bounds.exactCenterY()
            val start = SystemClock.uptimeMillis()
            touch(MotionEvent.ACTION_DOWN, x.toFloat(), y.toFloat(), start)
            eventually("Long press did not begin the status-tip spring") {
                activity.statusScene?.progress?.let { it > 0.05f && it < 0.95f } == true
            }
            val scene = checkNotNull(activity.statusScene)
            val beforeRelease = scene.progress
            touch(MotionEvent.ACTION_UP, x.toFloat(), y.toFloat(), start)
            eventually("Release did not retarget the tooltip to closed") {
                scene.targetProgress == 0f && scene.progress < beforeRelease
            }
            eventually("Reversed tooltip spring did not settle closed", 4_000) {
                scene.phase == MotionScenePhase.Idle && scene.progress <= 0.001f
            }
        } finally {
            finish(activity)
        }
    }

    @Test fun isolatedHomeHeroFixtureExposesBallDateAndFeedbackCardGeometry() {
        val activity = launch("feedback")
        try {
            eventually("Offline hero fixture geometry was not reported") {
                activity.ballBounds?.width()?.let { it > 0 } == true &&
                    activity.dateBounds?.width()?.let { it > 0 } == true &&
                    activity.cardBounds?.width()?.let { it > 0 } == true
            }
            val ball = checkNotNull(activity.ballBounds)
            val date = checkNotNull(activity.dateBounds)
            val card = checkNotNull(activity.cardBounds)
            assertTrue("Synthetic feedback card should sit to the ball's right", card.left > ball.centerX())
            assertTrue("Date title and feedback card should occupy the same viewport", date.left >= 0 && card.left < date.right)

            assertEquals(2.5, percentileMs(listOf(1.0, 2.0, 3.0, 4.0), .50), .000001)
            assertEquals(4.0, percentileMs(listOf(1.0, 2.0, 3.0, 4.0), 1.0), .000001)
            val baselineFrameStats = gfxinfo()
            val down = SystemClock.uptimeMillis()
            touch(MotionEvent.ACTION_DOWN, ball.exactCenterX().toFloat(), ball.exactCenterY().toFloat(), down)
            SystemClock.sleep(450L + 180)
            eventually("Long press did not enter the tooltip hold state") { activity.statusScene?.targetProgress == 1f }
            val touchSlop = readMain { ViewConfiguration.get(activity).scaledTouchSlop }
            touch(MotionEvent.ACTION_MOVE, ball.exactCenterX() + touchSlop * 3f, ball.exactCenterY(), down)
            eventually("AiBall must report non-zero HeroMotion after drag slop") {
                activity.heroMotionX != 0f || activity.heroMotionY != 0f || activity.heroContact != 0f
            }
            val peakMotion = Triple(activity.heroMotionX, activity.heroMotionY, activity.heroContact)
            assertTrue("Fixture must generate a visible HeroMotion channel", peakMotion.third > 0f || peakMotion.first != 0f || peakMotion.second != 0f)
            touch(MotionEvent.ACTION_UP, ball.exactCenterX() + touchSlop * 3f, ball.exactCenterY(), down)
            eventually("HeroMotion must return to neutral after release") {
                activity.statusScene?.progress?.let { it <= .001f } == true &&
                    activity.heroMotionX == 0f && activity.heroMotionY == 0f && activity.heroContact == 0f
            }
            val gestureFrameStats = gfxinfo()
            val durations = newFrameDurationsMs(baselineFrameStats, gestureFrameStats)
            assertTrue(
                "Hero gesture must produce new valid gfxinfo frames; " +
                    "before=${baselineFrameStats.takeLast(4000)}; after=${gestureFrameStats.takeLast(8000)}",
                durations.isNotEmpty(),
            )
            val frameReport = listOf(
                "ISOLATED_HERO_FRAMESTATS",
                "frames=${durations.size}",
                "p50_ms=${percentileMs(durations, .50)}",
                "p90_ms=${percentileMs(durations, .90)}",
                "p95_ms=${percentileMs(durations, .95)}",
                "p99_ms=${percentileMs(durations, .99)}",
                "max_ms=${durations.maxOrNull()}",
                "over_8_33ms=${durations.count { it > 8.33 }}",
                "over_16_67ms=${durations.count { it > 16.67 }}",
            ).joinToString(" ")
            InstrumentationRegistry.getInstrumentation().sendStatus(
                0,
                android.os.Bundle().apply { putString("stream", "$frameReport\\n") },
            )
            val released = checkNotNull(activity.cardBounds)
            assertTrue("Feedback card bounds should return to its baseline position", abs(released.top - card.top) <= 2 && abs(released.left - card.left) <= 2)
        } finally { finish(activity) }
    }

    @Test fun automaticStackAtLargeFontKeepsGlyphsInsideMaskAndBothAxesAnimateThroughInterruption() {
        val activity = launch("feedback")
        val notice = mutableStateOf<AppFeedback?>(null)
        val measured = AtomicReference(Rect.Zero)
        val ballBounds = AtomicReference(Rect.Zero)
        val reference = AtomicReference(Rect.Zero)
        val referenceBall = AtomicReference(Rect.Zero)
        val frames = Collections.synchronizedList(mutableListOf<Frame>())
        val pxDensity = AtomicReference(1f)
        try {
            main {
                activity.setContent {
                    CompositionLocalProvider(LocalMotionPreview provides MotionFlags(animationsEnabled = true), LocalPageActive provides true) {
                        WanzaiTheme(AppThemeMode.Light, appearance = AppearanceSettings(theme = "Light")) {
                            val density = LocalDensity.current
                            SideEffect { pxDensity.set(density.density) }
                            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.6f), LocalAppFeedback provides notice.value) {
                                Column(Modifier.fillMaxSize().safeDrawingPadding().background(Color.White).padding(24.dp), verticalArrangement = Arrangement.spacedBy(30.dp)) {
                                    Box(Modifier.width(240.dp)) {
                                        AiBallFeedbackRow(Modifier.onGloballyPositioned { measured.set(it.boundsInWindow()) }, ball = {
                                            Box(Modifier.size(72.dp).background(Color(0xFFB7D6F2)).onGloballyPositioned { ballBounds.set(it.boundsInWindow()) })
                                        })
                                    }
                                    // Same production toast without the outer row mask provides the glyph oracle.
                                    Column(Modifier.width(100.8.dp).background(Color.White).onGloballyPositioned { reference.set(it.boundsInWindow()) }) {
                                        Box(Modifier.size(72.dp).onGloballyPositioned { referenceBall.set(it.boundsInWindow()) })
                                        CompositionLocalProvider(LocalFeedbackInBall provides true) { InlineRefreshToast() }
                                    }
                                }
                                LaunchedEffect(Unit) {
                                    while (true) {
                                        withFrameNanos { time ->
                                            val rect = measured.get()
                                            frames.add(Frame(time, rect.width, rect.height))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            eventually("Feedback ball was not measured") { measured.get().height > 0f }
            val collapsed = measured.get()
            main { notice.value = AppFeedback("内容已更新") }
            eventually("Automatic stack must grow vertically at large font") { measured.get().height > collapsed.height + 20f * pxDensity.get() }
            SystemClock.sleep(700)
            val expanded = measured.get()
            val ball = ballBounds.get()
            assertTrue("Width-limited row must auto-stack instead of squeezing text beside ball", expanded.height > ball.height + 20f * pxDensity.get())
            assertTrue("Auto stack must obey its measured width limit", expanded.width <= 101.8f * pxDensity.get())
            val screenshot = checkNotNull(automation.takeScreenshot())
            try {
                val actualInk = inkPixels(screenshot, expanded.left, ball.bottom, expanded.width, expanded.height - ball.height)
                val oracle = reference.get()
                val expectedInk = inkPixels(screenshot, oracle.left, referenceBall.get().bottom, oracle.width, oracle.height - referenceBall.get().height)
                assertTrue("Synthetic reference toast must contain readable glyph pixels", expectedInk > 30)
                assertTrue(
                    "Rounded row mask must not cut off production toast glyphs: actual=$actualInk expected=$expectedInk " +
                        "actualBounds=$expanded ballBounds=$ball referenceBounds=$oracle referenceBall=${referenceBall.get()}",
                    actualInk >= expectedInk * .95f,
                )
            } finally { screenshot.recycle() }

            frames.clear()
            main { notice.value = null }
            SystemClock.sleep(70)
            main { notice.value = AppFeedback("内容已更新") }
            SystemClock.sleep(55)
            main { notice.value = null }
            SystemClock.sleep(900)
            val sample = synchronized(frames) { frames.toList() }.filter { it.width > 0f && it.height > 0f }
            assertTrue("Test must sample actual display frames", sample.size >= 12)
            val widthRange = expanded.width - collapsed.width
            val heightRange = expanded.height - collapsed.height
            assertTrue("Fixture must exercise width and height animation", widthRange > 10f && heightRange > 10f)
            assertTrue("Width must pass intermediate states on interruptible visibility", sample.any { it.width > collapsed.width + widthRange * .12f && it.width < expanded.width - widthRange * .12f })
            assertTrue("Height must pass intermediate states on automatic stacking", sample.any { it.height > collapsed.height + heightRange * .12f && it.height < expanded.height - heightRange * .12f })
            sample.zipWithNext().filter { (a, b) -> b.time - a.time < 50_000_000 }.forEach { (a, b) ->
                assertTrue("Interrupted width must not snap across its full range", abs(b.width - a.width) < widthRange * .8f)
                assertTrue("Interrupted stack height must not snap across its full range", abs(b.height - a.height) < heightRange * .8f)
            }
            assertEquals("Dismissal must return to original ball width", collapsed.width, measured.get().width, pxDensity.get() * 2f)
            assertEquals("Dismissal must return to original ball height", collapsed.height, measured.get().height, pxDensity.get() * 2f)
        } finally {
            finish(activity)
        }
    }

    @Test fun pageDeactivationClosesAndHidesStatusTooltip() {
        val activity = launch("feedback")
        try {
            eventually("Isolated ball bounds were not reported") { activity.ballBounds?.width()?.let { it > 0 } == true }
            val bounds = checkNotNull(activity.ballBounds)
            val start = SystemClock.uptimeMillis()
            touch(MotionEvent.ACTION_DOWN, bounds.exactCenterX().toFloat(), bounds.exactCenterY().toFloat(), start)
            main { activity.pageActive = false }
            eventually("Inactive page did not close its scene") {
                activity.statusScene?.let { it.targetProgress == 0f && it.progress == 0f && it.phase == MotionScenePhase.Idle } == true
            }
            touch(MotionEvent.ACTION_UP, bounds.exactCenterX().toFloat(), bounds.exactCenterY().toFloat(), start)
        } finally { finish(activity) }
    }

    @Test fun reducedMotionSnapsStatusTooltipToItsSemanticEndpoint() {
        val activity = launch("feedback")
        try {
            eventually("Isolated ball bounds were not reported") { activity.ballBounds?.width()?.let { it > 0 } == true }
            val bounds = checkNotNull(activity.ballBounds)
            main { activity.animationsEnabled = false }
            val start = SystemClock.uptimeMillis()
            touch(MotionEvent.ACTION_DOWN, bounds.exactCenterX().toFloat(), bounds.exactCenterY().toFloat(), start)
            eventually("Reduced-motion hold did not reach the semantic open endpoint") {
                activity.statusScene?.let { it.progress == 1f && it.targetProgress == 1f && it.phase == MotionScenePhase.Idle } == true
            }
            touch(MotionEvent.ACTION_UP, bounds.exactCenterX().toFloat(), bounds.exactCenterY().toFloat(), start)
            eventually("Reduced-motion release did not snap closed") {
                activity.statusScene?.let { it.progress == 0f && it.targetProgress == 0f && it.phase == MotionScenePhase.Idle } == true
            }
        } finally { finish(activity) }
    }

    @Test fun luminanceSamplingStaysAdaptiveAndPublishesTheFinalSourceChange() {
        val activity = launch("feedback")
        val backing = mutableStateOf(Color.Black)
        val sampled = AtomicReference<Float?>(null)
        try {
            main {
                activity.setContent {
                    val luminance = rememberBackdropLuminance()
                    val value = luminance.value
                    SideEffect { sampled.set(value) }
                    GlasmioBackdropHost(
                        reuseContent = true,
                        sampledContent = {
                            Box(Modifier.fillMaxSize().background(backing.value))
                        },
                        overlayContent = { source ->
                            Box(Modifier.size(160.dp).sampleBackdropLuminance(source, luminance))
                        },
                    )
                }
            }
            eventually("Initial dark source must produce a valid sample") {
                sampled.get()?.let { it < .1f } == true
            }
            main { backing.value = Color.White }
            eventually("Luminance must keep adapting after its first sample") {
                sampled.get()?.let { it > .9f } == true
            }
            repeat(6) { index ->
                main { backing.value = if (index % 2 == 0) Color.Gray else Color.White }
                SystemClock.sleep(15)
            }
            main { backing.value = Color.Black }
            eventually("Rapid source changes must eventually publish the final dark state") {
                sampled.get()?.let { it < .1f } == true
            }
            SystemClock.sleep(250)
            assertTrue("An idle source must retain its last valid sample", sampled.get()?.let { it < .1f } == true)
            main { backing.value = Color.White }
            eventually("A later change must resume adaptation after an idle interval") {
                sampled.get()?.let { it > .9f } == true
            }
        } finally {
            finish(activity)
        }
    }

    private fun inkPixels(bitmap: Bitmap, left: Float, top: Float, width: Float, height: Float): Int {
        var count = 0
        for (y in top.toInt().coerceAtLeast(0) until (top + height).toInt().coerceAtMost(bitmap.height)) {
            for (x in left.toInt().coerceAtLeast(0) until (left + width).toInt().coerceAtMost(bitmap.width)) {
                val pixel = bitmap.getPixel(x, y)
                if (android.graphics.Color.red(pixel) < 125 && android.graphics.Color.green(pixel) < 125 && android.graphics.Color.blue(pixel) < 125) count++
            }
        }
        return count
    }
}
