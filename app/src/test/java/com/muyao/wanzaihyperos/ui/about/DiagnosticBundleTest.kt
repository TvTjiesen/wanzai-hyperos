package com.muyao.wanzaihyperos.ui.about

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

class DiagnosticBundleTest {
    private val sample = DiagnosticSnapshot(
        versionName = "1.2.3", versionCode = 12L, buildType = "debug",
        manufacturer = "Example", model = "Model X", androidRelease = "15",
        apiLevel = 35, soc = "Test SoC", screenDensity = 2.75f,
        densityBucket = "xxhdpi", glassMode = "折射", glassQuality = "高",
        languageTag = "zh-CN", animationsEnabled = true, reduceTransparency = false
    )

    @Test fun formatsCategoryAndSymptomAndSnapshot() {
        val result = DiagnosticBundle.build(sample, "动效/卡顿", "页面卡顿")
        assertTrue(result.contains("动效/卡顿"))
        assertTrue(result.contains("页面卡顿"))
        assertTrue(result.contains("1.2.3"))
        assertTrue(result.contains("12"))
        assertTrue(result.contains("debug"))
        assertTrue(result.contains("Example Model X"))
        assertTrue(result.contains("Android 版本：15 (API 35)"))
        assertTrue(result.contains("Test SoC"))
        assertTrue(result.contains("2.75 (xxhdpi)"))
        assertTrue(result.contains("折射"))
        assertTrue(result.contains("高"))
        assertTrue(result.contains("zh-CN"))
        assertTrue(result.contains("系统动画：开启"))
        assertTrue(result.contains("减少透明度：关闭"))
    }

    @Test fun nullSnapshotOmitsDeviceDiagnostics() {
        val result = DiagnosticBundle.build(null, symptom = "无法启动")
        assertTrue(result.contains("无法启动"))
        assertFalse(result.contains("设备诊断"))
        assertFalse(result.contains("Android 版本"))
    }

    @Test fun sanitizesSecretsPathsAndControlCharactersFromEveryString() {
        val secret = "SYNTHETIC_SECRET_7f1a9bcdef0123456789"
        val dirty = sample.copy(
            versionName = "1.0 $secret", manufacturer = "C:\\Users\\synthetic\\private",
            model = "Phone\nInjected", soc = "Bearer abc.def.ghi", languageTag = "zh-CN"
        )
        val result = DiagnosticBundle.build(dirty, "其他", "at /home/synthetic $secret\u0000")
        assertFalse(result.contains(secret))
        assertFalse(result.contains("C:\\Users"))
        assertFalse(result.contains("/home/synthetic"))
        assertFalse(result.contains("Phone\nInjected"))
        assertTrue(result.contains("Phone Injected"))
        assertFalse(result.contains("abc.def.ghi"))
    }

    @Test fun categoryMustBeOneOfPublishedChoicesAndOutputIsBounded() {
        assertEquals(listOf("动效/卡顿", "课表/教务", "学在城院/签到", "主题/液态玻璃", "其他"), DiagnosticBundle.issueCategories)
        DiagnosticBundle.issueCategories.forEach { assertTrue(DiagnosticBundle.build(null, it).contains(it)) }
        val result = DiagnosticBundle.build(sample, "<script>secret</script>", "x".repeat(20_000))
        assertFalse(result.contains("<script>"))
        assertTrue(result.length <= DiagnosticBundle.MAX_BUNDLE_CHARS)
    }

    @Test fun sanitizerRedactsFormsJsonCookiesAndMixedCaseSensitiveData() {
        val source = "PASSWORD=pass123&ToKeN:abc123 {\"password\":\"json-secret\",\"token\":\"json-token\"} " +
            "Cookie: first=alpha; JSESSIONID=session-secret; second=omega\n" +
            "sEt-CoOkIe: one=1; two=2; JSESSIONID=another-secret\n" +
            "JSESSIONID=standalone-secret SYNTHETIC_ID_${"7".repeat(8)}"
        val cleaned = DiagnosticBundle.sanitize(source)
        listOf("pass123", "abc123", "json-secret", "json-token", "alpha", "session-secret", "omega", "another-secret", "standalone-secret", "7".repeat(8)).forEach {
            assertFalse("leaked: $it in $cleaned", cleaned.contains(it))
        }
    }

    @Test fun sanitizerRedactsWindowsPathsWithSpacesAndDataUserPaths() {
        val cleaned = DiagnosticBundle.sanitize("C:\\Users\\synthetic user\\private file.txt /data/user/0/com.example/private.db")
        assertFalse(cleaned.contains("C:\\Users"))
        assertFalse(cleaned.contains("synthetic user"))
        assertFalse(cleaned.contains("/data/user/"))
        assertFalse(cleaned.contains("private.db"))
    }

    @Test fun diagnosticErrorAllowsOnlySafeStructuredFieldsAndRingIsBounded() {
        DiagnosticBundle.clearRecentErrorsForTest()
        repeat(DiagnosticBundle.MAX_RECENT_ERRORS + 8) { index ->
            DiagnosticBundle.recordError("动效/卡顿", index.toLong(), 500, "java.io.IOException")
        }
        val errors = DiagnosticBundle.recentErrors()
        assertTrue(errors.size <= DiagnosticBundle.MAX_RECENT_ERRORS)
        assertEquals((8L until 8L + DiagnosticBundle.MAX_RECENT_ERRORS).toList(), errors.map { it.timestamp })
        assertTrue(errors.all { it.category == "动效/卡顿" && it.exceptionType == "IOException" && it.httpStatus == 500 })
        val output = DiagnosticBundle.build(sample.copy(recentErrors = errors))
        assertFalse(output.contains("secret message"))
    }

    @Test fun errorBufferDropsInvalidStatusAndExceptionTypes() {
        DiagnosticBundle.clearRecentErrorsForTest()
        DiagnosticBundle.recordError("非法类别", -1L, 999, "com.example.SecretException")
        val error = DiagnosticBundle.recentErrors().last()
        assertEquals("其他", error.category)
        assertEquals(0L, error.timestamp)
        assertEquals(null, error.httpStatus)
        assertEquals(null, error.exceptionType)
    }
}
