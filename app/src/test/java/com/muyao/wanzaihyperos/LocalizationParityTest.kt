package com.muyao.wanzaihyperos

import com.muyao.wanzaihyperos.data.AppI18n
import com.muyao.wanzaihyperos.ui.SourceScan
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guardrail verifying complete 5-language localization parity across main and demo
 * string resources (zh-CN, zh-TW, en, ja, ko), format-specifier safety, non-empty
 * translations, and absence of leftover inline Chinese UI literals in active UI files.
 */
class LocalizationParityTest {

    private fun resRoot(variant: String): File {
        val candidates = listOf(
            File("src/$variant/res"),
            File("app/src/$variant/res"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Missing src/$variant/res from ${File(".").absolutePath}")
    }

    private fun mainJavaUiRoot(): File {
        val candidates = listOf(
            File("src/main/java/com/muyao/wanzaihyperos/ui"),
            File("app/src/main/java/com/muyao/wanzaihyperos/ui"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Missing ui source dir from ${File(".").absolutePath}")
    }

    private val mainLocales = listOf(
        "values",
        "values-b+zh+Hans",
        "values-zh-rTW",
        "values-en",
        "values-ja",
        "values-ko",
    )

    private val demoLocales = listOf(
        "values",
        "values-zh-rTW",
        "values-en",
        "values-ja",
        "values-ko",
    )

    private val FORMAT_SPEC_RE = Regex("""%(?:(\d+)\$)?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z%])""")
    private val HAN_RE = Regex("""[\u4E00-\u9FFF]""")

    private fun loadStrings(root: File, dir: String): Map<String, String> {
        val file = File(root, "$dir/strings.xml")
        assertTrue("Missing $dir/strings.xml at ${file.path}", file.isFile)
        return AppI18n.parseStringsXml(file.readText(Charsets.UTF_8))
    }

    private fun extractFormatSignature(value: String): Map<Int, Char> {
        val map = LinkedHashMap<Int, Char>()
        var seq = 1
        for (m in FORMAT_SPEC_RE.findAll(value)) {
            val conv = m.groupValues[2].single()
            if (conv == '%') continue
            val idx = m.groupValues[1].toIntOrNull() ?: seq++
            map[idx] = conv.lowercaseChar()
        }
        return map
    }

    @Test
    fun `all 6 main strings files have 100 percent key and format-specifier parity`() {
        val root = resRoot("main")
        val base = loadStrings(root, "values")
        assertTrue("Expected full main i18n catalog (>2000 keys), got ${base.size}", base.size >= 2000)

        val problems = ArrayList<String>()
        for (locale in mainLocales.drop(1)) {
            val localized = loadStrings(root, locale)
            val missing = base.keys - localized.keys
            val extra = localized.keys - base.keys
            if (missing.isNotEmpty()) {
                problems.add("$locale missing ${missing.size} keys: ${missing.take(10)}")
            }
            if (extra.isNotEmpty()) {
                problems.add("$locale has ${extra.size} extra keys: ${extra.take(10)}")
            }
            for ((key, baseVal) in base) {
                val locVal = localized[key] ?: continue
                if (baseVal.isNotBlank() && locVal.isBlank()) {
                    problems.add("$locale/$key is blank")
                }
                val baseSig = extractFormatSignature(baseVal)
                val locSig = extractFormatSignature(locVal)
                if (baseSig != locSig) {
                    problems.add("$locale/$key format mismatch: base=$baseSig loc=$locSig")
                }
            }
        }
        assertTrue("Localization parity errors (${problems.size}):\n${problems.take(25).joinToString("\n")}", problems.isEmpty())
    }

    @Test
    fun `all 5 demo strings files define localized app_name`() {
        val root = resRoot("demo")
        for (locale in demoLocales) {
            val map = loadStrings(root, locale)
            val appName = map["app_name"]
            assertTrue("demo/$locale missing non-blank app_name", !appName.isNullOrBlank())
        }
    }

    @Test
    fun `translations in en ko ja zh-TW are genuinely localized`() {
        val root = resRoot("main")
        val base = loadStrings(root, "values")
        val en = loadStrings(root, "values-en")
        val ko = loadStrings(root, "values-ko")
        val ja = loadStrings(root, "values-ja")
        val tw = loadStrings(root, "values-zh-rTW")

        // English and Korean strings should not contain untranslated CJK Han characters.
        val enHan = en.entries.filter { HAN_RE.containsMatchIn(it.value) }.map { "${it.key}=${it.value}" }
        assertTrue("English locale still contains CJK Han (${enHan.size}): ${enHan.take(15)}", enHan.isEmpty())

        val koHan = ko.entries.filter { HAN_RE.containsMatchIn(it.value) }.map { "${it.key}=${it.value}" }
        assertTrue("Korean locale still contains CJK Han (${koHan.size}): ${koHan.take(15)}", koHan.isEmpty())

        val hanBaseKeys = base.entries.filter { HAN_RE.containsMatchIn(it.value) }.map { it.key }
        val jaChanged = hanBaseKeys.count { ja[it] != base[it] }
        assertTrue(
            "Japanese locale changed too few CJK entries: $jaChanged / ${hanBaseKeys.size}",
            jaChanged * 100 >= hanBaseKeys.size * 70,
        )
        val twChanged = hanBaseKeys.count { tw[it] != base[it] }
        assertTrue(
            "Traditional Chinese locale changed too few entries: $twChanged / ${hanBaseKeys.size}",
            twChanged >= 500,
        )
    }

    @Test
    fun `active ui files do not leave untranslated inline Chinese literals in user-facing UI calls`() {
        val uiRoot = mainJavaUiRoot()
        val exemptRelativePaths = setOf(
            "main/pages/AccessibilityPage.kt",
            "messages/MessagesPage.kt",
            "mine/MinePage.kt",
            "main/pages/LanguageSettingsPage.kt",
        )
        val uiCallLiteralRe = Regex(
            """(?:\bText\s*\(\s*|(?:label|title|subtitle|contentDescription|placeholder|paneTitle|confirm|dismiss)\s*=\s*)"([^"\\]*(?:\\.[^"\\]*)*)"""",
        )
        val hits = ArrayList<String>()
        uiRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .sortedBy { it.path }
            .forEach { file ->
                val rel = file.relativeTo(uiRoot).invariantSeparatorsPath
                if (rel in exemptRelativePaths) return@forEach
                val stripped = SourceScan.stripComments(file.readText(Charsets.UTF_8))
                for (m in uiCallLiteralRe.findAll(stripped)) {
                    val literal = m.groupValues[1]
                    if (HAN_RE.containsMatchIn(literal)) {
                        val line = stripped.substring(0, m.range.first).count { it == '\n' } + 1
                        hits.add("$rel:$line -> \"$literal\"")
                    }
                }
            }
        assertTrue(
            "Found untranslated inline Chinese literals in active UI (${hits.size}):\n${hits.take(25).joinToString("\n")}",
            hits.isEmpty(),
        )
    }
}
