package com.muyao.wanzaihyperos.ui.main.pages

import com.muyao.wanzaihyperos.ui.TestI18nSource
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class AppearanceOrderOnceTest {
    private val page = TestI18nSource.resolveZhCn(File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt").readText())
    @Test fun threeSectionsExpandInPlace() {
        val sections = listOf("home", "colors", "interaction")
        val keys = listOf("preview", "section-home", "home-layout", "section-colors", "section-interaction", "restore-default")
        val positions = keys.map { page.indexOf("item(key = \"$it\")").also { position -> assertTrue("Missing section: $it", position >= 0) } }
        assertEquals(positions.sorted(), positions)
        assertEquals(positions.size, positions.toSet().size)
        sections.forEach { id ->
            val sectionIndex = keys.indexOf("section-$id")
            val item = page.substring(positions[sectionIndex], positions[sectionIndex + 1])
            assertTrue("$id expands independently in place", "ThemeExpandableSection(" in item && "\"$id\" in expandedSections" in item)
        }
        val components = File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/ThemeSettingsComponents.kt").readText()
        assertTrue("spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)" in components)
        assertTrue("single curtain measures once and clips full content", "placeable.height * progress.value.coerceIn(0f, 1f)" in components && ".clipToBounds()" in components)
        assertTrue("one container animates both opacity and translation", "alpha = p" in components && "translationY = -10.dp.toPx() * (1f - p)" in components)
        assertFalse("segments no longer own independent animation progress", components.contains("SegmentedProgress") || components.contains("ThemeSectionArrangement"))
        assertTrue("themeSegment(last)" in page)
        assertFalse(page.contains("section-background"))
        assertFalse(page.contains("section-appearance"))
        assertTrue(page.contains("背景与颜色"))
        assertTrue(page.contains("首页壁纸"))
        assertFalse(page.contains("stickyHeader(key = \"categories\")"))
        assertFalse(page.contains("section-package"))
        assertFalse(page.contains("GlassSurface("))
        val interaction = page.indexOf("item(key = \"section-interaction\")")
        val quality = page.indexOf("item(key = \"glass-quality\")")
        val restore = page.indexOf("item(key = \"restore-default\")")
        assertTrue("the independent total control follows interaction and precedes restore", interaction < quality && quality < restore)
        assertTrue("the intensity control must own glass quality, not the legacy toggles", page.contains("LiquidGlassIntensityControl(") && !page.contains("启用模糊") && !page.contains("玻璃厚度"))
        assertFalse("display section must not have its retired liquid-glass switch", page.contains("AppearanceToggle(\"液态玻璃\""))
    }
    @Test fun themesColorsMaterialAndLayoutHaveVisibleSamples() {
        listOf("AppColors.pageBrush(false, background)", "SkyPreview(sky,").forEach {
            assertTrue("Missing visual sample: $it", page.contains(it))
        }
        assertTrue(page.contains("HomeLayoutPage(") && page.contains("onClose ="))
        assertTrue(page.contains("enterSettled = layoutVisibility.currentState"))
        assertTrue(page.contains("scrollSpringEnabled"))
        val layout = TestI18nSource.resolveZhCn(File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeLayoutPage.kt").readText())
        assertFalse("贴纸功能已整体移除", layout.contains("HomeSticker"))
        assertFalse("冗余的数据与服务开关已清理", layout.contains("数据与服务") || layout.contains("默认收起网页服务"))
        listOf("sampleHeight = 156.dp", "sampleHeight = 120.dp", "sampleHeight = 88.dp").forEach {
            assertTrue("Missing redesigned preview height: $it", page.contains(it))
        }
        assertFalse(page.contains("AppColors.pageBrush(true, background)"))
        assertTrue(page.indexOf("系统自带壁纸") < page.indexOf("添加壁纸"))
        assertTrue(page.contains("library.bundledSea()"))
    }
    @Test fun phonePreviewUsesReferenceScreenRatioAndWidthCap() {
        assertEquals(.46f, themePreviewAspect(460, 1000), .0001f)
        assertEquals(.42f, themePreviewAspect(360, 900), .0001f)
        assertEquals(.62f, themePreviewAspect(900, 390), .0001f)
        assertEquals(.46f, themePreviewAspect(0, 0), .0001f)
        assertEquals(205.2f, themePreviewWidth(360f), .0001f)
        assertEquals(252f, themePreviewWidth(720f), .0001f)
        val components = File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/ThemeSettingsComponents.kt").readText()
        assertTrue("phone shell retains its enlarged layout", components.contains("Box(modifier.width(width).height(width / aspect)"))
        assertTrue("phone preview must remain the real home overview", page.contains("PhoneThemePreview { Preview() }"))
        assertFalse("phone shell is not the wallpaper transition source", page.contains("PhoneThemePreview(Modifier.wallpaperMotionCoordinates"))
    }

    @Test fun overviewWallpaperEntryIsCompactWithoutPageSharedLayout() {
        assertTrue(page.contains("private fun WallpaperEntryRow("))
        val overview = page.substringAfter("item(key = \"preview\")").substringBefore("item(key = \"section-home\")")
        assertTrue("概览里的壁纸入口必须是一行紧凑入口", overview.contains("WallpaperEntryRow("))
        assertFalse("概览不能再摆第二块满宽壁纸缩略图", overview.contains("VisualChoice(\"编辑壁纸\""))
        assertTrue("主题页为壁纸编辑器共享元素恢复 SharedTransitionLayout", page.contains("SharedTransitionLayout {"))
        assertTrue("主题页静态预览组件正常", page.contains("ThemeOverviewPreview(current, loaded)"))
    }

    @Test fun liveResetDoesNotDeleteImages() {
        val reset = page.substringAfter("show = confirmReset,").substringBefore("\n@Composable")
        assertTrue(reset.contains("current = AppearanceSettings()"))
        assertFalse(reset.contains("library.remove("))
        assertFalse(reset.contains(".delete("))
        assertFalse(page.contains("UiPrefs.resetAppearance"))
        assertTrue(page.contains("library.remove(entry)"))
        assertTrue(page.contains("pendingRemoval != null"))
        assertTrue(page.contains("it.id != \"builtin-sea\""))
        assertFalse(page.contains("confirmLeave"))
    }
}
