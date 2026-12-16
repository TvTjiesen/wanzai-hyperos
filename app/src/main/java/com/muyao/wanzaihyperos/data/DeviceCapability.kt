package com.muyao.wanzaihyperos.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/** Device rendering capability tiers. */
enum class RenderTier { LOW, MID, HIGH }

enum class SocTier { FLAGSHIP_8E_PLUS, FLAGSHIP_PREV, MID, ENTRY, UNKNOWN }

data class DeviceHardwareReport(
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val sdkInt: Int,
    val socModel: String,
    val totalRamMb: Long,
    val isFlagship8EliteOrAbove: Boolean,
    val recommendedTier: RenderTier,
    val recommendedGlassMode: String,
    val recommendedGlassQuality: String,
    val reason: String,
)

object DeviceCapability {
    private const val HIGH_RAM_MB = 6_000L

    /** Existing conservative SDK/RAM classifier retained for compatibility. */
    fun tierFor(sdkInt: Int, totalRamMb: Long): RenderTier = when {
        sdkInt >= 35 && totalRamMb >= HIGH_RAM_MB -> RenderTier.HIGH
        sdkInt >= 34 -> RenderTier.MID
        else -> RenderTier.LOW
    }

    fun classifySoc(socModel: String, hardware: String = "", board: String = ""): SocTier {
        val value = "$socModel $hardware $board".lowercase().replace('_', ' ')
        return when {
            listOf("sm8750", "sm8850", "sm8950", "8 elite", "snapdragon 8e", "snapdragon 8 elite", "dimensity 9400", "dimensity 9500", "exynos 2500", "exynos 2600", "tensor g5", "tensor g6").any(value::contains) -> SocTier.FLAGSHIP_8E_PLUS
            listOf("sm8650", "sm8550", "sm8450", "snapdragon 8 gen 3", "snapdragon 8 gen 2", "dimensity 9300", "dimensity 9200", "exynos 2400", "tensor g4", "tensor g3").any(value::contains) -> SocTier.FLAGSHIP_PREV
            listOf("sm8250", "snapdragon 865", "dimensity 8000", "dimensity 8100", "tensor g2").any(value::contains) -> SocTier.ENTRY
            listOf("snapdragon 7", "dimensity 7", "dimensity 8", "exynos 1", "tensor g1").any(value::contains) -> SocTier.MID
            else -> SocTier.UNKNOWN
        }
    }

    fun evaluate(
        manufacturer: String, model: String, androidRelease: String, sdkInt: Int,
        totalRamMb: Long, socModel: String, hardware: String, board: String,
    ): DeviceHardwareReport {
        val soc = classifySoc(socModel, hardware, board)
        val tier = when (soc) {
            SocTier.FLAGSHIP_8E_PLUS -> RenderTier.HIGH
            SocTier.FLAGSHIP_PREV -> if (sdkInt >= 35 && totalRamMb >= HIGH_RAM_MB) RenderTier.HIGH else RenderTier.MID
            SocTier.MID -> RenderTier.MID
            SocTier.ENTRY -> RenderTier.LOW
            SocTier.UNKNOWN -> tierFor(sdkInt, totalRamMb)
        }
        return DeviceHardwareReport(
            manufacturer, model, androidRelease, sdkInt, socModel, totalRamMb,
            soc == SocTier.FLAGSHIP_8E_PLUS, tier, defaultGlassMode(tier), defaultGlassQuality(tier),
            when (soc) {
                SocTier.FLAGSHIP_8E_PLUS -> "识别到 8 Elite 及以上旗舰 SoC"
                SocTier.FLAGSHIP_PREV -> "识别到上一代旗舰 SoC，结合系统版本与内存推荐"
                SocTier.MID -> "识别到中端 SoC，优先平衡流畅度"
                SocTier.ENTRY -> "识别到入门/较早 SoC，优先保障流畅度"
                SocTier.UNKNOWN -> "SoC 未识别，使用系统版本与内存保守估算"
            },
        )
    }

    fun inspect(context: Context): DeviceHardwareReport {
        val ram = runCatching {
            val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }.totalMem / (1024L * 1024L)
        }.getOrDefault(0L)
        return evaluate(
            Build.MANUFACTURER.orEmpty(), Build.MODEL.orEmpty(), Build.VERSION.RELEASE.orEmpty(),
            Build.VERSION.SDK_INT, ram, if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL.orEmpty() else "",
            Build.HARDWARE.orEmpty(), Build.BOARD.orEmpty(),
        )
    }

    fun tier(context: Context): RenderTier = inspect(context).recommendedTier
    fun defaultGlassMode(tier: RenderTier): String = when (tier) {
        RenderTier.HIGH -> "liquid"
        RenderTier.MID -> "frost"
        RenderTier.LOW -> "off"
    }
    fun defaultGlassQuality(tier: RenderTier): String = when (tier) {
        RenderTier.HIGH -> "max"
        RenderTier.MID -> "default"
        RenderTier.LOW -> "low"
    }
}
