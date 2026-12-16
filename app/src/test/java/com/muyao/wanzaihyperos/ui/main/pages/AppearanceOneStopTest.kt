package com.muyao.wanzaihyperos.ui.main.pages

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class AppearanceOneStopTest {
    private fun source(path: String) = File("src/main/java/com/muyao/wanzaihyperos/$path").readText()
    @Test fun optionsSaveImmediatelyWithoutApplyOrDiscardFlow() {
        val page = source("ui/main/pages/AppearancePage.kt")
        assertTrue(page.contains("current = current.copy"))
        assertTrue(page.contains("UiPrefs.applyAppearance(next)"))
        assertFalse(page.contains("undo.prepare"))
        assertFalse(page.contains("confirmLeave"))
        assertFalse(page.contains("应用全部更改"))
        assertFalse(page.contains("使用桌面壁纸"))
        assertFalse(source("ui/design/liquid/GlassBar.kt").contains("customIcon"))
    }
    @Test fun previewUsesCurrentThemeWithoutLoadingASecondHome() {
        val page = source("ui/main/pages/AppearancePage.kt")
        val editor = source("ui/main/pages/WallpaperEditor.kt")
        val preview = page.substringAfter("@Composable fun Preview() {").substringBefore("SharedTransitionLayout {")
        assertTrue(preview.contains("ThemeOverviewPreview(current, loaded)"))
        assertFalse(preview.contains("WanzaiTheme(") || preview.contains("enterSettled") || preview.contains("imageLoading"))
        assertFalse(editor.contains("LiveHomePreview("))
        val sample = editor.substringAfter("internal fun ThemeOverviewPreview(").substringBefore("private fun moduleLabel")
        assertTrue(sample.contains("HomePreviewSnapshotStore.bitmap.value"))
        assertTrue(sample.contains("HomePreviewSnapshotStore.key.value"))
        assertTrue(sample.contains("Image(") && sample.contains("ContentScale.Crop"))
        assertTrue(sample.contains("appearance.glass") && sample.contains("appearance.theme"))
        assertFalse("Must not render fake clock wireframe", sample.contains("\"12:30\""))
        assertFalse("Must not render fake nav glyphs wireframe", sample.contains("⌂　◉　▣　○"))
        assertFalse(editor.contains("graph.fetch"))
        assertFalse(editor.contains("collectAsVisibleStateWithLifecycle"))
        assertFalse(editor.contains("GlassSurface("))
        assertFalse(sample.contains("GlasmioBackdropHost") || sample.contains("LayerBackdrop"))
        assertFalse(page.contains("homeFreezeWhile"))
        assertTrue(editor.contains("BackgroundPreset.of(appearance.background)"))
    }
    @Test fun wallpaperEditorUsesSharedElementTransitionWithoutSwipeDismiss() {
        val page = source("ui/main/pages/AppearancePage.kt")
        val editor = source("ui/main/pages/WallpaperEditor.kt")
        assertTrue("AppearancePage restores SharedTransitionLayout for wallpaper editor", page.contains("SharedTransitionLayout {"))
        assertTrue("AppearancePage binds wallpaperSource shared element", page.contains("fun wallpaperSource(key: String)"))
        assertTrue(page.contains("sharedElementWithCallerManagedVisibility("))
        assertTrue(page.contains("sharedTransitionActive = { sharedScope.isTransitionActive }"))
        assertTrue(page.contains("previewModifier = if (editorSharedAllowed)"))
        assertFalse("AppearancePage must not re-add themeSwipeDismiss", page.contains(".themeSwipeDismiss("))
        assertFalse("AppearancePage must not contain swipeDismiss toggle", page.contains("swipeDismiss") || page.contains("i18n_main_0067") || page.contains("滑动关闭"))
        assertFalse("AppearancePage must not contain highContrast toggle", page.contains("current.highContrast") || page.contains("i18n_main_0070") || page.contains("高对比度"))
        assertTrue(page.contains("ThemeOverviewPreview(current, loaded)"))
        assertFalse(page.contains("LiveHomePreview("))
        assertFalse(editor.contains("Dialog("))
        val opening = editor.substringAfter("LaunchedEffect(closing, move) {").substringBefore("val target =")
        assertTrue(opening.indexOf("withFrameNanos { }") < opening.indexOf("editor = editor.reveal()"))
        assertTrue(opening.contains("if (editor.exit != null) return@LaunchedEffect"))
        assertTrue(opening.indexOf("if (editor.exit != null)") < opening.indexOf("onVisibilityChange(editor.visible)"))
        assertFalse(opening.contains("onVisibilityChange(true)"))
        val closing = editor.substringAfter("if (closing) {")
        assertTrue(closing.indexOf("snapshotFlow { sharedTransitionActive() }.first { !it }") < closing.indexOf("if (exit?.save == true) finish(exit.appearance) else cancel()"))
    }

    @Test fun cancelledWallpaperFramesOnlyInvalidateTheirRenderingScope() {
        val page = source("ui/main/pages/AppearancePage.kt")
        val editor = source("ui/main/pages/WallpaperEditor.kt")
        assertTrue(page.contains("val editorReturnAppearance = remember { mutableStateOf"))
        assertFalse(page.contains("var editorReturnAppearance by"))
        assertTrue(editor.contains("snapshotFlow { transition.value }.collect"))
        val sourceCanvas = editor.substringAfter("internal fun WallpaperSourceCanvas(").substringBefore("private val wallpaperEditorJson")
        assertTrue(sourceCanvas.contains("returnAppearance?.value"))
        assertFalse(editor.contains("wallpaperReturnAppearance(initial, draft, transition.value)"))
        val onDone = page.substringAfter("onDone = { edited ->").substringBefore("busy = false")
        assertTrue(onDone.contains("closeEditorForSave()"))
        assertFalse("onDone must not clear return appearance before committing", onDone.substringBefore("commitWallpaperEdit").contains("clearEditor()"))
        assertTrue(onDone.indexOf("current = edited") in 0 until onDone.indexOf("clearEditorReturnState()"))
    }
    @Test fun singlePreferenceCommitPublishesWholeAppearanceAndRetainsBusinessKeys() {
        val prefs = source("data/UiPrefs.kt").substringAfter("fun applyAppearance(").substringBefore("fun resetAppearance")
        assertEquals(1, Regex("editor.commit\\(\\)").findAll(prefs).count())
        assertTrue(prefs.contains("else editor?.apply()"))
        assertTrue(source("ui/home/AppearanceUndo.kt").contains("persistSynchronously = true"))
        assertTrue(prefs.contains("Snapshot.withMutableSnapshot"))
        assertFalse(prefs.contains(".clear()"))
        assertTrue(prefs.contains("KEY_THEME, v.theme"))
        assertTrue(prefs.contains("setReduceTransparency(v.reduceTransparency)"))
        assertTrue(prefs.contains("setRefractsGlass(v.glass == \"liquid\")"))
    }
    @Test fun themeHasOneEntryAndShellDoesNotSaveTwice() {
        assertFalse(source("ui/main/pages/SettingsSectionPage.kt").contains("AppThemeMode.entries.forEach"))
        val route = source("ui/main/WanzaiMainShell.kt").substringAfter("AppearancePage(").substringBefore("Route.")
        assertTrue(route.contains("uiState.themeMode = it"))
        assertFalse(route.contains("saveThemeMode"))
        assertTrue(source("ui/AppTheme.kt").contains("appearanceSettings = appearance"))
    }
}
