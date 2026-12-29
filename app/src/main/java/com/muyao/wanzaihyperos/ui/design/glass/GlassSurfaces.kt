package com.muyao.wanzaihyperos.ui.design.glass

import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/** Actual material-bearing adapters. Non-sampling surfaces remain explicit for honest scope copy. */
enum class GlassSurfaceId(
    val label: String,
    val siteFile: String,
    val stack: GlassStack,
    val kind: GlassSurfaceKind = GlassSurfaceKind.GLASS,
    val siteFunction: String? = null,
    val drawSites: Int = 1,
) {
    // One native navigation adapter owns three independently rendered surfaces.
    NavBarContainer(AppI18n.s(R.string.i18n_design_0069), "ui/design/liquid/GlassBar.kt", GlassStack.GLASMIO, siteFunction = "GlassNavBar"),
    NavBarSlider(AppI18n.s(R.string.i18n_design_0070), "ui/design/liquid/GlassBar.kt", GlassStack.GLASMIO, siteFunction = "GlassNavBar"),
    NavBarHighlight(AppI18n.s(R.string.i18n_design_0071), "ui/design/liquid/GlassBar.kt", GlassStack.GLASMIO, siteFunction = "GlassNavBar"),
    NavBarDetachedAction(AppI18n.s(R.string.i18n_design_0072), "ui/design/liquid/GlassBar.kt", GlassStack.GLASMIO, siteFunction = "GlassNavBar"),
    NavRailContainer(AppI18n.s(R.string.i18n_design_0069), "ui/design/liquid/GlassNavRail.kt", GlassStack.GLASMIO, siteFunction = "GlassNavRail"),
    TopBarBlur(AppI18n.s(R.string.i18n_design_0073), "ui/design/liquid/IosChrome.kt", GlassStack.GLASMIO, siteFunction = "IosTopBar"),
    SecondaryTopBarBlur(AppI18n.s(R.string.i18n_design_0074), "ui/design/TopVeil.kt", GlassStack.GLASMIO, siteFunction = "TopVeil"),
    SearchButton(AppI18n.s(R.string.i18n_design_0075), "ui/design/liquid/GlasmioSearchButton.kt", GlassStack.GLASMIO, siteFunction = "GlasmioSearchButton"),
    SearchReturnCapsule(AppI18n.s(R.string.i18n_design_0076), "ui/search/SearchMotion.kt", GlassStack.GLASMIO, GlassSurfaceKind.NOT_GLASS, siteFunction = "SearchMotionHost", drawSites = 0),
    HomeFocusCard(AppI18n.s(R.string.i18n_design_0077), "ui/main/pages/HomeSectionPage.kt", GlassStack.GLASMIO, siteFunction = "FocusGlassCard"),
    HomeQuickTray(AppI18n.s(R.string.i18n_design_0078), "ui/home/redesign/HomeDashboard.kt", GlassStack.GLASMIO, siteFunction = "HomeQuickAction", drawSites = 4),
    CommonSwitch(AppI18n.s(R.string.i18n_design_0079), "ui/components/WanzaiGlasmioControls.kt", GlassStack.GLASMIO, siteFunction = "WanzaiSwitch", drawSites = 2),
    CommonButton(AppI18n.s(R.string.i18n_design_0080), "ui/components/WanzaiGlasmioControls.kt", GlassStack.GLASMIO, siteFunction = "WanzaiButton", drawSites = 2),
    CommonSegmentedControl(AppI18n.s(R.string.i18n_design_0081), "ui/components/WanzaiGlasmioControls.kt", GlassStack.GLASMIO, siteFunction = "WanzaiSegmentedControl", drawSites = 2),
    ScheduleNoticeSelector(AppI18n.s(R.string.i18n_design_0082), "ui/main/pages/ScheduleNoticeControls.kt", GlassStack.GLASMIO, siteFunction = "ScheduleNoticeSelector"),
    ScheduleNoticeActionCue(AppI18n.s(R.string.i18n_design_0083), "ui/main/pages/ScheduleNoticeControls.kt", GlassStack.GLASMIO, siteFunction = "ScheduleNoticeActionCue"),
    CommonSlider(AppI18n.s(R.string.i18n_design_0084), "ui/components/WanzaiGlasmioControls.kt", GlassStack.GLASMIO, siteFunction = "WanzaiSlider"),
    CommonIconButton(AppI18n.s(R.string.i18n_design_0085), "ui/components/WanzaiGlasmioControls.kt", GlassStack.GLASMIO, siteFunction = "WanzaiIconButton"),
    OverlayDialog(AppI18n.s(R.string.i18n_design_0086), "ui/components/WanzaiGlasmioControls.kt", GlassStack.GLASMIO, siteFunction = "WanzaiOverlayDialog", drawSites = 2),
    AppearanceChoice(AppI18n.s(R.string.i18n_design_0087), "ui/main/pages/AppearancePage.kt", GlassStack.GLASMIO, GlassSurfaceKind.NOT_GLASS, "AppearanceChoice", drawSites = 0),
    WallpaperThumbnail(AppI18n.s(R.string.i18n_design_0088), "ui/main/pages/AppearancePage.kt", GlassStack.GLASMIO, GlassSurfaceKind.NOT_GLASS, "WallpaperThumbnail", drawSites = 0),
    AppContentCard(AppI18n.s(R.string.i18n_design_0089), "ui/design/AppLayout.kt", GlassStack.GLASMIO, GlassSurfaceKind.NOT_GLASS, "AppCard"),
    SettingsGroup(AppI18n.s(R.string.i18n_design_0090), "ui/design/SettingsChrome.kt", GlassStack.GLASMIO, GlassSurfaceKind.NOT_GLASS, "SettingGroup"),
    AppearancePreview(AppI18n.s(R.string.i18n_design_0091), "ui/home/HomeSky.kt", GlassStack.LIQUID, GlassSurfaceKind.NOT_GLASS);

    companion object {
        val registeredFiles: Set<String> get() = entries.map { it.siteFile }.toSet()
    }
}

enum class GlassSurfaceKind { GLASS, NOT_GLASS }

enum class GlassStack {
    GLASS,
    LIQUID,
    /** Root GlassAppearance flows through the native adapter into Glasmio's renderer. */
    GLASMIO,
}

/** Existing renderer implementations, not per-screen sampling sites. Do not broaden this set. */
val glassMechanismFiles = setOf(
    "ui/design/glass/GlassSurface.kt",
    "ui/design/glass/BarOptics.kt",
    "ui/design/liquid/CombinedBackdrop.kt",
    "ui/design/liquid/PageBackdrop.kt",
    "ui/design/liquid/IosChrome.kt",
)

/** Retained legacy implementations are still audited, but must not be advertised as active UI. */
val legacyGlassSites = mapOf(
    "ui/design/liquid/LiquidGlassNavigationBar.kt" to 3,
    "ui/design/liquid/GlassControls.kt" to 1,
)

/** Existing restart-action opaque surface and its modal dimming scrim are not glass material. */
val unglassedSites = mapOf(
    "ui/design/liquid/GlassControls.kt" to 2,
)
