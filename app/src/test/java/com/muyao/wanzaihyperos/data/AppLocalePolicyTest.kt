package com.muyao.wanzaihyperos.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLocalePolicyTest {

    @Test
    fun canonicalLanguageId_normalizesBcp47Variants() {
        assertEquals("zh-CN", AppLocalePolicy.canonicalLanguageId("zh-CN"))
        assertEquals("zh-CN", AppLocalePolicy.canonicalLanguageId("zh-Hans-CN"))
        assertEquals("zh-CN", AppLocalePolicy.canonicalLanguageId("zh_CN"))
        assertEquals("zh-CN", AppLocalePolicy.canonicalLanguageId("zh-SG"))
        assertEquals("zh-TW", AppLocalePolicy.canonicalLanguageId("zh-TW"))
        assertEquals("zh-TW", AppLocalePolicy.canonicalLanguageId("zh-Hant-TW"))
        assertEquals("zh-TW", AppLocalePolicy.canonicalLanguageId("zh-HK"))
        assertEquals("en", AppLocalePolicy.canonicalLanguageId("en"))
        assertEquals("en", AppLocalePolicy.canonicalLanguageId("en-US"))
        assertEquals("ja", AppLocalePolicy.canonicalLanguageId("ja-JP"))
        assertEquals("ko", AppLocalePolicy.canonicalLanguageId("ko-KR"))
        assertEquals("system", AppLocalePolicy.canonicalLanguageId("system"))
        assertEquals("system", AppLocalePolicy.canonicalLanguageId(null))
        assertEquals("system", AppLocalePolicy.canonicalLanguageId(""))
    }

    @Test
    fun resolveStartupLocaleTagToApply_avoidsRecreateLoopOnCanonicalTags() {
        assertNull(AppLocalePolicy.resolveStartupLocaleTagToApply("system", null))
        assertNull(AppLocalePolicy.resolveStartupLocaleTagToApply("system", "en-US"))
        assertNull(AppLocalePolicy.resolveStartupLocaleTagToApply("zh-CN", "zh-Hans-CN"))
        assertNull(AppLocalePolicy.resolveStartupLocaleTagToApply("zh-TW", "zh-Hant-TW"))
        assertNull(AppLocalePolicy.resolveStartupLocaleTagToApply("en", "en-US"))
        assertNull(AppLocalePolicy.resolveStartupLocaleTagToApply("ja", "ja-JP"))
        assertNull(AppLocalePolicy.resolveStartupLocaleTagToApply("ko", "ko-KR"))

        assertEquals("en", AppLocalePolicy.resolveStartupLocaleTagToApply("en", null))
        assertEquals("ja", AppLocalePolicy.resolveStartupLocaleTagToApply("ja", "zh-Hans-CN"))
        assertEquals("zh-TW", AppLocalePolicy.resolveStartupLocaleTagToApply("zh-TW", "zh-Hans-CN"))
    }

    @Test
    fun shouldUpdateSystemLocales_skipsNoOpAndClearsSystem() {
        assertFalse(AppLocalePolicy.shouldUpdateSystemLocales("system", null))
        assertTrue(AppLocalePolicy.shouldUpdateSystemLocales("system", "en-US"))
        assertFalse(AppLocalePolicy.shouldUpdateSystemLocales("en", "en-US"))
        assertTrue(AppLocalePolicy.shouldUpdateSystemLocales("en", null))
        assertTrue(AppLocalePolicy.shouldUpdateSystemLocales("ko", "ja-JP"))
    }
}
