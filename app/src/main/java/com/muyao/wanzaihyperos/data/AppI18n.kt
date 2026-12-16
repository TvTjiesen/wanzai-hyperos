package com.muyao.wanzaihyperos.data

import android.content.Context
import android.content.res.Resources
import androidx.annotation.StringRes
import com.muyao.wanzaihyperos.R
import java.io.File
import java.lang.reflect.Modifier
import java.util.Locale

/**
 * Process-wide localization helper backed by Android [Resources] (so every resource is
 * directly referenced via `R.string.*` and retained by AGP resource shrinking) with a
 * deterministic pure-JVM fallback that parses `values/strings.xml` for host unit tests.
 */
object AppI18n {
    @Volatile
    private var appResources: Resources? = null

    fun bind(context: Context) {
        appResources = context.resources
    }

    internal fun resetForTest() {
        appResources = null
    }

    fun s(@StringRes id: Int): String {
        val res = appResources
        if (res != null) return res.getString(id)
        return jvmDefaultStrings[id]
            ?: error("Missing string resource id=$id in values/strings.xml")
    }

    fun f(@StringRes id: Int, vararg args: Any?): String {
        val res = appResources
        if (res != null) return res.getString(id, *args)
        val template = jvmDefaultStrings[id]
            ?: error("Missing string resource id=$id in values/strings.xml")
        return String.format(Locale.ROOT, template, *args)
    }

    private val jvmDefaultStrings: Map<Int, String> by lazy { loadJvmDefaultStrings() }

    private fun loadJvmDefaultStrings(): Map<Int, String> {
        val xmlFile = locateDefaultStringsXml() ?: return emptyMap()
        val byName = parseStringsXml(xmlFile.readText(Charsets.UTF_8))
        val byId = HashMap<Int, String>(byName.size * 2)
        for (field in R.string::class.java.fields) {
            if (field.type == Int::class.javaPrimitiveType && Modifier.isStatic(field.modifiers)) {
                val value = byName[field.name] ?: continue
                byId[field.getInt(null)] = value
            }
        }
        return byId
    }

    private fun locateDefaultStringsXml(): File? {
        val candidates = listOf(
            File("src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml"),
        )
        return candidates.firstOrNull { it.isFile }
    }

    private val STRING_TAG_RE = Regex(
        """<string\b[^>]*\bname\s*=\s*"([^"]+)"[^>]*>([\s\S]*?)</string>"""
    )

    internal fun parseStringsXml(xml: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (m in STRING_TAG_RE.findAll(xml)) {
            val name = m.groupValues[1]
            val raw = m.groupValues[2]
            out[name] = decodeAndroidXmlString(raw)
        }
        return out
    }

    internal fun decodeAndroidXmlString(raw: String): String {
        val xmlDecoded = decodeXmlEntities(raw)
        val sb = StringBuilder(xmlDecoded.length)
        var i = 0
        var inQuotes = false
        while (i < xmlDecoded.length) {
            val ch = xmlDecoded[i]
            if (ch == '\\' && i + 1 < xmlDecoded.length) {
                val next = xmlDecoded[i + 1]
                when (next) {
                    'n' -> { sb.append('\n'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    '\'' -> { sb.append('\''); i += 2 }
                    '"' -> { sb.append('"'); i += 2 }
                    '\\' -> { sb.append('\\'); i += 2 }
                    '@' -> { sb.append('@'); i += 2 }
                    '?' -> { sb.append('?'); i += 2 }
                    'u' -> {
                        if (i + 5 < xmlDecoded.length) {
                            val code = xmlDecoded.substring(i + 2, i + 6).toIntOrNull(16)
                            if (code != null) {
                                sb.append(code.toChar())
                                i += 6
                            } else {
                                sb.append(next)
                                i += 2
                            }
                        } else {
                            sb.append(next)
                            i += 2
                        }
                    }
                    else -> { sb.append(next); i += 2 }
                }
            } else if (ch == '"') {
                inQuotes = !inQuotes
                i += 1
            } else {
                sb.append(ch)
                i += 1
            }
        }
        return sb.toString()
    }

    private val NUMERIC_ENTITY_RE = Regex("""&#(x[0-9a-fA-F]+|[0-9]+);""")

    private fun decodeXmlEntities(s: String): String {
        val numericReplaced = NUMERIC_ENTITY_RE.replace(s) { m ->
            val token = m.groupValues[1]
            val cp = if (token.startsWith("x", ignoreCase = true)) {
                token.substring(1).toIntOrNull(16)
            } else {
                token.toIntOrNull(10)
            }
            if (cp != null) String(Character.toChars(cp)) else m.value
        }
        return numericReplaced
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&amp;", "&")
    }
}
