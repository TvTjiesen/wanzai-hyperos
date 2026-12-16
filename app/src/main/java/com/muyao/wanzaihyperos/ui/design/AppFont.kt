package com.muyao.wanzaihyperos.ui.design

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 全 App 字体目录（MiSans 随包四档 + 官方 HarmonyOS Sans SC 四档静态字重 + 系统默认）。
 */
val MiSans = FontFamily(
    Font(R.font.misans_regular, FontWeight.Normal),
    Font(R.font.misans_medium, FontWeight.Medium),
    Font(R.font.misans_semibold, FontWeight.SemiBold),
    Font(R.font.misans_bold, FontWeight.Bold),
)

/**
 * 华为官方 HarmonyOS Sans SC 四档静态字重（Regular / Medium / Bold / Black）。
 *
 * 按汉字「一」实测笔画高度（86 / 103 / 138 / 161）与拉丁「I」主干宽度（89 / 107 / 145 / 171）
 * 对齐 MiSans 四档（一：87 / 97 / 127 / 150；I：86 / 99 / 137 / 167），避免旧单文件可变体在
 * Android 13 / MIUI 上无 avar 表导致渲染偏细、层次发平。
 */
val HarmonyOSSans: FontFamily = FontFamily(
    Font(R.font.harmonyos_sans_sc_regular, FontWeight.Normal),
    Font(R.font.harmonyos_sans_sc_medium, FontWeight.Medium),
    Font(R.font.harmonyos_sans_sc_bold, FontWeight.SemiBold),
    Font(R.font.harmonyos_sans_sc_black, FontWeight.Bold),
)

enum class AppFontChoice(
    val id: String,
) {
    MiSansChoice("misans"),
    HarmonyOSChoice("harmonyos"),
    SystemChoice("system"),
    ;

    val title: String
        get() = when (this) {
            MiSansChoice -> "MiSans"
            HarmonyOSChoice -> "HarmonyOS Sans"
            SystemChoice -> AppI18n.s(R.string.i18n_design_0001)
        }

    val subtitle: String
        get() = when (this) {
            MiSansChoice -> AppI18n.s(R.string.i18n_design_0002)
            HarmonyOSChoice -> AppI18n.s(R.string.i18n_design_0003)
            SystemChoice -> AppI18n.s(R.string.i18n_design_0004)
        }

    fun fontFamily(): FontFamily = when (this) {
        MiSansChoice -> MiSans
        HarmonyOSChoice -> HarmonyOSSans
        SystemChoice -> FontFamily.SansSerif
    }

    companion object {
        fun of(id: String): AppFontChoice = entries.firstOrNull { it.id == id } ?: MiSansChoice
    }
}

enum class AppFontWeightScheme(
    val id: String,
    val titleWeight: FontWeight,
    val bodyWeight: FontWeight,
    val regularWeight: FontWeight,
) {
    Standard("balanced", FontWeight.Bold, FontWeight.Medium, FontWeight.Normal),
    Weighted("weighted", FontWeight.Bold, FontWeight.SemiBold, FontWeight.Medium),
    Light("light", FontWeight.SemiBold, FontWeight.Normal, FontWeight.Normal),
    ;

    val title: String
        get() = when (this) {
            Standard -> AppI18n.s(R.string.i18n_design_0005)
            Weighted -> AppI18n.s(R.string.i18n_design_0006)
            Light -> AppI18n.s(R.string.i18n_design_0007)
        }

    val subtitle: String
        get() = when (this) {
            Standard -> AppI18n.s(R.string.i18n_design_0008)
            Weighted -> AppI18n.s(R.string.i18n_design_0009)
            Light -> AppI18n.s(R.string.i18n_design_0010)
        }

    companion object {
        fun of(id: String): AppFontWeightScheme = entries.firstOrNull { it.id == id } ?: Standard
    }
}
