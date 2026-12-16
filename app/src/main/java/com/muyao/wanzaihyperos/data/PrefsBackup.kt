package com.muyao.wanzaihyperos.data

import org.json.JSONObject
import com.muyao.wanzaihyperos.R

/** Only portable UI preferences; never credentials, school records, image paths or reminder schedules. */
object PrefsBackup {
    const val VERSION = 2
    const val MAX_BYTES = 64 * 1024
    private val labels
        get() = linkedMapOf(
            "theme" to AppI18n.s(R.string.i18n_data_0027), "background" to AppI18n.s(R.string.i18n_data_0028), "glass" to AppI18n.s(R.string.i18n_data_0029),
            "container_style" to AppI18n.s(R.string.i18n_data_0030), "home_density" to AppI18n.s(R.string.i18n_data_0031), "home_modules" to AppI18n.s(R.string.i18n_data_0032),
            "apps_web_collapsed" to AppI18n.s(R.string.i18n_data_0033), "timetable_grid" to AppI18n.s(R.string.i18n_data_0034),
            "wallpaper_preset" to AppI18n.s(R.string.i18n_data_0035), "wallpaper_dim" to AppI18n.s(R.string.i18n_data_0036), "wallpaper_soft" to AppI18n.s(R.string.i18n_data_0037),
            "glass_opacity" to AppI18n.s(R.string.i18n_data_0038), "reduce_motion" to AppI18n.s(R.string.i18n_data_0039),
            "reduce_transparency" to AppI18n.s(R.string.i18n_data_0040), "high_contrast" to AppI18n.s(R.string.i18n_data_0041),
        )
    private val enums = mapOf(
        "theme" to setOf("System", "Light", "Dark"),
        "background" to setOf("porcelain", "cream", "mist", "sakura", "lake"),
        "glass" to setOf("liquid", "frost", "off"),
        "container_style" to setOf("designed", "bare"),
        "home_density" to setOf("comfortable", "compact"),
        "wallpaper_preset" to setOf("auto", "morning", "dusk", "night", "slate", "aurora", "blossom"),
    )
    private val booleans = setOf("apps_web_collapsed", "timetable_grid", "reduce_motion", "reduce_transparency", "high_contrast")
    private val ranges = mapOf("wallpaper_dim" to 0..80, "wallpaper_soft" to 0..100, "glass_opacity" to 0..100)
    private val modules = listOf("courses", "rollcall", "todos", "szty")
    data class Preview(val lines: List<Pair<String, String>>, val raw: JSONObject)
    var lastError: String? = null
        private set

    fun export(): String {
        val values = JSONObject().apply {
            put("theme", UiPrefs.themeModeName); put("background", UiPrefs.backgroundPreset)
            put("glass", UiPrefs.glassMode); put("container_style", UiPrefs.containerStyle)
            put("home_density", UiPrefs.homeDensity); put("home_modules", modules.filter { it in UiPrefs.homeModules }.joinToString(","))
            put("apps_web_collapsed", UiPrefs.appsWebCollapsed); put("timetable_grid", UiPrefs.timetableGrid)
            if (UiPrefs.wallpaperPreset != "album") put("wallpaper_preset", UiPrefs.wallpaperPreset)
            put("wallpaper_dim", UiPrefs.wallpaperDim); put("wallpaper_soft", UiPrefs.wallpaperSoft)
            put("glass_opacity", UiPrefs.glassOpacity); put("reduce_motion", UiPrefs.reduceMotion)
            put("reduce_transparency", UiPrefs.reduceTransparency); put("high_contrast", UiPrefs.highContrastOverride)
        }
        return JSONObject().put("version", VERSION).put("savedAt", System.currentTimeMillis()).put("values", values).toString(2)
    }

    fun parse(text: String): Preview? {
        lastError = null
        if (text.toByteArray(Charsets.UTF_8).size > MAX_BYTES) return reject(AppI18n.s(R.string.i18n_data_0042))
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return reject(AppI18n.s(R.string.i18n_data_0043))
        val version = root.opt("version")
        if (version !is Number || version.toDouble() != version.toInt().toDouble() || version.toInt() !in 1..VERSION) return reject(AppI18n.s(R.string.i18n_data_0044))
        val raw = root.optJSONObject("values") ?: return reject(AppI18n.s(R.string.i18n_data_0045))
        val safe = JSONObject()
        labels.keys.filter { raw.has(it) }.forEach { safe.put(it, raw.get(it)) }
        val error = validate(safe)
        if (error != null) return reject(error)
        return Preview(labels.keys.filter { safe.has(it) }.map { labels.getValue(it) to display(it, safe.get(it)) }, safe)
    }

