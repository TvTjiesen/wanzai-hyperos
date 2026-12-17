package com.muyao.wanzaihyperos.ui

import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppUiStateSaverTest {

    @Test
    fun saver_roundTripsSessionDemoTabAndPreferences() {
        val original = AppUiState().apply {
            themeMode = AppThemeMode.Dark
            loggedIn = true
            displayAccount = "20250001"
            demoMode = true
            showOnboardingOverride = true
            selectedTab = 4
            notifyFilter = 2
            timetableGrid = true
        }

        val saved = with(AppUiState.Saver) {
            SaverScope { true }.save(original)
        }
        assertNotNull(saved)

        val restored = AppUiState.Saver.restore(saved!!)
        assertNotNull(restored)
        assertEquals(AppThemeMode.Dark, restored!!.themeMode)
        assertTrue(restored.loggedIn)
        assertEquals("20250001", restored.displayAccount)
        assertTrue(restored.demoMode)
        assertTrue(restored.showOnboardingOverride)
        assertEquals(4, restored.selectedTab)
        assertEquals(2, restored.notifyFilter)
        assertTrue(restored.timetableGrid)
    }

    @Test
    fun saver_defaultsSafelyForSystemThemeAndTabZero() {
        val original = AppUiState()
        val saved = with(AppUiState.Saver) { SaverScope { true }.save(original) }
        val restored = AppUiState.Saver.restore(saved!!)!!
        assertEquals(AppThemeMode.System, restored.themeMode)
        assertFalse(restored.demoMode)
        assertEquals(0, restored.selectedTab)
        assertEquals(2, restored.notifyFilter)
    }

    private fun moduleFile(relativePath: String): File =
        File(relativePath).takeIf { it.exists() } ?: File("app/$relativePath")

    @Test
    fun localeManifestAndRootWiring_present() {
        val root = moduleFile("src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt").readText()
        assertTrue(root.contains("val uiState = rememberAppUiState()"))
        assertTrue(root.contains("lastHandledAccountRevision"))

        val manifest = moduleFile("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("""android:localeConfig="@xml/locales_config""""))

        val localesConfig = moduleFile("src/main/res/xml/locales_config.xml").readText()
        listOf("zh-CN", "zh-TW", "en", "ja", "ko").forEach { tag ->
            assertTrue("locales_config.xml must declare $tag", localesConfig.contains(tag))
        }
    }
}
