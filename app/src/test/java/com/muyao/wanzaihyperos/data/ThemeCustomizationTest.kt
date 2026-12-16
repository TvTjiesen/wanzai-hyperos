package com.muyao.wanzaihyperos.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlassQuality
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class ThemeCustomizationTest {
    @Test fun homeQuickActionsDefaultToFourNativeDestinationsForLegacyJson() {
        val defaults = listOf("timetable", "jw", "messages", "appearance")
        assertEquals(defaults, ThemeCustomization().validated().homeQuickActions)
        assertEquals(defaults, Json.decodeFromString<ThemeCustomization>("{}").homeQuickActions)
        assertEquals(defaults, Json.decodeFromString<AppearanceSettings>("{}").customization.homeQuickActions)
        val legacy = ByteArrayInputStream("{\"appearance\":{}}".toByteArray(Charsets.UTF_8))
        assertEquals(defaults, AppearanceThemePackage.read(legacy).customization.homeQuickActions)
        assertEquals(12, HomeQuickActionCatalog.items.size)
        assertEquals(12, HomeQuickActionCatalog.ids.size)
    }

    @Test fun oneToEightCustomQuickActionsSurvivePortablePackagesInChosenOrder() {
        for (size in 1..8) {
            val actions = HomeQuickActionCatalog.items.reversed().take(size).map { it.id }
            val original = AppearanceSettings(customization = ThemeCustomization(homeQuickActions = actions)).validated()
            val buffer = ByteArrayOutputStream()
            AppearanceThemePackage.write(buffer, original)
            val restored = AppearanceThemePackage.read(ByteArrayInputStream(buffer.toByteArray()))
            assertEquals(original, restored)
            assertEquals(actions, restored.customization.homeQuickActions)
        }
    }

    @Test fun emptyOversizedDuplicateAndUnknownQuickActionsAreRejected() {
        listOf(
            emptyList(),
            HomeQuickActionCatalog.items.take(9).map { it.id },
            listOf("timetable", "timetable"),
            listOf("unknown"),
        ).forEach { actions ->
            assertTrue(runCatching { ThemeCustomization(homeQuickActions = actions).validated() }.exceptionOrNull() is IllegalArgumentException)
        }
    }

    @Test fun quickActionNormalizationFiltersInvalidIdsWithoutReorderingSelections() {
        assertEquals(HomeQuickActionCatalog.defaults, HomeQuickActionCatalog.normalize(emptyList()))
        assertEquals(HomeQuickActionCatalog.defaults, HomeQuickActionCatalog.normalize(listOf("unknown")))
        assertEquals(listOf("scan", "apps"), HomeQuickActionCatalog.normalize(listOf("scan", "unknown", "scan", "apps")))
        assertEquals(HomeQuickActionCatalog.items.take(8).map { it.id }, HomeQuickActionCatalog.normalize(HomeQuickActionCatalog.items.map { it.id }))
        assertEquals("扫码签到与网页", HomeQuickActionCatalog.of("scan")?.description)
        assertNull(HomeQuickActionCatalog.of("unknown"))
    }

    @Test fun roundTripPreservesEveryNewChoiceAndOldDefaults() {
        val custom = ThemeCustomization(accent = "rose", dynamicColor = true, homeTitle = "我的校园", showNavigationBadges = false,
            topBlur = 30, textScale = 125, displayScale = 110, wallpaperRotation = 270,
            floatingNavigation = false, bottomBarGlass = false, bottomBarElasticity = false, navigationBlur = false, useSystemWallpaper = true,
            predictiveBack = false, swipeDismiss = false, swipePages = false,
            pagerGestureMode = PagerGestureMode.IosLike, colorStyle = "neutral",
            cardOpacity = 40, wallpaperBlur = 22, wallpaperLightness = -60,
            accentHex = "#A04590", navigationIcons = mapOf(0 to "home-image", 4 to "settings-image"), cardImage = "card-image")
        val original = AppearanceSettings(customization = custom, reduceMotion = true, highContrast = true).validated()
        val buffer = ByteArrayOutputStream()
        AppearanceThemePackage.write(buffer, original)
        assertEquals(original, AppearanceThemePackage.read(ByteArrayInputStream(buffer.toByteArray())))
        assertEquals(ThemeCustomization(), Json.decodeFromString<AppearanceSettings>("{}").customization)
        assertTrue(Json.decodeFromString<ThemeCustomization>("{}").bottomBarElasticity)
    }

    @Test fun continuousRotationAndLegacyRightAnglesRemainPortable() {
        for (angle in listOf(0, 1, 45, 90, 137, 180, 270, 359)) {
            val value = AppearanceSettings(customization = ThemeCustomization(wallpaperRotation = angle)).validated()
            assertEquals(angle, Json.decodeFromString<AppearanceSettings>(Json.encodeToString(value)).validated().customization.wallpaperRotation)
        }
    }

    @Test fun allSixGlassQualitiesValidateAndSurvivePortablePackages() {
        listOf("off", "low", "default", "high", "xhigh", "max").forEach { key ->
            val custom = ThemeCustomization(glassQuality = key).validated()
            assertEquals(key, custom.glassQuality)
            val original = AppearanceSettings(customization = custom).validated()
            val buffer = ByteArrayOutputStream()
            AppearanceThemePackage.write(buffer, original)
            val restored = AppearanceThemePackage.read(ByteArrayInputStream(buffer.toByteArray()))
            assertEquals(original, restored)
            assertEquals(key, restored.customization.glassQuality)
            assertEquals(custom, Json.decodeFromString<ThemeCustomization>(Json.encodeToString(custom)))
        }
        assertEquals("default", Json.decodeFromString<ThemeCustomization>("{}").glassQuality)
        assertEquals("default", Json.decodeFromString<AppearanceSettings>("{}").customization.glassQuality)
        val legacy = ByteArrayInputStream("{\"appearance\":{}}".toByteArray(Charsets.UTF_8))
        assertEquals("default", AppearanceThemePackage.read(legacy).customization.glassQuality)
    }

    @Test fun unknownAndEmptyGlassQualityKeysAreRejected() {
        listOf("ultra", "").forEach { key ->
            val error = runCatching { ThemeCustomization(glassQuality = key).validated() }.exceptionOrNull()
            assertTrue("Invalid quality must be rejected: $key", error is IllegalArgumentException)
        }
    }

    @Test fun glassQualityBudgetsIncreaseFromOffToMax() {
        val qualities = GlassQuality.entries
        assertEquals(listOf("off", "low", "default", "high", "xhigh", "max"), qualities.map { it.key })
        qualities.zipWithNext().forEach { (lower, higher) ->
            assertTrue(lower.topBlurScale < higher.topBlurScale)
            assertTrue(lower.contactScale < higher.contactScale)
            assertTrue(lower.surfaceScale < higher.surfaceScale)
            assertTrue(lower.luminanceIntervalNanos > higher.luminanceIntervalNanos)
        }
        qualities.forEach {
            assertEquals(it, GlassQuality.fromKey(it.key))
            assertTrue(it.topBlurScale in 0.35f..1f && it.contactScale in 0.35f..1f && it.surfaceScale in 0.35f..1f)
        }
        assertFalse(GlassQuality.Off.chromaticAberration)
        assertFalse(GlassQuality.Low.chromaticAberration)
        assertTrue(qualities.drop(2).all { it.chromaticAberration })
        assertEquals(1f, GlassQuality.Max.topBlurScale, 0f)
        assertEquals(1f, GlassQuality.Max.contactScale, 0f)
        assertEquals(1f, GlassQuality.Max.surfaceScale, 0f)
        assertEquals(GlassQuality.Default, GlassAppearance().quality)
        assertEquals(GlassQuality.Default, GlassQuality.fromKey(null))
        assertEquals(GlassQuality.Default, GlassQuality.fromKey("ultra"))
    }

    @Test fun invalidValuesAndAssetsAreRejected() {
        val invalid = listOf(ThemeCustomization(topBlur = -1), ThemeCustomization(textScale = 200), ThemeCustomization(cardOpacity = 29),
            ThemeCustomization(homeTitle = "bad\ntext"), ThemeCustomization(accentHex = "#bad"),
            ThemeCustomization(displayScale = 200), ThemeCustomization(wallpaperRotation = 360), ThemeCustomization(wallpaperRotation = -1), ThemeCustomization(colorStyle = "unknown"),
            ThemeCustomization(cardImage = "../../photo"), ThemeCustomization(navigationIcons = mapOf(5 to "image")))
        invalid.forEach { assertTrue(runCatching { it.validated() }.isFailure) }
    }

    @Test fun malformedOversizedAndForeignPackagesLeaveNoValidTheme() {
        listOf("{}", "{\"format\":\"foreign\",\"appearance\":{}}", "{\"version\":999,\"appearance\":{}}", " ".repeat(65537)).forEach {
            assertTrue(runCatching { AppearanceThemePackage.read(ByteArrayInputStream(it.toByteArray())) }.isFailure)
        }
    }
}