    private fun reject(message: String): Preview? { lastError = message; return null }
    private fun validate(values: JSONObject): String? {
        if (labels.keys.none { values.has(it) }) return AppI18n.s(R.string.i18n_data_0046)
        labels.keys.filter { values.has(it) }.forEach { key ->
            val value = values.get(key)
            val valid = when {
                key in enums -> value is String && value in enums.getValue(key)
                key in booleans -> value is Boolean
                key in ranges -> value is Number && value.toDouble() == value.toInt().toDouble() && value.toInt() in ranges.getValue(key)
                key == "home_modules" -> value is String && value.split(',').let { ids -> ids.isNotEmpty() && ids.all { it in modules } && ids.distinct().size == ids.size }
                else -> false
            }
            if (!valid) return AppI18n.f(R.string.i18n_data_0047, labels.getValue(key))
        }
        return null
    }
    private fun display(key: String, value: Any): String = when (key) {
        "theme" -> mapOf("System" to AppI18n.s(R.string.i18n_data_0048), "Light" to AppI18n.s(R.string.i18n_data_0049), "Dark" to AppI18n.s(R.string.i18n_data_0050))[value] ?: value.toString()
        "glass" -> mapOf("liquid" to AppI18n.s(R.string.i18n_data_0051), "frost" to AppI18n.s(R.string.i18n_data_0052), "off" to AppI18n.s(R.string.i18n_data_0053))[value] ?: value.toString()
        "container_style" -> if (value == "bare") AppI18n.s(R.string.i18n_data_0054) else AppI18n.s(R.string.i18n_data_0055)
        "home_density" -> if (value == "compact") AppI18n.s(R.string.i18n_data_0056) else AppI18n.s(R.string.i18n_data_0057)
        "home_modules" -> value.toString().split(',').joinToString("、") { mapOf("courses" to AppI18n.s(R.string.i18n_data_0058), "rollcall" to AppI18n.s(R.string.i18n_data_0059), "todos" to AppI18n.s(R.string.i18n_data_0060), "szty" to AppI18n.s(R.string.i18n_data_0061)).getValue(it) }
        else -> if (value is Boolean) { if (value) AppI18n.s(R.string.i18n_data_0062) else AppI18n.s(R.string.action_close) } else value.toString()
    }

    fun apply(preview: Preview): Int {
        lastError = validate(preview.raw)
        if (lastError != null) return -1
        val v = preview.raw
        if (v.has("theme")) UiPrefs.saveThemeMode(v.getString("theme"))
        if (v.has("background")) UiPrefs.saveBackgroundPreset(v.getString("background"))
        if (v.has("glass")) UiPrefs.saveGlassMode(v.getString("glass"))
        if (v.has("container_style")) UiPrefs.saveContainerStyle(v.getString("container_style"))
        if (v.has("home_density")) UiPrefs.saveHomeDensity(v.getString("home_density"))
        if (v.has("apps_web_collapsed")) UiPrefs.saveAppsWebCollapsed(v.getBoolean("apps_web_collapsed"))
        if (v.has("timetable_grid")) UiPrefs.saveTimetableGrid(v.getBoolean("timetable_grid"))
        if (v.has("home_modules")) {
            val wanted = v.getString("home_modules").split(',')
            modules.forEach { UiPrefs.setHomeModule(it, true) }
            modules.filter { it !in wanted }.forEach { UiPrefs.setHomeModule(it, false) }
        }
        if (v.has("wallpaper_preset")) UiPrefs.saveWallpaperPreset(v.getString("wallpaper_preset"))
        if (v.has("wallpaper_dim")) UiPrefs.saveWallpaperDim(v.getInt("wallpaper_dim"))
        if (v.has("wallpaper_soft")) UiPrefs.saveWallpaperSoft(v.getInt("wallpaper_soft"))
        if (v.has("glass_opacity")) UiPrefs.saveGlassOpacity(v.getInt("glass_opacity"))
        if (v.has("reduce_motion")) UiPrefs.saveReduceMotion(v.getBoolean("reduce_motion"))
        if (v.has("reduce_transparency")) UiPrefs.saveReduceTransparency(v.getBoolean("reduce_transparency"))
        if (v.has("high_contrast")) UiPrefs.saveHighContrastOverride(v.getBoolean("high_contrast"))
        return labels.keys.count { v.has(it) }
    }
    fun suggestedFileName(): String = "qihe-preferences-${java.time.LocalDate.now()}.json"
}
