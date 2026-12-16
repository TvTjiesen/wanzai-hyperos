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
    val displayDeviceName: String = resolveDeviceMarketingName(manufacturer, model),
    val displaySocName: String = resolveSocMarketingName(socModel),
)

fun resolveDeviceMarketingName(
    manufacturer: String,
    model: String,
    marketName: String = "",
    deviceName: String = "",
): String {
    val raw = model.trim()
    if (marketName.isNotBlank() && !marketName.trim().equals(raw, ignoreCase = true)) return marketName.trim()
    val models = mapOf(
        "25128PNA1C" to "Xiaomi 17 Ultra", "M261DB" to "Xiaomi 18", "M2007J1SC" to "Xiaomi 10 Ultra",
        "24129PN74C" to "Xiaomi 15", "2410DPN6CC" to "Xiaomi 15 Pro", "25010PN30C" to "Xiaomi 15 Ultra",
        "23127PN0CC" to "Xiaomi 14", "23116PN5BC" to "Xiaomi 14 Pro", "24030PN60G" to "Xiaomi 14 Ultra",
        "24031PN0DC" to "Xiaomi 14 Ultra", "2211133C" to "Xiaomi 13", "2210132C" to "Xiaomi 13 Pro",
        "2304FPN6DC" to "Xiaomi 13 Ultra", "24117RK2CC" to "Redmi K80", "24122RKC7C" to "Redmi K80 Pro",
        "2311DRK48C" to "Redmi K70", "23117RK66C" to "Redmi K70 Pro", "PLZ110" to "OnePlus 15T",
        "PJZ110" to "OnePlus 13", "PKR110" to "OnePlus 13T", "PJD110" to "OnePlus 12",
        "OPD2404" to "OnePlus Pad Pro", "PKB110" to "OPPO Find X8", "PKC110" to "OPPO Find X8 Pro",
        "PKU110" to "OPPO Find X8 Ultra", "k6993v1_64" to "OPPO Find X9 Pro", "caiman" to "Pixel 9 Pro",
    )
    models[raw]?.let { return it }
    if (raw.startsWith("25128", ignoreCase = true)) return "Xiaomi 17 Ultra"
    if (raw.startsWith("25113", ignoreCase = true)) return "Xiaomi 17"
    if (raw.startsWith("Pixel ", ignoreCase = true)) return raw
    val humanDeviceName = deviceName.trim()
    if (humanDeviceName.isNotBlank() && !looksLikeRawModel(humanDeviceName)) return humanDeviceName
    val cleanManufacturer = manufacturer.trim()
    val cleanModel = raw.ifBlank { "Android 设备" }
    return if (cleanManufacturer.isBlank() || cleanModel.startsWith(cleanManufacturer, ignoreCase = true)) cleanModel
    else "$cleanManufacturer $cleanModel"
}

private fun looksLikeRawModel(value: String): Boolean =
    value.matches(Regex("(?i)(?:[A-Z]{1,4}\\d[A-Z0-9]{3,}|[A-Z0-9]{7,})"))

fun resolveSocMarketingName(socModel: String, hardware: String = "", board: String = ""): String {
    val value = "$socModel $hardware $board".lowercase().replace('_', ' ')
    val mappings = listOf(
        listOf("sm8950") to "高通骁龙 8 Elite (新一代旗舰)",
        listOf("sm8850") to "高通骁龙 8 Elite (二代)",
        listOf("sm8750") to "高通骁龙 8 Elite",
        listOf("sm8650", "snapdragon 8 gen 3") to "高通骁龙 8 Gen 3",
        listOf("sm8550", "snapdragon 8 gen 2") to "高通骁龙 8 Gen 2",
        listOf("sm8475") to "高通骁龙 8+ Gen 1", listOf("sm8450") to "高通骁龙 8 Gen 1",
        listOf("sm8350") to "高通骁龙 888", listOf("sm8250") to "高通骁龙 865",
        listOf("sm7675") to "高通骁龙 7+ Gen 3", listOf("sm7550") to "高通骁龙 7 Gen 3",
        listOf("mt6993", "dimensity 9500") to "联发科天玑 9500",
        listOf("mt6991", "dimensity 9400") to "联发科天玑 9400",
        listOf("mt6989", "dimensity 9300") to "联发科天玑 9300",
        listOf("mt6985", "dimensity 9200") to "联发科天玑 9200",
        listOf("mt6897", "dimensity 8300") to "联发科天玑 8300",
        listOf("exynos 2500") to "三星 Exynos 2500", listOf("exynos 2400") to "三星 Exynos 2400",
        listOf("tensor g5") to "Google Tensor G5", listOf("tensor g4") to "Google Tensor G4",
    )
    mappings.firstOrNull { (keys, _) -> keys.any(value::contains) }?.let { return it.second }
    return socModel.ifBlank { hardware.ifBlank { "未知处理器" } }
}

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
        marketName: String = "", deviceName: String = "",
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
            displayDeviceName = resolveDeviceMarketingName(manufacturer, model, marketName, deviceName),
            displaySocName = resolveSocMarketingName(socModel, hardware, board),
        )
    }

    fun inspect(context: Context): DeviceHardwareReport {
        val ram = runCatching {
            val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }.totalMem / (1024L * 1024L)
        }.getOrDefault(0L)
        val marketName = runCatching {
            val properties = Class.forName("android.os.SystemProperties")
            val get = properties.getMethod("get", String::class.java, String::class.java)
            (get.invoke(null, "ro.product.marketname", "") as? String).orEmpty()
                .ifBlank { (get.invoke(null, "ro.product.vendor.marketname", "") as? String).orEmpty() }
        }.getOrDefault("")
        val deviceName = runCatching {
            android.provider.Settings.Global.getString(context.contentResolver, "device_name").orEmpty()
        }.getOrDefault("")
        return evaluate(
            Build.MANUFACTURER.orEmpty(), Build.MODEL.orEmpty(), Build.VERSION.RELEASE.orEmpty(),
            Build.VERSION.SDK_INT, ram, if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL.orEmpty() else "",
            Build.HARDWARE.orEmpty(), Build.BOARD.orEmpty(), marketName, deviceName,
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
