package com.muyao.wanzaihyperos.ui.home

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.dev.UiRepairLabActivity
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

/** Run with UiRepairAndroidJUnitRunner in :ui_repair_lab; never loads production preferences. */
@RunWith(AndroidJUnit4::class)
class UiRepairWallpaperDeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation get() = instrumentation.uiAutomation

    private fun eventually(message: String, timeout: Long = 12_000, predicate: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + timeout
        while (SystemClock.uptimeMillis() < deadline) {
            if (predicate()) return
            SystemClock.sleep(20)
        }
        fail(message)
    }

    private fun <T> main(block: () -> T): T {
        val value = AtomicReference<T>()
        instrumentation.runOnMainSync { value.set(block()) }
        return value.get()
    }

    private fun nodes(node: AccessibilityNodeInfo?): List<AccessibilityNodeInfo> {
        if (node == null) return emptyList()
        node.refresh()
        return listOf(node) + (0 until node.childCount).flatMap { nodes(node.getChild(it)) }
    }

    private fun find(label: String, visibleOnly: Boolean = true): AccessibilityNodeInfo? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            automation.clearCache()
        }
        val root = automation.rootInActiveWindow
        root?.refresh()
        return nodes(root).firstOrNull {
            (!visibleOnly || it.isVisibleToUser) &&
                (it.text?.toString()?.lineSequence()?.any { line -> line.trim() == label } == true ||
                    it.contentDescription?.toString()?.lineSequence()?.any { line -> line.trim() == label } == true)
        }
    }

    private fun await(label: String): AccessibilityNodeInfo {
        var found: AccessibilityNodeInfo? = null
        eventually("Missing wallpaper control: $label") {
            found = find(label)
            found != null
        }
        return checkNotNull(found)
    }

    private fun bounds(node: AccessibilityNodeInfo) = Rect().also(node::getBoundsInScreen)

    private fun click(label: String) {
        if (label != "取消" && label != "完成") reveal(label)
        var node: AccessibilityNodeInfo? = await(label)
        while (node != null && !node.isClickable) node = node.parent
        assertTrue("Control has no enabled click action: $label", node?.isEnabled == true &&
            node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
    }

    private fun reveal(label: String) {
        automation.waitForIdle(100, 2_000)
        SystemClock.sleep(400)
        for (direction in listOf(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) {
            repeat(15) {
                if (find(label) != null) return
                find(label, visibleOnly = false)?.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SHOW_ON_SCREEN.id)
                if (find(label) != null) return
                val list = nodes(automation.rootInActiveWindow).firstOrNull { it.isVisibleToUser && it.isScrollable &&
                    it.actionList.any { action -> action.id == direction } }
                list?.performAction(direction)
                automation.waitForIdle(100, 2_000)
            }
        }
        fail("Wallpaper control stayed outside the viewport: $label")
    }

    private fun closed(activity: UiRepairLabActivity) {
        eventually("Editor failed to return to the same appearance activity") {
            !activity.isDestroyed && find("壁纸编辑") == null && find("主题设置") != null
        }
        automation.waitForIdle(100, 2_000)
    }

    /** Deliver system Back through the shell; retry only while the editor remains visible. */
    private fun back() {
        repeat(2) {
            // Guard the race: a back press that lands after the editor closed would close the
            // appearance page itself and turn a real failure into a confusing one.
            assertNotNull("System back was requested while the wallpaper editor was already gone",
                find("壁纸编辑"))
            // `input keyevent` can keep its shell stdout descriptor open on HyperOS; closing the
            // command descriptor immediately still delivers the key and avoids hanging the test.
            automation.executeShellCommand("input keyevent KEYCODE_BACK").close()
            val deadline = SystemClock.uptimeMillis() + 3_000
            while (SystemClock.uptimeMillis() < deadline) {
                automation.waitForIdle(50, 500)
                if (find("壁纸编辑") == null) return
                SystemClock.sleep(25)
            }
        }
    }

    private fun changeBlur(value: Int) {
        reveal("模糊 · 0 dp")
        eventually("Wallpaper blur slider was not exposed") {
            nodes(automation.rootInActiveWindow).any { it.isVisibleToUser && it.rangeInfo?.max == 32f }
        }
        val slider = nodes(automation.rootInActiveWindow).first { it.isVisibleToUser && it.rangeInfo?.max == 32f }
        val arguments = Bundle().apply { putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, value.toFloat()) }
        assertTrue("Wallpaper blur rejected the accessibility edit",
            slider.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.id, arguments))
        await("模糊 · $value dp")
    }

    // In-memory, coarse full-window samples contain only the isolated synthetic lab screen.
    private fun frame(): IntArray {
        val bitmap = checkNotNull(automation.takeScreenshot()) { "Could not capture the isolated wallpaper transition" }
        return try {
            IntArray(48 * 72) { i -> bitmap.getPixel((i % 48 * bitmap.width / 48).coerceAtMost(bitmap.width - 1),
                (i / 48 * bitmap.height / 72).coerceAtMost(bitmap.height - 1)) }
        } finally { bitmap.recycle() }
    }

    private fun difference(a: IntArray, b: IntArray): Double = a.indices.sumOf { i ->
        (abs(Color.red(a[i]) - Color.red(b[i])) + abs(Color.green(a[i]) - Color.green(b[i])) +
            abs(Color.blue(a[i]) - Color.blue(b[i]))).toDouble()
    } / (a.size * 3)

    @Test
    fun reducedMotionReturnsToSourceWithoutSavingADraft() {
        val activity = launchUiRepair("appearance")
        val original = main { UiPrefs.appearanceSnapshot() }
        try {
            eventually("Offline lab graph did not become ready", 20_000) { activity.ready }
            val baseline = main {
                UiPrefs.appearanceSnapshot().copy(reduceMotion = true).also(UiPrefs::applyAppearance)
            }
            await("主题设置")
            reveal("首页壁纸")
            click("首页壁纸")
            await("显示首页壁纸")
            reveal("当前壁纸")
            val origin = bounds(await("当前壁纸"))
            click("当前壁纸")
            await("壁纸编辑")
            changeBlur(24)
            back()
            closed(activity)
            val returned = bounds(await("当前壁纸"))
            assertTrue("Reduced motion must return to the same source",
                abs(origin.top - returned.top) <= 2 && abs(origin.left - returned.left) <= 2)
            assertEquals("Reduced-motion cancellation must discard the draft", baseline,
                main { UiPrefs.appearanceSnapshot() })
        } finally {
            main { activity.finish(); UiPrefs.applyAppearance(original) }
            eventually("Isolated wallpaper activity failed to finish") { activity.isDestroyed }
            assertEquals("Reduced-motion fixture must restore isolated preferences", original, main { UiPrefs.appearanceSnapshot() })
        }
    }

    @Test
    fun actualWallpaperSourcesReverseAndOnlyDonePersistsEffects() {
        assertTrue("Use the isolated UI repair runner", Application.getProcessName().endsWith(":ui_repair_lab"))
        val activity = launchUiRepair("appearance")
        try {
            eventually("Offline lab graph did not become ready", 20_000) { activity.ready }
            await("主题设置")
            val baseline = main { UiPrefs.appearanceSnapshot() }
            // This context is the lab wrapper. No targetContext preference holder is loaded or restored.
            val labPrefs = activity.baseContext.getSharedPreferences("wanzai_ui", Context.MODE_PRIVATE)
            val originalDisk = labPrefs.all.toMap()
            reveal("首页壁纸")
            click("首页壁纸")
            await("显示首页壁纸")
            reveal("当前壁纸")
            assertFalse("Expanding the wallpaper group crashed the activity", activity.isDestroyed)

            val origin = bounds(await("当前壁纸"))
            val sourceWindow = await("当前壁纸").windowId
            automation.waitForIdle(120, 2_000)
            val before = frame()
            click("当前壁纸")
            val frames = ArrayList<IntArray>()
            repeat(8) { frames.add(frame()); SystemClock.sleep(16) }
            assertEquals("Shared wallpaper endpoints must stay in the source window", sourceWindow, await("壁纸编辑").windowId)
            automation.waitForIdle(150, 3_000)
            val after = frame()
            if (android.animation.ValueAnimator.areAnimatorsEnabled() && !baseline.reduceMotion) {
                assertTrue("Opening must paint intermediate frames, not jump between endpoint screenshots",
                    frames.any { difference(it, before) > .8 && difference(it, after) > .8 })
            }
            click("取消")
            closed(activity)
            val returned = bounds(await("当前壁纸"))
            assertTrue("Returning must keep the source at its original list position (within display rounding): $origin -> $returned",
                abs(origin.left - returned.left) <= 2 && abs(origin.top - returned.top) <= 2 &&
                    abs(origin.right - returned.right) <= 2 && abs(origin.bottom - returned.bottom) <= 2)
            assertEquals(baseline, main { UiPrefs.appearanceSnapshot() })

            // Both real sources must support a settled cancellation and a reversal during entrance.
            listOf("当前壁纸", "城院北校 · 鲸鱼娘").forEach { source ->
                reveal(source)
                click(source)
                await("壁纸编辑")
                automation.waitForIdle(120, 2_000)
                click("取消")
                closed(activity)
                reveal(source)
                click(source)
                await("壁纸编辑")
                // No idle wait: interrupt the incoming shared spring as soon as the editor exists.
                back()
                closed(activity)
                assertEquals("Cancelling $source must not alter appearance", baseline, main { UiPrefs.appearanceSnapshot() })
            }
            assertEquals("Cancelling must leave the isolated preference file untouched", originalDisk, labPrefs.all)

            reveal("当前壁纸")
            click("当前壁纸")
            await("壁纸编辑")
            changeBlur(24)
            assertEquals("Effect preview must remain a draft", baseline, main { UiPrefs.appearanceSnapshot() })
            assertEquals("Effect preview must not write preferences", originalDisk, labPrefs.all)
            click("取消")
            closed(activity)
            assertEquals("Cancel must discard the effect", baseline, main { UiPrefs.appearanceSnapshot() })
            assertEquals(originalDisk, labPrefs.all)

            reveal("当前壁纸")
            click("当前壁纸")
            await("壁纸编辑")
            changeBlur(24)
            click("完成")
            closed(activity)
            eventually("Done did not publish wallpaper effects") { main { UiPrefs.appearanceSnapshot().customization.wallpaperBlur } == 24 }
            assertEquals(baseline.copy(customization = baseline.customization.copy(wallpaperBlur = 24)),
                main { UiPrefs.appearanceSnapshot() })
            eventually("Done did not persist the isolated customization") {
                labPrefs.getString("theme_customization_v1", "")?.contains("\"wallpaperBlur\":24") == true
            }
        } finally {
            main { activity.finish() }
            eventually("Isolated wallpaper activity failed to finish") { activity.isDestroyed }
        }
    }
}
