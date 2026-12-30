package com.muyao.wanzaihyperos.ui.design

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AdaptiveCenteredContentTest {
    @Test
    fun `centered content defaults to 760dp and secondary pages use it`() {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val appDir = if (File(cwd, "src/main").exists()) cwd else File(cwd, "app")
        val design = File(appDir, "src/main/java/com/muyao/wanzaihyperos/ui/design/AdaptivePaneLayout.kt").readText()
        assertTrue(design.contains("maxWidth: Dp = 760.dp"))
        assertTrue(design.contains("Modifier.widthIn(max = maxWidth).fillMaxWidth()"))

        listOf(
            "src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt",
            "src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AccountsPage.kt",
            "src/main/java/com/muyao/wanzaihyperos/ui/about/AboutPage.kt",
            "src/main/java/com/muyao/wanzaihyperos/ui/about/FeedbackPage.kt",
        ).forEach { path ->
            assertTrue("$path should use WanzaiCenteredContent", File(appDir, path).readText().contains("WanzaiCenteredContent"))
        }
    }
}
