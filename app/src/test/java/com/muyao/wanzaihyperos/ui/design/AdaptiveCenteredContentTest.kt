package com.muyao.wanzaihyperos.ui.design

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AdaptiveCenteredContentTest {
    @Test
    fun `centered content defaults to 760dp and secondary pages use it`() {
        val root = File(System.getProperty("user.dir"))
        val design = File(root, "app/src/main/java/com/muyao/wanzaihyperos/ui/design/AdaptivePaneLayout.kt").readText()
        assertTrue(design.contains("maxWidth: Dp = 760.dp"))
        assertTrue(design.contains("Modifier.widthIn(max = maxWidth).fillMaxWidth()"))

        listOf(
            "app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AppearancePage.kt",
            "app/src/main/java/com/muyao/wanzaihyperos/ui/main/pages/AccountsPage.kt",
            "app/src/main/java/com/muyao/wanzaihyperos/ui/about/AboutPage.kt",
            "app/src/main/java/com/muyao/wanzaihyperos/ui/about/FeedbackPage.kt",
        ).forEach { path ->
            assertTrue("$path should use WanzaiCenteredContent", File(root, path).readText().contains("WanzaiCenteredContent"))
        }
    }
}
