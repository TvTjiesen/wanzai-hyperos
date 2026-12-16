package com.muyao.wanzaihyperos.data.zy

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZyFirstLoginSyncTest {

    @Test
    fun `first real unified login prompts once`() {
        assertTrue(
            ZyFirstLoginSync.shouldPromptAfterLogin(
                demoMode = false,
                skipped = false,
                alreadyPrompted = false,
            ),
        )
    }

    @Test
    fun `demo mode, skip login, and repeat sessions do not prompt`() {
        assertFalse(
            ZyFirstLoginSync.shouldPromptAfterLogin(
                demoMode = true,
                skipped = false,
                alreadyPrompted = false,
            ),
        )
        assertFalse(
            ZyFirstLoginSync.shouldPromptAfterLogin(
                demoMode = false,
                skipped = true,
                alreadyPrompted = false,
            ),
        )
        assertFalse(
            ZyFirstLoginSync.shouldPromptAfterLogin(
                demoMode = false,
                skipped = false,
                alreadyPrompted = true,
            ),
        )
    }

    @Test
    fun `official login url matches verified ZyEngine endpoint`() {
        assertEquals(
            "https://livemobileapp.hzcu.edu.cn/#/pages/liveCourse/index?tenant_code=21",
            ZyFirstLoginSync.LOGIN_URL,
        )
        assertTrue(ZyFirstLoginSync.LOGIN_URL.startsWith(ZyEngine.BASE))
        assertTrue(ZyFirstLoginSync.LOGIN_URL.endsWith("tenant_code=${ZyEngine.TENANT}"))
    }

    @Test
    fun `WanzaiRoot and UiPrefs wire option A cleanly without cookie injection`() {
        val root = File("src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt").readText()
        val prefs = File("src/main/java/com/muyao/wanzaihyperos/data/UiPrefs.kt").readText()

        assertTrue("WanzaiRoot must gate prompt via ZyFirstLoginSync.shouldPromptAfterLogin", root.contains("ZyFirstLoginSync.shouldPromptAfterLogin"))
        assertTrue("WanzaiRoot must open official ZyFirstLoginSync.LOGIN_URL in WebShellPage", root.contains("ZyFirstLoginSync.LOGIN_URL"))
        assertTrue("WanzaiRoot must reset zyFirstSyncPrompted on logout", root.contains("UiPrefs.saveZyFirstSyncPrompted(false)"))
        assertFalse("WanzaiRoot must never inject cookies into CookieManager", root.contains("CookieManager"))
        assertFalse("WanzaiRoot must never call setCookie", root.contains("setCookie("))

        assertTrue("UiPrefs must persist zy_first_sync_prompted", prefs.contains("zy_first_sync_prompted"))
        assertTrue("UiPrefs must expose saveZyFirstSyncPrompted", prefs.contains("fun saveZyFirstSyncPrompted("))
    }
}
