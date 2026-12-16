package com.muyao.wanzaihyperos.ui.about

/** Device values captured by the caller; this utility has no Android dependencies. */
data class DiagnosticSnapshot(
    val versionName: String,
    val versionCode: Long,
    val buildType: String,
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val apiLevel: Int,
    val soc: String,
    val screenDensity: Float,
    val densityBucket: String,
    val glassMode: String,
    val glassQuality: String,
    val languageTag: String,
    val animationsEnabled: Boolean,
    val reduceTransparency: Boolean,
    val recentErrors: List<DiagnosticError> = emptyList()
)

data class DiagnosticError(
    val category: String,
    val timestamp: Long,
    val httpStatus: Int?,
    val exceptionType: String?
)

/** Bounded, privacy-first diagnostic text formatter and structured error ring buffer. */
object DiagnosticBundle {
    val issueCategories: List<String> = listOf("动效/卡顿", "课表/教务", "学在城院/签到", "主题/液态玻璃", "其他")
    const val MAX_BUNDLE_CHARS = 8_000
    const val MAX_FIELD_CHARS = 160
    const val MAX_RECENT_ERRORS = 20

    private val allowedExceptionTypes = setOf(
        "IOException", "SocketTimeoutException", "UnknownHostException", "HttpException",
        "IllegalStateException", "IllegalArgumentException", "SecurityException", "RuntimeException"
    )
    private val ring = ArrayDeque<DiagnosticError>()

    /** Add only structured, allowlisted error metadata; arbitrary error messages are never accepted. */
    @Synchronized
    fun recordError(category: String, timestamp: Long, httpStatus: Int? = null, exceptionType: String? = null) {
        ring.addLast(
            DiagnosticError(
                category = safeCategory(category),
                timestamp = timestamp.coerceAtLeast(0L),
                httpStatus = httpStatus?.takeIf { it in 100..599 },
                exceptionType = exceptionType?.substringAfterLast('.').takeIf { it in allowedExceptionTypes }
            )
        )
        while (ring.size > MAX_RECENT_ERRORS) ring.removeFirst()
    }

    @Synchronized
    fun recentErrors(): List<DiagnosticError> = ring.toList()

    @Synchronized
    internal fun clearRecentErrorsForTest() {
        ring.clear()
    }

    fun sanitize(raw: String): String = sanitizeLimited(raw, MAX_FIELD_CHARS)

    private fun sanitizeLimited(value: String, limit: Int): String {
        if (limit <= 0) return ""
        var text = value
            // Cookie headers may contain multiple semicolon-separated cookies: discard the entire value.
            .replace(Regex("(?i)\\b(?:set-cookie|cookie)\\s*[:=][^\\r\\n]*"), "[Cookie已隐藏]")
            .replace(Regex("(?i)bearer\\s+[A-Za-z0-9._~+/=-]+"), "[已隐藏]")
            .replace(Regex("(?i)\"?(token|password|passwd|authorization|secret)\"?\\s*[:=]\\s*\"?[^\"\\s,;\\]}]+\"?"), "$1=[已隐藏]")
            .replace(Regex("(?i)(?:JSESSIONID\\s*[:=]\\s*)[^\\s,;\\\"}]+"), "JSESSIONID=[已隐藏]")
            .replace(Regex("(?<!\\d)\\d{8,12}(?!\\d)"), "[数字已隐藏]")
            .replace(Regex("[A-Za-z]:\\\\(?:\"[^\"]*\"|[^\\r\\n,;]+)"), "[路径已隐藏]")
            .replace(Regex("/(?:home|Users|data|storage|sdcard)(?:/[^\\s,;]*)*"), "[路径已隐藏]")
            .replace(Regex("[\\p{Cc}\\p{Cf}]"), " ")
            .replace(Regex("<[^>]*>"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        // Hide likely opaque credentials / long identifier-like strings without masking ordinary prose.
        text = text.replace(Regex("\\b(?=[A-Za-z0-9._-]{24,}\\b)(?=[A-Za-z0-9._-]*[A-Z])(?=[A-Za-z0-9._-]*[0-9])[A-Za-z0-9._-]+\\b"), "[已隐藏]")
        return text.take(limit)
    }

    fun build(snapshot: DiagnosticSnapshot?, category: String = "其他", symptom: String = ""): String {
        val chosenCategory = safeCategory(category)
        val output = StringBuilder()
        output.appendLine("问题分类：$chosenCategory")
        output.appendLine("问题描述：${sanitize(symptom)}")
        if (snapshot == null) return output.toString().take(MAX_BUNDLE_CHARS).trimEnd()

        output.appendLine()
        output.appendLine("设备诊断")
        output.appendLine("应用版本：${sanitize(snapshot.versionName)} (${snapshot.versionCode.coerceAtLeast(0)})")
        output.appendLine("构建类型：${sanitize(snapshot.buildType)}")
        output.appendLine("设备：${sanitize(snapshot.manufacturer)} ${sanitize(snapshot.model)}")
        output.appendLine("Android 版本：${sanitize(snapshot.androidRelease)} (API ${snapshot.apiLevel.coerceAtLeast(0)})")
        output.appendLine("SoC：${sanitize(snapshot.soc)}")
        output.appendLine("屏幕密度：${snapshot.screenDensity.takeIf { it.isFinite() && it >= 0f } ?: 0f} (${sanitize(snapshot.densityBucket)})")
        output.appendLine("玻璃模式：${sanitize(snapshot.glassMode)}；质量：${sanitize(snapshot.glassQuality)}")
        output.appendLine("语言：${sanitize(snapshot.languageTag)}")
        output.appendLine("系统动画：${if (snapshot.animationsEnabled) "开启" else "关闭"}；减少透明度：${if (snapshot.reduceTransparency) "开启" else "关闭"}")
        val errors = snapshot.recentErrors.takeLast(MAX_RECENT_ERRORS)
        if (errors.isNotEmpty()) {
            output.appendLine()
            output.appendLine("近期错误（仅结构化信息）")
            errors.forEach { error ->
                output.appendLine("- ${safeCategory(error.category)}；时间戳：${error.timestamp.coerceAtLeast(0L)}；HTTP：${error.httpStatus?.takeIf { it in 100..599 } ?: "无"}；异常：${error.exceptionType?.substringAfterLast('.')?.takeIf { it in allowedExceptionTypes } ?: "无"}")
            }
        }
        return output.toString().take(MAX_BUNDLE_CHARS).trimEnd()
    }

    private fun safeCategory(value: String): String = sanitizeLimited(value, 40).takeIf { it in issueCategories } ?: "其他"
}
