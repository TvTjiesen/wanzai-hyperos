package com.muyao.wanzaihyperos.ui.design.glasmio

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Typography
import com.muyao.wanzaihyperos.ui.design.BackgroundPreset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.ui.AppThemeMode
import com.muyao.wanzaihyperos.ui.design.AppColors
import com.muyao.wanzaihyperos.ui.design.AppFontChoice
import com.muyao.wanzaihyperos.ui.design.AppFontWeightScheme
import com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization
import com.muyao.wanzaihyperos.ui.design.rememberMotion
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlassQuality
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Legacy pages retain their semantic palette; Glasmio owns the new controls and optics. */
@Composable
fun WanzaiGlasmioHost(
    themeMode: AppThemeMode,
    appearanceSettings: com.muyao.wanzaihyperos.data.AppearanceSettings? = null,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        AppThemeMode.System -> isSystemInDarkTheme()
        AppThemeMode.Light -> false
        AppThemeMode.Dark -> true
    }
    val legacy = MiuixTheme.colorScheme
    val motion = rememberMotion()
    // 字族/字重与 `AppTheme` **同源**：那边已经把同一份 customization 放进
    // `LocalThemeCustomization`，这里读到的是同一份值，所以不会出现
    // 「Miuix 一套字体、Glasmio 另一套」那种两套真相。
    val customization = appearanceSettings?.customization ?: LocalThemeCustomization.current
    val appFont = remember(customization.fontFamily) {
        AppFontChoice.of(customization.fontFamily).fontFamily()
    }
    val weightScheme = AppFontWeightScheme.of(customization.fontWeightScheme)
    val quality = GlassQuality.fromKey(appearanceSettings?.customization?.glassQuality ?: UiPrefs.themeCustomization.glassQuality)
    val glassMode = if (!quality.isLiquidEnabled) "off" else (appearanceSettings?.glass ?: UiPrefs.glassMode)
    val colors = defaultGlassColors(isDark, legacy.primary).copy(
        content = legacy.onSurface,
        secondaryContent = legacy.onSurfaceVariantSummary,
        groupedBackground = legacy.background,
        elevatedBackground = legacy.surface,
        container = legacy.surface.copy(alpha = if (isDark) 0.54f else 0.64f),
        separator = legacy.dividerLine,
        destructive = legacy.error,
    )
    val appearance = GlassAppearance(
        liquidGlassEnabled = glassMode == "liquid" && motion.refractsGlass,
        reduceTransparency = glassMode == "off" || !motion.glassIsTranslucent,
        adaptiveColorScheme = false,
        materialAlphaMultiplier = appearanceSettings?.let { com.muyao.wanzaihyperos.ui.design.glass.opacityFactorFor(it.opacity.toFloat()) }
            ?: com.muyao.wanzaihyperos.ui.design.glass.glassOpacityFactor(),
        quality = quality,
    )
    GlasmioTheme(
        isDark = isDark,
        colorScheme = glasmioColorScheme(isDark, colors.accent).copy(
            onPrimary = legacy.onPrimary,
            primaryContainer = legacy.primaryContainer,
            onPrimaryContainer = legacy.onPrimaryContainer,
            background = colors.groupedBackground,
            onBackground = legacy.onBackground,
            surface = colors.elevatedBackground,
            onSurface = colors.content,
            onSurfaceVariant = colors.secondaryContent,
            error = colors.destructive,
            outlineVariant = colors.separator,
        ),
        // ★ 不再硬编码 `MiSans`：字族跟着「字体」设置走，鸿蒙黑体/系统字体同样生效。
        //   字重也一并同步（相对跳档，默认档零改动），理由见文件末尾 `shiftedBy` 的注释。
        typography = remember(appFont, weightScheme) {
            glasmioTypography(appFont).shiftedBy(weightScheme)
        },
        colors = colors,
        appearance = appearance,
    ) {
        val background = BackgroundPreset.of(appearanceSettings?.background ?: UiPrefs.backgroundPreset)
        GlasmioBackdropHost(
            modifier = Modifier.fillMaxSize(),
            reuseContent = true,
            sampledContent = {
                com.muyao.wanzaihyperos.ui.home.ThemePageBackground(Modifier.fillMaxSize(), isDark, background)
            },
            overlayContent = { content() },
        )
    }
}

/**
 * 把宿主的字重档位换算成「相对跳档」：标准 0 / 加粗 +1 / 清淡 −1。
 *
 * ## 为什么用相对跳档，而不是按方案给绝对值
 *
 * Glasmio 的字级（`IosTextStyle` 那一套）里，`Emphasized` 与普通档**是靠字重差区分的**
 *（`Title1` 与 `Title1 Emphasized`）。若按绝对档把标题一律刷成 Bold，两档就抹平成同一个粗细 ——
 * 那是把层级弄丢，不是把字重加重。相对跳档保住 400/500/600/700 之间的相对关系，
 * 加粗是「整体抬一档」，清淡是「整体降一档」，层级不动。
 *
 * 默认档返回**原对象**（`steps == 0` 直接 return），没动过字重设置的用户一个像素都不变。
 *
 * ## 为什么只覆盖 Material 那一套
 *
 * `glasmioTypography(...)` 返回的是 Material [Typography]；Glasmio 自家控件的字级由 vendored
 * 模块里的 `IosTextStyle` 定义（`third_party/glasmio`，宿主不改写）。这里同步的是宿主能负责的那一层，
 * 至少不会出现「AppTheme 已经加粗、Glasmio 这半边还停在细体」。
 */
private fun AppFontWeightScheme.shiftSteps(): Int = when (this) {
    AppFontWeightScheme.Standard -> 0
    AppFontWeightScheme.Weighted -> 1
    AppFontWeightScheme.Light -> -1
}

/** 一档 = 100（Compose 的 `FontWeight` 刻度），夹在 100..900 之内，不会造出非法字重。 */
private fun FontWeight.shifted(steps: Int): FontWeight =
    if (steps == 0) this else FontWeight((weight + steps * 100).coerceIn(100, 900))

private fun TextStyle.shifted(steps: Int): TextStyle =
    copy(fontWeight = (fontWeight ?: FontWeight.Normal).shifted(steps))

/** 逐角色搬一次而不是只改其中几档：漏掉一档，那一档的文字就会跟旁边差半个粗细。 */
private fun Typography.shiftedBy(scheme: AppFontWeightScheme): Typography {
    val steps = scheme.shiftSteps()
    if (steps == 0) return this
    return copy(
        displayLarge = displayLarge.shifted(steps),
        displayMedium = displayMedium.shifted(steps),
        displaySmall = displaySmall.shifted(steps),
        headlineLarge = headlineLarge.shifted(steps),
        headlineMedium = headlineMedium.shifted(steps),
        headlineSmall = headlineSmall.shifted(steps),
        titleLarge = titleLarge.shifted(steps),
        titleMedium = titleMedium.shifted(steps),
        titleSmall = titleSmall.shifted(steps),
        bodyLarge = bodyLarge.shifted(steps),
        bodyMedium = bodyMedium.shifted(steps),
        bodySmall = bodySmall.shifted(steps),
        labelLarge = labelLarge.shifted(steps),
        labelMedium = labelMedium.shifted(steps),
        labelSmall = labelSmall.shifted(steps),
    )
}
