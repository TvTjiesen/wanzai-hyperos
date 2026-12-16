package com.muyao.wanzaihyperos.ui.main.pages

import com.muyao.wanzaihyperos.data.AppearanceSettings
import com.muyao.wanzaihyperos.ui.home.WallpaperEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WallpaperTransitionTest {
    @Test
    fun nonSharedPageTextNeverOverlapsAtAnyEntranceOrReturnProgress() {
        for (step in -100..1100) {
            val progress = step / 1000f
            val settings = wallpaperSettingsChromeAlpha(progress)
            val editor = wallpaperEditorChromeAlpha(progress)
            assertTrue(settings in 0f..1f && editor in 0f..1f)
            assertEquals("Two page titles must never be composited together at $progress", 0f, settings * editor, 0f)
        }
        assertEquals(1f, wallpaperSettingsChromeAlpha(0f), .0001f)
        assertEquals(0f, wallpaperEditorChromeAlpha(0f), .0001f)
        assertEquals(0f, wallpaperSettingsChromeAlpha(1f), .0001f)
        assertEquals(1f, wallpaperEditorChromeAlpha(1f), .0001f)
        assertEquals(1f, wallpaperSettingsChromeAlpha(Float.NaN), .0001f)
        assertEquals(0f, wallpaperEditorChromeAlpha(Float.NaN), .0001f)
    }

    @Test
    fun sourceStaysVisibleWhenAnInterruptedEntranceHasNoRunningSharedImage() {
        for (step in -100..1100) {
            val progress = step / 1000f
            assertEquals("Without a shared image the source must not disappear at $progress",
                1f, wallpaperSettingsChromeAlpha(progress, sharedTransitionActive = false), 0f)
        }
        for (progress in listOf(.4f, .5f, .6f)) {
            assertEquals(0f, wallpaperSettingsChromeAlpha(progress, sharedTransitionActive = true), 0f)
            assertEquals(0f, wallpaperEditorChromeAlpha(progress), 0f)
        }
    }

    @Test
    fun returningControlsFadeEarlyWithoutAnOpacityJumpOrAnotherClock() {
        for (start in listOf(.2f, .5f, .7f, .85f, 1f, 1.02f)) {
            val initialAlpha = wallpaperEditorChromeAlpha(start)
            assertEquals(initialAlpha, wallpaperEditorChromeAlpha(start, start), .00001f)
            var previous = initialAlpha
            for (step in 0..1000) {
                val progress = start * (1f - step / 1000f)
                val alpha = wallpaperEditorChromeAlpha(progress, start)
                assertTrue("Returning controls cannot reappear", alpha <= previous + .00001f)
                assertTrue(alpha in 0f..1f)
                assertEquals("Active shared motion keeps the two page texts exclusive",
                    0f, wallpaperSettingsChromeAlpha(progress, true) * alpha, .00001f)
                if (step >= 100) assertEquals("Controls clear before the image crosses them", 0f, alpha, .00001f)
                previous = alpha
            }
        }
        assertEquals(0f, wallpaperEditorChromeAlpha(.5f, 0f), 0f)
        assertEquals(0f, wallpaperEditorChromeAlpha(.5f, Float.NaN), 0f)
        assertEquals(0f, wallpaperEditorChromeAlpha(Float.NaN, 1f), 0f)
    }

    @Test
    fun chromeUsesOneReversibleProgressWithoutSharedLayoutOverhead() {
        val page = File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt").readText()
        val editor = File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/WallpaperEditor.kt").readText()
        assertTrue("Both pages must read the same animation", "transition = editorTransition" in page)
        assertTrue("Wallpaper shared element keeps its transition scope", "SharedTransitionLayout {" in page)
        assertEquals("Only toolbar, hint and controls use editor chrome alpha", 3,
            Regex("alpha = wallpaperEditorChromeAlpha").findAll(editor).count())
        assertTrue("The preview geometry remains independent beneath the single host curtain", "Box(Modifier.fillMaxSize().then(previewModifier).clip" in editor)
        assertTrue("The editor host supplies the unified entrance/return curtain", "Box(Modifier.fillMaxSize().graphicsLayer { alpha = transition.value.coerceIn(0f, 1f) })" in editor)
        assertFalse("The shared image has no independent alpha animation", "then(previewModifier).graphicsLayer" in editor)
        assertTrue("Reverse motion keeps the endpoint until geometry settles", "snapshotFlow { sharedTransitionActive() }.first { !it }" in editor)
        assertFalse("No second local animation may drift from source opacity", "val transition = remember" in editor)
    }

    @Test
    fun cancelledEditsReturnContinuouslyToTheOriginalSource() {
        val initial = AppearanceSettings(panX = -.4f, panY = .2f, zoom = 1f, dim = 10, soft = 20)
        val draft = initial.copy(panX = .8f, panY = -.6f, zoom = 3f, dim = 50, soft = 60,
            customization = initial.customization.copy(wallpaperRotation = 180, wallpaperBlur = 24, wallpaperLightness = -40))
        assertEquals(initial, wallpaperReturnAppearance(initial, draft, 0f))
        assertEquals(draft, wallpaperReturnAppearance(initial, draft, 1f))
        val middle = wallpaperReturnAppearance(initial, draft, .5f)
        assertEquals(.2f, middle.panX, .0001f)
        assertEquals(-.2f, middle.panY, .0001f)
        assertEquals(2f, middle.zoom, .0001f)
        assertEquals(90, middle.customization.wallpaperRotation)
        assertEquals(12, middle.customization.wallpaperBlur)
        assertEquals(-20, middle.customization.wallpaperLightness)
        assertEquals(initial, wallpaperReturnAppearance(initial, draft, Float.NaN))
    }

    @Test
    fun doneAndCancelFreezeTheSameDraftAgainstContinuedInput() {
        val initial = AppearanceSettings(sky = "album")
        val changed = initial.copy(panX = .4f, zoom = 2f,
            customization = initial.customization.copy(wallpaperBlur = 18))
        listOf(false, true).forEach { save ->
            val opened = WallpaperEditorState(initial).update { changed }
            val closed = opened.finish(save)
            var invoked = false
            val lateInput = closed.update { invoked = true; it.copy(zoom = 4f) }
            assertFalse("A queued slider or transform must not run after exit", invoked)
            assertEquals(closed, lateInput)
            assertEquals(changed, closed.appearance)
            assertEquals(changed, closed.exit?.appearance)
            assertEquals(save, closed.exit?.save)
            assertEquals("A second finish cannot change Cancel into Done", closed, closed.finish(!save))
        }
    }

    @Test
    fun backBeforeTheFirstFrameRejectsALateEntranceReveal() {
        val initial = WallpaperEditorState(AppearanceSettings())
        assertFalse(initial.visible)
        val cancelled = initial.finish(save = false)
        assertFalse(cancelled.visible)
        assertEquals("An entrance waiting for its first frame cannot override Back", cancelled, cancelled.reveal())
        assertFalse(cancelled.reveal().visible)
    }

    @Test
    fun interruptedEntranceReturnsVisibilityImmediatelyAndCannotRestartAfterExit() {
        val initial = AppearanceSettings(sky = "album")
        val edited = initial.copy(zoom = 2f)
        listOf(false, true).forEach { save ->
            val entering = WallpaperEditorState(initial).reveal().update { edited }
            assertTrue(entering.visible)
            val exiting = entering.finish(save)
            assertFalse("Shared geometry must target the source before its entrance settles", exiting.visible)
            assertEquals(edited, exiting.appearance)
            assertEquals(save, exiting.exit?.save)
            assertEquals(exiting, exiting.reveal())
            assertEquals(exiting, exiting.finish(!save))
        }
        assertFalse("A later editor starts with its own hidden destination", WallpaperEditorState(initial).visible)
    }

    @Test
    fun currentWallpaperCropIsPersistedBeforeItsSelectedEntryIsPublished() = runBlocking {
        val selected = WallpaperEntry("selected", -.5f, .3f, 1.2f)
        val edited = AppearanceSettings(sky = "album", panX = .7f, panY = -.2f, zoom = 2.5f)
        val expected = selected.copy(panX = edited.panX, panY = edited.panY, zoom = edited.zoom)
        val events = mutableListOf<String>()
        commitWallpaperEdit(null, selected, edited, persistEntry = {
            assertEquals(expected, it)
            events += "persist"
        }) {
            assertEquals(expected, it)
            events += "publish"
        }
        assertEquals(listOf("persist", "publish"), events)
        assertEquals(edited.panX, wallpaperEntryAppearance(edited, expected).panX, .0001f)
        assertEquals(edited.panY, wallpaperEntryAppearance(edited, expected).panY, .0001f)
        assertEquals(edited.zoom, wallpaperEntryAppearance(edited, expected).zoom, .0001f)
    }

    @Test
    fun failedCropPersistenceDoesNotPublishASuccessfulEdit() = runBlocking {
        val failure = java.io.IOException("Cannot commit wallpaper")
        var published = false
        var caught: Exception? = null
        try {
            commitWallpaperEdit(null, WallpaperEntry("selected"), AppearanceSettings(sky = "album", zoom = 2f),
                persistEntry = { throw failure }, publish = { published = true })
        } catch (error: Exception) { caught = error }
        assertEquals(failure, caught)
        assertFalse(published)
    }

    @Test
    fun newWallpaperWinsOverOldSelectionAndBuiltInSkyDoesNotReapplyAnAlbum() = runBlocking {
        val selected = WallpaperEntry("old")
        val pending = WallpaperEntry("new")
        val edited = AppearanceSettings(sky = "album", panX = .2f, zoom = 3f)
        var persisted: WallpaperEntry? = null
        commitWallpaperEdit(pending, selected, edited, persistEntry = { persisted = it }) {
            assertEquals(pending.id, it?.id)
            assertEquals(persisted, it)
        }
        assertEquals(pending.copy(panX = .2f, zoom = 3f), persisted)
        var published = false
        commitWallpaperEdit(null, selected, edited.copy(sky = "auto"), persistEntry = {
            throw AssertionError("Built-in skies must not restore the old album")
        }) {
            assertEquals(null, it)
            published = true
        }
        assertTrue(published)
    }

    @Test
    fun wallpaperLoadingDefersUntilEnterSettlesAndDelegatesBackToShellMotion() {
        val page = File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt").readText()
        val editor = File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/WallpaperEditor.kt").readText()
        val settingsMotion = File("src/main/java/com/muyao/wanzaihyperos/ui/main/SettingsMotionPage.kt").readText()
        assertTrue("Deferred bundled wallpaper decode", "produceState<LoadedWallpaper?>(null, library, enterSettled)" in page)
        assertTrue("Deferred library entry scan", "LaunchedEffect(library, enterSettled)" in page)
        assertTrue("Thumbnail decode waits for enter settle", "LaunchedEffect(enterSettled, library, entry.id)" in page)
        assertTrue("GlasmioMotion.spring()" in editor)
        assertFalse("An independent dialog cannot match source and target", "Dialog(" in editor)
        assertFalse("Do not reintroduce a second page gesture owner", ".themeSwipeDismiss(" in page)
        assertTrue("Wallpaper management and editing must disable the page back owner",
            "val backBlocked = layoutOverlayActive || managingWallpapers || editing || busy" in page &&
                "onBackBlockedChange(backBlocked)" in page)
        assertTrue("Both return preferences must feed the same owner",
            "predictive = UiPrefs.themeCustomization.predictiveBack" in settingsMotion)
    }
}
