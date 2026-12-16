package com.muyao.wanzaihyperos.data

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppI18nStaticInitGuardTest {

    private fun mainJavaDir(): File {
        val candidates = listOf(
            File("src/main/java"),
            File("app/src/main/java"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate app/src/main/java from ${File(".").absolutePath}")
    }

    @Test
    fun noTopLevelStaticValCallsAppI18nDuringClinit() {
        val declRe = Regex("""^(?:(?:private|internal|public)\s+)?(?:val|var)\s+\w+.*=""")
        val getterRe = Regex("""\bget\(\)\s*=""")
        val violations = mutableListOf<String>()

        mainJavaDir().walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val lines = file.readLines(Charsets.UTF_8)
                for (i in lines.indices) {
                    val line = lines[i]
                    if (!declRe.containsMatchIn(line) || getterRe.containsMatchIn(line)) continue
                    var depth = 0
                    val limit = minOf(i + 60, lines.size)
                    for (j in i until limit) {
                        val cur = lines[j]
                        if ("AppI18n." in cur) {
                            violations += "${file.name}:${i + 1}: ${line.trim()}"
                            break
                        }
                        depth += cur.count { it == '(' || it == '[' || it == '{' } -
                            cur.count { it == ')' || it == ']' || it == '}' }
                        if (j > i && depth <= 0) break
                    }
                }
            }

        assertTrue(
            "Top-level static val/var calling AppI18n freezes locale and risks <clinit> crash before AppI18n.bind():\n" +
                violations.joinToString("\n"),
            violations.isEmpty(),
        )
    }

    @Test
    fun mainActivityBindsAppI18nBeforeUiPrefsLoad() {
        val mainActivity = File(mainJavaDir(), "com/muyao/wanzaihyperos/MainActivity.kt")
        val src = mainActivity.readText(Charsets.UTF_8)
        val onCreateStart = src.indexOf("override fun onCreate(")
        assertTrue("MainActivity.onCreate not found", onCreateStart >= 0)
        val body = src.substring(onCreateStart)
        val bindIndex = body.indexOf("AppI18n.bind(this)")
        val prefsIndex = body.indexOf("UiPrefs.load(this)")
        assertTrue("AppI18n.bind(this) missing in MainActivity.onCreate", bindIndex >= 0)
        assertTrue("UiPrefs.load(this) missing in MainActivity.onCreate", prefsIndex >= 0)
        assertTrue(
            "AppI18n.bind(this) must execute before UiPrefs.load(this) in MainActivity.onCreate",
            bindIndex < prefsIndex,
        )
    }
}
