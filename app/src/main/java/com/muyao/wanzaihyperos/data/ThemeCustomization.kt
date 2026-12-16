package com.muyao.wanzaihyperos.data

import kotlinx.serialization.Serializable
import com.muyao.wanzaihyperos.R

@Serializable
enum class PagerGestureMode { Native, CrossAxis, IosLike }

data class HomeQuickActionSpec(
    val id: String,
    val label: String,
    val description: String,
    val badge: String,
)

object HomeQuickActionCatalog {
    val items: List<HomeQuickActionSpec>
        get() = listOf(
            HomeQuickActionSpec("timetable", AppI18n.s(R.string.i18n_data_0063), AppI18n.s(R.string.i18n_data_0064), AppI18n.s(R.string.i18n_data_0065)),
            HomeQuickActionSpec("jw", AppI18n.s(R.string.i18n_data_0066), AppI18n.s(R.string.i18n_data_0067), AppI18n.s(R.string.i18n_data_0066)),
            HomeQuickActionSpec("messages", AppI18n.s(R.string.tab_messages), AppI18n.s(R.string.i18n_demo_0102), AppI18n.s(R.string.i18n_data_0068)),
            HomeQuickActionSpec("appearance", AppI18n.s(R.string.i18n_data_0027), AppI18n.s(R.string.i18n_data_0069), AppI18n.s(R.string.i18n_data_0070)),
            HomeQuickActionSpec("scan", AppI18n.s(R.string.i18n_data_0071), AppI18n.s(R.string.i18n_data_0072), AppI18n.s(R.string.i18n_data_0073)),
            HomeQuickActionSpec("rollcall", AppI18n.s(R.string.i18n_data_0059), AppI18n.s(R.string.i18n_data_0074), AppI18n.s(R.string.i18n_data_0075)),
            HomeQuickActionSpec("todos", AppI18n.s(R.string.i18n_data_0060), AppI18n.s(R.string.i18n_data_0076), AppI18n.s(R.string.i18n_data_0077)),
            HomeQuickActionSpec("szty", AppI18n.s(R.string.i18n_data_0061), AppI18n.s(R.string.i18n_data_0078), AppI18n.s(R.string.i18n_data_0079)),
            HomeQuickActionSpec("search", AppI18n.s(R.string.action_search), AppI18n.s(R.string.i18n_data_0080), AppI18n.s(R.string.i18n_data_0081)),
            HomeQuickActionSpec("tron", AppI18n.s(R.string.i18n_app_0003), AppI18n.s(R.string.i18n_data_0082), AppI18n.s(R.string.i18n_data_0083)),
            HomeQuickActionSpec("zhgy", AppI18n.s(R.string.i18n_demo_0027), AppI18n.s(R.string.i18n_data_0084), AppI18n.s(R.string.i18n_data_0085)),
            HomeQuickActionSpec("apps", AppI18n.s(R.string.tab_apps), AppI18n.s(R.string.i18n_data_0086), AppI18n.s(R.string.i18n_data_0087)),
        )
    val defaults: List<String> = listOf("timetable", "jw", "messages", "appearance")
    val ids: Set<String> = linkedSetOf(
        "timetable", "jw", "messages", "appearance", "scan", "rollcall",
        "todos", "szty", "search", "tron", "zhgy", "apps",
    )
    fun of(id: String): HomeQuickActionSpec? = items.firstOrNull { it.id == id }
    fun normalize(order: List<String>): List<String> =
        order.filter { it in ids }.distinct().take(8).ifEmpty { defaults }
}

/** Portable visual preferences. School data and credentials never belong in this model. */
@Serializable
data class ThemeCustomization(
    val accent: String = "indigo",
    val dynamicColor: Boolean = false,
    val homeTitle: String = "",
    val showNavigationBadges: Boolean = true,
    val floatingNavigation: Boolean = true,
    val bottomBarGlass: Boolean = true,
    /** Keep the bottom-bar's velocity-driven stretch response. */
    val bottomBarElasticity: Boolean = true,
    /** Enable velocity-aware list scroll spring trailing. */
    val scrollSpringEnabled: Boolean = true,
    /** Selected app font family identifier. */
    val fontFamily: String = "misans",
    /** Typography weight scheme identifier. */
    val fontWeightScheme: String = "balanced",
    val navigationBlur: Boolean = true,
    val useSystemWallpaper: Boolean = false,
    val predictiveBack: Boolean = true,
    val swipeDismiss: Boolean = true,
    val swipePages: Boolean = true,
    val pagerGestureMode: PagerGestureMode = PagerGestureMode.Native,
    val colorStyle: String = "tonal",
    val topBlur: Int = 14,
    val textScale: Int = 100,
    val displayScale: Int = 100,
    val wallpaperRotation: Int = 0,
    val cardOpacity: Int = 100,
    val wallpaperBlur: Int = 0,
    val wallpaperLightness: Int = 0,
    val accentHex: String = "",
    val navigationIcons: Map<Int, String> = emptyMap(),
    val cardImage: String? = null,
    val glassQuality: String = "default",
    val homeQuickActions: List<String> = HomeQuickActionCatalog.defaults,
) {
    fun validated(): ThemeCustomization {
        require(displayScale in 85..115 && wallpaperRotation in 0..359)
        require(colorStyle in setOf("tonal", "vivid", "neutral"))
        require(accentHex.isEmpty() || accentHex.matches(Regex("#[0-9a-fA-F]{6}")))
        require(navigationIcons.keys.all { it in 0..4 } && navigationIcons.values.all { it.matches(Regex("[a-zA-Z0-9-]{1,64}")) })
        require(cardImage == null || cardImage.matches(Regex("[a-zA-Z0-9-]{1,64}")))
        require(accent in setOf("indigo", "blue", "teal", "purple", "rose", "orange"))
        require(homeTitle.length <= 24 && homeTitle.none { it.isISOControl() })
        require(topBlur in 0..32 && textScale in 85..130 && cardOpacity in 30..100)
        require(wallpaperBlur in 0..32 && wallpaperLightness in -80..80)
        require(glassQuality in setOf("off", "low", "default", "high", "xhigh", "max"))
        require(fontFamily in setOf("misans", "harmonyos", "system"))
        require(fontWeightScheme in setOf("balanced", "weighted", "light"))
        require(homeQuickActions.size in 1..8)
        require(homeQuickActions.distinct().size == homeQuickActions.size)
        require(homeQuickActions.all { it in HomeQuickActionCatalog.ids })
        return copy(useSystemWallpaper = false, navigationIcons = emptyMap())
    }
}
