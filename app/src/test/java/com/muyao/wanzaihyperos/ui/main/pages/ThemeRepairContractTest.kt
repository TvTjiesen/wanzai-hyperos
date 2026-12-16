package com.muyao.wanzaihyperos.ui.main.pages

import com.muyao.wanzaihyperos.ui.TestI18nSource
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeRepairContractTest {
    private fun blockAfter(source: String, anchor: String): String {
        val start = source.indexOf(anchor)
        assertTrue("Missing source anchor: $anchor", start >= 0)
        val open = source.indexOf('{', start + anchor.length)
        assertTrue("Missing block after: $anchor", open >= 0)
        var depth = 0
        for (index in open until source.length) {
            when (source[index]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(start, index + 1)
                }
            }
        }
        throw AssertionError("Unclosed block after: $anchor")
    }
    private val root = File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages")
    private val components = TestI18nSource.resolveZhCn(File(root, "ThemeSettingsComponents.kt").readText())
    private val appearance = TestI18nSource.resolveZhCn(File(root, "AppearancePage.kt").readText())

    @Test fun `setting segments stack children vertically`() {
        val segment = blockAfter(components, "internal fun ThemeSettingSegment(")
        assertTrue("ThemeSettingSegment must use a vertical layout", segment.contains("Column("))
        assertTrue("segment children need spacing, not overlapping Box placement", segment.contains("verticalArrangement = Arrangement.spacedBy("))
        assertTrue(segment.contains("content()"))
    }

    @Test fun `appearance overview invokes static phone preview`() {
        val editor = File(root, "WallpaperEditor.kt").readText()
        assertTrue(appearance.contains("PhoneThemePreview { Preview() }") && appearance.contains("ThemeOverviewPreview("))
        assertFalse(editor.contains("LiveHomePreview("))
        assertTrue(editor.contains("Canvas(Modifier.fillMaxSize())"))
        assertTrue(appearance.contains("enterSettled = layoutVisibility.currentState"))
    }

    @Test fun `wallpaper removal is confirmed and excludes bundled wallpaper`() {
        assertTrue(appearance.contains("pendingRemoval = entry"))
        assertTrue(appearance.contains("show = pendingRemoval != null"))
        assertTrue(appearance.contains("entries.filter { it.id != \"builtin-sea\" }"))
        val deleteClick = blockAfter(appearance, "WanzaiButton(onClick = {\n                val entry = pendingRemoval")
        assertTrue(deleteClick.contains("pendingRemoval ?: return@WanzaiButton"))
        assertTrue(deleteClick.contains("library.remove(entry)"))
        assertFalse("requesting deletion must not remove the image immediately", appearance.substringBefore("pendingRemoval = entry").contains("library.remove("))
        assertTrue("confirmation precedes library mutation", deleteClick.indexOf("pendingRemoval ?: return@WanzaiButton") < deleteClick.indexOf("library.remove(entry)"))
        assertTrue("removing a library copy must leave the applied home wallpaper intact", deleteClick.contains("当前首页壁纸保留"))
    }

    @Test fun `layout entrance animation respects reduced motion`() {
        val anchor = "visibleState = layoutVisibility,"
        assertTrue(appearance.contains(anchor))
        val animation = appearance.substringAfter(anchor).substringBefore(") {\n")
        assertFalse("the sliding page itself must not swallow pointer events", animation.contains("pointerInput"))
        assertTrue("background needs its own touch shield", appearance.indexOf("Box(Modifier.matchParentSize().pointerInput") < appearance.indexOf(anchor))
        assertTrue(animation.contains("if (motion.canMove)"))
        assertTrue(animation.contains("slideInHorizontally("))
        assertTrue(animation.contains("slideOutHorizontally("))
        assertTrue(animation.contains("motion.canMove && !skipLayoutExit"))
        assertTrue(appearance.contains("onPredictiveClose = {") && appearance.contains("skipLayoutExit = true"))
        assertTrue(animation.contains("EnterTransition.None"))
        assertTrue(animation.contains("ExitTransition.None"))
    }

    @Test fun `wallpaper section starts with visibility and real image sources`() {
        assertTrue("overview must stay before the wallpaper section", appearance.indexOf("item(key = \"preview\")") < appearance.indexOf("item(key = \"section-home\")"))
        val home = appearance.substringAfter("item(key = \"section-home\")").substringBefore("item(key = \"home-layout\")")
        assertTrue(home.indexOf("AppearanceToggle(\"显示首页壁纸\"") in 0 until home.indexOf("VisualChoice("))
        assertTrue(home.contains("SourceCanvas(\"current-preview\", current.copy(container = \"designed\"), loaded)"))
        assertTrue(home.contains("SourceCanvas(\"builtin-sea\", wallpaperEntryAppearance(current, entry), bundledWallpaper)"))
        assertFalse(appearance.contains("PhoneThemePreview(Modifier.wallpaperMotionCoordinates"))
    }

    @Test fun `theme choices preserve selection and disabled state without constraining preview height`() {
        val visual = blockAfter(appearance, "private fun VisualChoice(")
        val choice = blockAfter(appearance, "internal fun AppearanceChoice(")
        assertTrue(choice.contains("WanzaiButton(onClick = onClick, enabled = enabled"))
        assertTrue(visual.contains(".clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)"))
        assertFalse("Image and labels must not be clipped into a fixed-height button", visual.contains("WanzaiButton("))
        listOf(visual, choice).forEach { source ->
            assertTrue(source.contains("this.selected = selected"))
            assertTrue(source.contains("colors.primaryContainer"))
        }
        assertTrue(visual.contains("sampleModifier: Modifier = Modifier, onClick: () -> Unit)"))
        assertTrue(visual.contains(".then(sampleModifier)"))
        val toggle = blockAfter(appearance, "private fun AppearanceToggle(")
        assertTrue(toggle.contains("onCheckedChange = { if (enabled) onToggle() }"))
        assertTrue(toggle.contains("if (!enabled) Box(Modifier.matchParentSize().pointerInput"))
        assertTrue(toggle.contains("clearAndSetSemantics"))
    }

    @Test fun `wallpaper uses one shared geometry and reverses before disposing endpoints`() {
        val editor = File(root, "WallpaperEditor.kt").readText()
        assertTrue(editor.contains("internal fun WallpaperCanvas("))
        assertTrue(editor.contains("BackHandler { dismiss() }"))
        assertTrue(editor.contains("LaunchedEffect(closing, move)"))
        assertTrue(editor.contains("val target = if (closing) 0f else 1f"))
        assertTrue(editor.contains("transition.animateTo(target, GlasmioMotion.spring())"))
        assertTrue(editor.contains("snapshotFlow { sharedTransitionActive() }.first { !it }"))
        assertTrue(editor.contains("if (exit?.save == true) finish(exit.appearance) else cancel()"))
        assertTrue(appearance.contains("SharedTransitionLayout {"))
        assertFalse(editor.contains("Dialog("))
        assertFalse(editor.contains("scaleX ="))
        assertFalse(editor.contains("scaleY ="))
    }

    @Test fun `wallpaper host uses one shared curtain and keeps preview geometry independent`() {
        val editor = File(root, "WallpaperEditor.kt").readText()
        assertTrue(editor.contains(".drawBehind { drawRect(colors.background.copy(alpha = transition.value.coerceIn(0f, 1f))) }"))
        assertTrue(editor.contains("Box(Modifier.fillMaxSize().graphicsLayer { alpha = transition.value.coerceIn(0f, 1f) })"))
        assertTrue(editor.contains(".then(previewModifier).clip(RoundedCornerShape(24.dp))"))
        assertFalse("the image must not receive a second local fade", editor.contains("alpha = ((transition.value - .25f)"))
        assertTrue("the whole editor host is the single animated curtain", editor.contains("graphicsLayer { alpha = transition.value.coerceIn(0f, 1f) }"))
        assertTrue(appearance.contains("enterSettled"))
    }

    @Test fun `glass quality is an independent appearance item and legacy disable switch stays absent`() {
        assertTrue(appearance.contains("item(key = \"glass-quality\")"))
        val quality = blockAfter(appearance, "item(key = \"glass-quality\")")
        assertTrue(quality.contains("LiquidGlassIntensityControl("))
        assertTrue(quality.contains("selectedKey = current.customization.glassQuality"))
        assertTrue(quality.contains("reduceTransparency = current.reduceTransparency"))
        assertTrue(quality.contains("glassQuality = quality.key"))
        assertTrue(quality.contains("glass = if (quality.isLiquidEnabled) \"liquid\" else \"off\""))
        assertFalse("quality control is independent from a legacy standalone disable switch", quality.contains("AppearanceToggle("))
    }

    @Test fun `swipe dismiss setting controls the single back owner`() {
        val settingsMotion = File("src/main/java/com/muyao/wanzaihyperos/ui/main/SettingsMotionPage.kt").readText()
        assertFalse(appearance.contains(".themeSwipeDismiss("))
        assertTrue(appearance.contains("val backBlocked = layoutOverlayActive || managingWallpapers || editing || busy"))
        assertTrue(appearance.contains("onBackBlockedChange(backBlocked)"))
        assertTrue(settingsMotion.contains("rememberSecondaryScene("))
        assertTrue(settingsMotion.contains("predictive = UiPrefs.themeCustomization.predictiveBack"))
        assertFalse(appearance.contains("AppearanceToggle(\"滑动关闭\""))
    }

    @Test fun `theme section uses one curtain for the complete content block`() {
        val section = blockAfter(components, "internal fun ThemeExpandableSection(")
        assertTrue(section.contains("val progress = transition.sectionProgress(\"ThemeSectionProgress\")"))
        assertTrue(section.contains(".clipToBounds()"))
        assertTrue(section.contains("alpha = p"))
        assertTrue(section.contains("translationY = -10.dp.toPx() * (1f - p)"))
        assertTrue(section.contains("placeable.height * progress.value.coerceIn(0f, 1f)"))
        assertFalse("children cannot animate independent heights", components.contains("SegmentedProgress") || components.contains("ThemeSectionArrangement"))
        assertTrue(section.contains("CompositionLocalProvider(LocalThemeSectionTransition provides true)"))
    }

    @Test fun `all theme chevrons keep their accessory inline`() {
        val uses = listOf(
            components.substringAfter("ThemeOptionMenu(").substringBefore("ThemePagerMenu("),
            components.substringAfter("internal fun ThemePagerMenu(").substringBefore("internal fun themePreviewAspect("),
            blockAfter(appearance, "internal fun AppearanceSectionHeader("),
        )
        uses.forEachIndexed { index, source ->
            assertTrue("arrow call ${index + 1} must keep trailing accessory inline", source.contains("trailingInline = true"))
        }
        assertTrue("section header supplies its chevron as a trailing accessory", uses.last().contains("trailing = {"))
    }
}
