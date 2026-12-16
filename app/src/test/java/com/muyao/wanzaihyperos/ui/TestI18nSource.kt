package com.muyao.wanzaihyperos.ui

import com.muyao.wanzaihyperos.data.AppI18n
import java.io.File

/**
 * Resolves `AppI18n.s(R.string.<key>)` and `AppI18n.f(R.string.<key>, ...)` calls
 * in Kotlin source text back to their default `values/strings.xml` (zh-CN) string
 * literals so existing source-level guardrail tests keep verifying real user copy.
 */
internal object TestI18nSource {

    private val zhCnStrings: Map<String, String> by lazy {
        val candidates = listOf(
            File("src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml"),
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("Missing values/strings.xml from ${File(".").absolutePath}")
        AppI18n.parseStringsXml(file.readText(Charsets.UTF_8))
    }

    private val CALL_START_RE = Regex(
        """(?:com\.muyao\.wanzaihyperos\.data\.)?AppI18n\.(s|f)\s*\("""
    )
    private val RES_ID_RE = Regex(
        """^(?:com\.muyao\.wanzaihyperos\.)?R\.string\.([A-Za-z0-9_]+)$"""
    )
    private val FORMAT_SPEC_RE = Regex(
        """%(?:(\d+)\$)?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z%])"""
    )

    fun resolveZhCn(source: String): String {
        if ("AppI18n." !in source) return source
        var current = source
        repeat(6) {
            val next = resolvePass(current)
            if (next == current) return current
            current = next
        }
        return current
    }

    private fun resolvePass(src: String): String {
        val out = StringBuilder(src.length)
        var cursor = 0
        while (cursor < src.length) {
            val match = CALL_START_RE.find(src, cursor) ?: break
            val openParen = match.range.last
            val parsed = parseCallArgs(src, openParen)
            if (parsed == null) {
                out.append(src, cursor, match.range.last + 1)
                cursor = match.range.last + 1
                continue
            }
            val (rawArgs, afterCloseParen) = parsed
            val firstArg = rawArgs.firstOrNull()?.trim().orEmpty()
            val keyMatch = RES_ID_RE.matchEntire(firstArg)
            if (keyMatch == null) {
                out.append(src, cursor, match.range.last + 1)
                cursor = match.range.last + 1
                continue
            }
            val key = keyMatch.groupValues[1]
            val template = zhCnStrings[key]
                ?: throw IllegalStateException("Missing key $key in values/strings.xml")
            val kind = match.groupValues[1]
            val replacement = if (kind == "s" || rawArgs.size == 1) {
                "\"${escapeKotlinString(template)}\""
            } else {
                val resolvedArgs = rawArgs.drop(1).map { arg ->
                    resolveZhCn(arg).trim().replace(Regex("\\s+"), " ")
                }
                formatToKotlinTemplate(template, resolvedArgs)
            }
            out.append(src, cursor, match.range.first)
            out.append(replacement)
            cursor = afterCloseParen
        }
        if (cursor < src.length) {
            out.append(src, cursor, src.length)
        }
        return out.toString()
    }

    private fun formatToKotlinTemplate(template: String, args: List<String>): String {
        val sb = StringBuilder(template.length + 32)
        sb.append('"')
        var cursor = 0
        var seqIndex = 0
        for (m in FORMAT_SPEC_RE.findAll(template)) {
            if (m.range.first > cursor) {
                sb.append(escapeKotlinString(template.substring(cursor, m.range.first)))
            }
            val conv = m.groupValues[2]
            if (conv == "%") {
                sb.append('%')
            } else {
                val idx = m.groupValues[1].toIntOrNull()?.minus(1) ?: seqIndex++
                val arg = args.getOrNull(idx)
                if (arg != null) {
                    sb.append("\${").append(arg).append('}')
                } else {
                    sb.append(escapeKotlinString(m.value))
                }
            }
            cursor = m.range.last + 1
        }
        if (cursor < template.length) {
            sb.append(escapeKotlinString(template.substring(cursor)))
        }
        sb.append('"')
        return sb.toString()
    }

    private fun escapeKotlinString(text: String): String {
        val sb = StringBuilder(text.length + 8)
        for (ch in text) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '$' -> sb.append("\\$")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private sealed class ScanFrame {
        class Code(var depth: Int = 0) : ScanFrame()
        object Str : ScanFrame()
        object RawStr : ScanFrame()
    }

    private fun parseCallArgs(src: String, openParen: Int): Pair<List<String>, Int>? {
        val stack = ArrayList<ScanFrame>(4)
        stack.add(ScanFrame.Code(0))
        val args = ArrayList<String>(4)
        var argStart = openParen + 1
        var i = openParen + 1
        while (i < src.length) {
            val top = stack[stack.lastIndex]
            when (top) {
                is ScanFrame.Code -> {
                    val ch = src[i]
                    if (ch == '/' && i + 1 < src.length && src[i + 1] == '/') {
                        val nl = src.indexOf('\n', i + 2)
                        i = if (nl < 0) src.length else nl + 1
                        continue
                    }
                    if (ch == '/' && i + 1 < src.length && src[i + 1] == '*') {
                        val end = src.indexOf("*/", i + 2)
                        i = if (end < 0) src.length else end + 2
                        continue
                    }
                    if (ch == '"' && i + 2 < src.length && src[i + 1] == '"' && src[i + 2] == '"') {
                        stack.add(ScanFrame.RawStr)
                        i += 3
                        continue
                    }
                    if (ch == '"') {
                        stack.add(ScanFrame.Str)
                        i++
                        continue
                    }
                    if (ch == '\'') {
                        i++
                        if (i < src.length && src[i] == '\\') i += 2 else i++
                        if (i < src.length && src[i] == '\'') i++
                        continue
                    }
                    when (ch) {
                        '(', '[', '{' -> top.depth++
                        ']' -> if (top.depth > 0) top.depth--
                        '}' -> {
                            if (stack.size > 1 && top.depth == 0) {
                                stack.removeAt(stack.lastIndex)
                            } else if (top.depth > 0) {
                                top.depth--
                            }
                        }
                        ')' -> {
                            if (stack.size == 1 && top.depth == 0) {
                                val last = src.substring(argStart, i)
                                if (last.isNotBlank() || args.isNotEmpty()) {
                                    args.add(last)
                                }
                                return args to (i + 1)
                            } else if (top.depth > 0) {
                                top.depth--
                            }
                        }
                        ',' -> {
                            if (stack.size == 1 && top.depth == 0) {
                                args.add(src.substring(argStart, i))
                                argStart = i + 1
                            }
                        }
                    }
                    i++
                }
                is ScanFrame.Str -> {
                    val ch = src[i]
                    if (ch == '\\' && i + 1 < src.length) {
                        i += 2
                    } else if (ch == '"') {
                        stack.removeAt(stack.lastIndex)
                        i++
                    } else if (ch == '$' && i + 1 < src.length && src[i + 1] == '{') {
                        stack.add(ScanFrame.Code(0))
                        i += 2
                    } else {
                        i++
                    }
                }
                is ScanFrame.RawStr -> {
                    val ch = src[i]
                    if (ch == '"' && i + 2 < src.length && src[i + 1] == '"' && src[i + 2] == '"') {
                        stack.removeAt(stack.lastIndex)
                        i += 3
                    } else if (ch == '$' && i + 1 < src.length && src[i + 1] == '{') {
                        stack.add(ScanFrame.Code(0))
                        i += 2
                    } else {
                        i++
                    }
                }
            }
        }
        return null
    }
}
