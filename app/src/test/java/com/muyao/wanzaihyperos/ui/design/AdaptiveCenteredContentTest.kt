package com.muyao.wanzaihyperos.ui.design

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AdaptiveCenteredContentTest {
    private fun appDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "src/main").exists()) cwd else File(cwd, "app")
    }

    /** Extracts the balanced trailing lambda `{ ... }` of the first matching call site. */
    private fun extractTrailingLambda(src: String, callPrefix: String): String {
        val startCall = src.indexOf(callPrefix)
        assertTrue("Expected call $callPrefix", startCall >= 0)
        // Skip balanced parentheses of call arguments if present
        var i = startCall + callPrefix.length - 1
        var parenDepth = 0
        if (src[i] == '(') {
            while (i < src.length) {
                when (src[i]) {
                    '(' -> parenDepth++
                    ')' -> {
                        parenDepth--
                        if (parenDepth == 0) {
                            i++
                            break
                        }
                    }
                }
                i++
            }
        }
        val openBrace = src.indexOf('{', i)
        assertTrue("Expected trailing lambda for $callPrefix", openBrace >= 0)
        var braceDepth = 0
        var j = openBrace
        while (j < src.length) {
            when (src[j]) {
                '{' -> braceDepth++
                '}' -> {
                    braceDepth--
                    if (braceDepth == 0) return src.substring(openBrace, j + 1)
                }
            }
            j++
        }
        throw AssertionError("Unbalanced braces for $callPrefix")
    }

    @Test
    fun `centered content defaults to 760dp and secondary pages wrap full body inside balanced block`() {
        val appDir = appDir()
        val design = File(appDir, "src/main/java/com/muyao/wanzaihyperos/ui/design/AdaptivePaneLayout.kt").readText()
        assertTrue(design.contains("maxWidth: Dp = 760.dp"))
        assertTrue(design.contains("Modifier.widthIn(max = maxWidth).fillMaxWidth()"))

        val about = File(appDir, "src/main/java/com/muyao/wanzaihyperos/ui/about/AboutPage.kt").readText()
        val accounts = File(appDir, "src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AccountsPage.kt").readText()
        val feedback = File(appDir, "src/main/java/com/muyao/wanzaihyperos/ui/about/FeedbackPage.kt").readText()
        val appearance = File(appDir, "src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt").readText()

        listOf(about, accounts, feedback, appearance).forEach { src ->
            assertTrue(src.contains("WanzaiCenteredContent"))
        }

        val aboutBlock = extractTrailingLambda(about, "WanzaiCenteredContent(")
        assertTrue(aboutBlock.contains("Column(Modifier.fillMaxWidth())"))
        assertTrue("AboutPage cards must stay inside WanzaiCenteredContent", aboutBlock.contains("FlushCard") && aboutBlock.contains("i18n_app_0016"))

        val accountsBlock = extractTrailingLambda(accounts, "WanzaiCenteredContent(")
        assertTrue(accountsBlock.contains("Column(Modifier.fillMaxWidth())"))
        assertTrue("AccountsPage PaperCard must stay inside WanzaiCenteredContent", accountsBlock.contains("PaperCard"))
        assertTrue("AccountsPage logout must stay inside WanzaiCenteredContent", accountsBlock.contains("action_logout"))
    }

    @Test
    fun `audit regressions stay fixed across timetable notify and haptics`() {
        val appDir = appDir()
        val timetable = File(appDir, "src/main/java/com/muyao/wanzaihyperos/ui/main/pages/TimetableSectionPage.kt").readText()
        assertTrue(timetable.contains("jwState is ListState.Content"))
        assertTrue(timetable.contains("TransformOrigin(0f, 0f)"))

        val notify = File(appDir, "src/main/java/com/muyao/wanzaihyperos/ui/main/pages/NotifySectionPage.kt").readText()
        assertFalse("NotifySectionPage must never hardcode zju.edu.cn", notify.contains("zju.edu.cn"))
        assertTrue(notify.contains("PortalBroadcastParser.plainText"))
        assertTrue(notify.contains("var dualActionSelection by remember(broadcastOwner)"))
        assertTrue(notify.contains("is ListState.SessionExpired -> AppI18n.s(R.string.i18n_main_0269)"))

        val haptics = File(appDir, "src/main/java/com/muyao/wanzaihyperos/ui/design/Haptics.kt").readText()
        assertFalse(haptics.contains("FLAG_IGNORE_GLOBAL_SETTING"))
    }
}
