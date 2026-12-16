package com.muyao.wanzaihyperos.ui.szty

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SztyWebLoginTest {
    private val token = "SPORT_API_abcXYZ"

    @Test fun allowedOfficialSubdomainsOnly() {
        listOf("ty.hzcu.edu.cn", "ca.hzcu.edu.cn", "identity.hzcu.edu.cn").forEach {
            assertEquals(true, isAllowedSztyLoginHost(it))
        }
        listOf("evil.com", "ty.hzcu.edu.cn.evil.com", "", null).forEach {
            assertEquals(false, isAllowedSztyLoginHost(it))
        }
    }

    @Test fun extractsHeaderAndVerifiedJsonBody() {
        val result = extractSztyCredential(token, """{"token":"$token","userId":80000}""", null)
        assertEquals(token, result.token)
        assertEquals(80000, result.userId)
    }

    @Test fun extractsStorageAndUniAppEnvelope() {
        val fromStorage = extractSztyCredential(null, null, """{"authorization":"$token","stuId":80001}""")
        assertEquals(token, fromStorage.token)
        assertEquals(80001, fromStorage.userId)
        val envelope = extractSztyCredential(null, """{"statusCode":1,"obj":{"token":"$token","userId":80000}}""", null)
        assertEquals(80000, envelope.userId)
    }

    @Test fun rejectsMissingInvalidAndStudentId() {
        assertNull(extractSztyCredential(null, null, null).token)
        assertNull(extractSztyCredential(token, null, null).userId)
        assertNull(extractSztyCredential(null, """{"token":"$token","userId":20250000}""", null).userId)
        assertNull(extractSztyCredential(null, """{"token":"$token","userId":0}""", null).userId)
        val split = extractSztyCredential(token, """{"userId":80005}""", null)
        assertEquals(token, split.token)
        assertEquals(80005, split.userId)
    }
}
