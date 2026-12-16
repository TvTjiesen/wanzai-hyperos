package com.muyao.wanzaihyperos.data

import java.util.Locale

/**
 * Pure JVM policy for Android 13+ Per-App Language synchronization.
 *
 * Normalizes OS-canonicalized BCP-47 tags (e.g. `zh-Hans-CN`, `zh-Hant-TW`, `en-US`)
 * to the app's 5 supported language IDs (`zh-CN`, `zh-TW`, `en`, `ja`, `ko`) plus `system`
 * so startup sync never loops on Activity recreation.
 */
object AppLocalePolicy {

    val supportedLanguageIds: List<String> = listOf("zh-CN", "zh-TW", "en", "ja", "ko")

    fun canonicalLanguageId(bcp47Tag: String?): String {
        val raw = bcp47Tag?.trim()?.replace('_', '-')?.lowercase(Locale.ROOT).orEmpty()
        if (raw.isEmpty() || raw == "system") return "system"
        return when {
            raw == "zh" || raw.startsWith("zh-") -> {
                val parts = raw.split('-')
                if (parts.any { it == "hant" || it == "tw" || it == "hk" || it == "mo" }) {
                    "zh-TW"
                } else {
                    "zh-CN"
                }
            }
            raw == "en" || raw.startsWith("en-") -> "en"
            raw == "ja" || raw.startsWith("ja-") -> "ja"
            raw == "ko" || raw.startsWith("ko-") -> "ko"
            else -> "system"
        }
    }

    /**
     * Returns the BCP-47 language tag to apply to `LocaleManager.applicationLocales` on cold start,
     * or `null` if no write is required.
     */
    fun resolveStartupLocaleTagToApply(
        savedPrefId: String,
        systemAppLocaleTag: String?,
    ): String? {
        val target = canonicalLanguageId(savedPrefId)
        if (target == "system") return null
        val current = canonicalLanguageId(systemAppLocaleTag)
        if (!systemAppLocaleTag.isNullOrBlank() && current == target) return null
        return target
    }

    /**
     * Returns true when an explicit user selection should update `LocaleManager.applicationLocales`.
     */
    fun shouldUpdateSystemLocales(
        targetId: String,
        currentSystemTag: String?,
    ): Boolean {
        val target = canonicalLanguageId(targetId)
        if (target == "system") {
            return !currentSystemTag.isNullOrBlank()
        }
        return currentSystemTag.isNullOrBlank() || canonicalLanguageId(currentSystemTag) != target
    }
}
