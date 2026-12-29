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
    val isXiaomiBrand = manufacturer.contains("xiaomi", ignoreCase = true) ||
        manufacturer.contains("redmi", ignoreCase = true) ||
        manufacturer.isBlank() ||
        raw.contains("xiaomi", ignoreCase = true) ||
        raw.startsWith("M18", ignoreCase = true)
    val foldRegex = Regex("(?i)(?<![a-z0-9])(?:(?:xiaomi|小米)[\\s_-]*|m)?18[\\s_-]*fold(?![a-z0-9])")
    val explicitFoldSource = if (isXiaomiBrand) listOf(raw, marketName, deviceName).joinToString(" ")
    else listOf(raw, marketName).joinToString(" ")
    if (foldRegex.containsMatchIn(explicitFoldSource)) {
        return "Xiaomi 18 Fold"
    }
    if (marketName.isNotBlank() && !marketName.trim().equals(raw, ignoreCase = true)) return marketName.trim()
    val models = mapOf(
        "2608BPX34C" to "Xiaomi 18 Fold",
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

private fun normalizeSocText(socModel: String, hardware: String, board: String, manufacturer: String = ""): String =
    "$socModel $hardware $board $manufacturer"
        .lowercase()
        .replace(Regex("[_\\-/]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

private fun String.hasSocToken(token: String): Boolean =
    Regex("(?<![a-z0-9])${Regex.escape(token)}(?![a-z0-9])").containsMatchIn(this)

private fun String.hasSocPrefix(prefix: String): Boolean =
    Regex("(?<![a-z0-9])${Regex.escape(prefix)}").containsMatchIn(this)

internal enum class XringChip(val marketingName: String) {
    O3("小米玄戒 O3"),
    O2PRO("小米玄戒 O2 Pro"),
    O2S("小米玄戒 O2S"),
    O2("小米玄戒 O2"),
    O1S("小米玄戒 O1S"),
    O1("小米玄戒 O1"),
    T1("小米玄戒 T1"),
}

private fun xringVariant(value: String, chip: XringChip): Boolean {
    val code = chip.name.lowercase().replace("pro", " pro")
    val compactCode = code.replace(" ", "")
    val numericAlias = when (chip) {
        XringChip.O3 -> "xr03"
        XringChip.O2PRO -> "xr2pro"
        XringChip.O2S -> "xr2s"
        XringChip.O2 -> "xr02"
        XringChip.O1S -> "xr1s"
        XringChip.O1 -> "xr01"
        XringChip.T1 -> "xrt1"
    }
    val standalone = Regex("(?<![a-z0-9])${Regex.escape(code)}(?![a-z0-9])")
    val xringCompact = Regex("(?<![a-z0-9])xring${Regex.escape(compactCode)}(?![a-z0-9])")
    val alias = Regex("(?<![a-z0-9])${Regex.escape(numericAlias)}(?![a-z0-9])")
    return standalone.containsMatchIn(value) || xringCompact.containsMatchIn(value) || alias.containsMatchIn(value)
}

fun resolveSocMarketingName(
    socModel: String,
    hardware: String = "",
    board: String = "",
    manufacturer: String = "",
): String {
    val value = normalizeSocText(socModel, hardware, board, manufacturer)
    if (value.isBlank()) return "未知处理器"
    // Most-specific patterns first so 8 Elite Gen 6 / Gen 5 never fall back to Gen 4 ("8 Elite"),
    // and short codenames (sun/kona/taro/cape/zuma) use strict word boundaries.
    val rules: List<Pair<() -> Boolean, String>> = listOf(
        // Qualcomm Snapdragon 8 series (newest -> oldest)
        { value.hasSocPrefix("sm8975") || value.contains("8 elite gen 6 pro") || value.hasSocToken("8e6 pro") } to "高通骁龙 8 Elite Gen 6 Pro",
        { value.hasSocPrefix("sm8950") || value.contains("8 elite gen 6") || value.hasSocToken("8e6") || value.hasSocToken("8 elite 6") } to "高通骁龙 8 Elite Gen 6",
        { value.hasSocPrefix("sm8850") || value.contains("8 elite gen 5") || value.hasSocToken("8e5") || value.contains("8 elite 2") || value.hasSocToken("kaanapali") } to "高通骁龙 8 Elite Gen 5",
        { value.hasSocPrefix("sm8845") || value.contains("8 gen 5") } to "高通骁龙 8 Gen 5",
        { value.hasSocPrefix("sm8750") || value.contains("8 elite") || value.hasSocToken("8e") || value.hasSocToken("sun") } to "高通骁龙 8 Elite",
        { value.hasSocPrefix("sm8735") || value.contains("8s gen 4") } to "高通骁龙 8s Gen 4",
        { value.hasSocPrefix("sm8650") || value.contains("8 gen 3") || value.hasSocToken("pineapple") } to "高通骁龙 8 Gen 3",
        { value.hasSocPrefix("sm8635") || value.contains("8s gen 3") || value.hasSocToken("cliffs") } to "高通骁龙 8s Gen 3",
        { value.hasSocPrefix("sm8550") || value.contains("8 gen 2") || value.hasSocToken("kalama") } to "高通骁龙 8 Gen 2",
        { value.hasSocPrefix("sm8475") || value.contains("8+ gen 1") || value.contains("8 plus gen 1") || value.hasSocToken("cape") } to "高通骁龙 8+ Gen 1",
        { value.hasSocPrefix("sm8450") || value.contains("8 gen 1") || value.hasSocToken("taro") } to "高通骁龙 8 Gen 1",
        { value.hasSocPrefix("sm8350") || value.hasSocToken("888") || value.hasSocToken("lahaina") } to "高通骁龙 888",
        { value.hasSocPrefix("sm8250") || value.hasSocToken("865") || value.hasSocToken("kona") } to "高通骁龙 865",
        // Qualcomm Snapdragon 7 series
        { value.hasSocPrefix("sm7675") || value.contains("7+ gen 3") } to "高通骁龙 7+ Gen 3",
        { value.hasSocPrefix("sm7635") || value.contains("7s gen 3") } to "高通骁龙 7s Gen 3",
        { value.hasSocPrefix("sm7550") || value.contains("7 gen 3") } to "高通骁龙 7 Gen 3",
        { value.hasSocPrefix("sm7475") || value.contains("7+ gen 2") } to "高通骁龙 7+ Gen 2",
        { value.hasSocPrefix("sm7435") || value.contains("7s gen 2") } to "高通骁龙 7s Gen 2",
        // MediaTek Dimensity
        { value.hasSocPrefix("mt6995") || value.contains("dimensity 9600") } to "联发科天玑 9600",
        { value.hasSocPrefix("mt6993") || value.contains("dimensity 9500") } to "联发科天玑 9500",
        { value.contains("dimensity 9400+") || value.contains("dimensity 9400 plus") } to "联发科天玑 9400+",
        { value.hasSocPrefix("mt6991") || value.contains("dimensity 9400") } to "联发科天玑 9400",
        { value.contains("dimensity 9300+") || value.contains("dimensity 9300 plus") } to "联发科天玑 9300+",
        { value.hasSocPrefix("mt6989") || value.contains("dimensity 9300") } to "联发科天玑 9300",
        { value.hasSocPrefix("mt6985") || value.contains("dimensity 9200") } to "联发科天玑 9200",
        { value.hasSocPrefix("mt6983") || value.contains("dimensity 9000") } to "联发科天玑 9000",
        { value.hasSocPrefix("mt6899") || value.contains("dimensity 8400") } to "联发科天玑 8400",
        { value.hasSocPrefix("mt6897") || value.contains("dimensity 8300") } to "联发科天玑 8300",
        { value.hasSocPrefix("mt6896") || value.contains("dimensity 8200") } to "联发科天玑 8200",
        { value.hasSocPrefix("mt6895") || value.contains("dimensity 8100") } to "联发科天玑 8100",
        // Xiaomi XRING
        *XringChip.entries.map { chip -> ({ xringVariant(value, chip) } to chip.marketingName) }.toTypedArray(),
        { value.contains("xring") || manufacturer.contains("xring", ignoreCase = true) } to "小米玄戒",
        // Samsung Exynos
        { value.contains("exynos 2600") || value.hasSocPrefix("s5e9965") } to "三星 Exynos 2600",
        { value.contains("exynos 2500") || value.hasSocPrefix("s5e9955") } to "三星 Exynos 2500",
        { value.contains("exynos 2400") || value.hasSocPrefix("s5e9945") } to "三星 Exynos 2400",
        { value.contains("exynos 2200") || value.hasSocPrefix("s5e9925") } to "三星 Exynos 2200",
        // Google Tensor
        { value.contains("tensor g6") } to "Google Tensor G6",
        { value.contains("tensor g5") } to "Google Tensor G5",
        { value.contains("tensor g4") || value.hasSocToken("zumapro") } to "Google Tensor G4",
        { value.contains("tensor g3") || value.hasSocToken("zuma") } to "Google Tensor G3",
        { value.contains("tensor g2") || value.hasSocToken("gs201") } to "Google Tensor G2",
        // Huawei Kirin
        { value.contains("kirin 9030") } to "华为麒麟 9030",
        { value.contains("kirin 9020") } to "华为麒麟 9020",
        { value.contains("kirin 9010") } to "华为麒麟 9010",
        { value.contains("kirin 9000s") } to "华为麒麟 9000S",
    )
    rules.firstOrNull { (match, _) -> match() }?.let { return it.second }
    return socModel.ifBlank { hardware.ifBlank { board.ifBlank { "未知处理器" } } }
}

object DeviceCapability {
    private const val HIGH_RAM_MB = 6_000L

    /** Existing conservative SDK/RAM classifier retained for compatibility. */
    fun tierFor(sdkInt: Int, totalRamMb: Long): RenderTier = when {
        sdkInt >= 35 && totalRamMb >= HIGH_RAM_MB -> RenderTier.HIGH
        sdkInt >= 34 -> RenderTier.MID
        else -> RenderTier.LOW
    }

    fun classifySoc(socModel: String, hardware: String = "", board: String = "", manufacturer: String = ""): SocTier {
        val value = normalizeSocText(socModel, hardware, board, manufacturer)
        return when {
            listOf(
                "sm8975", "sm8950", "sm8850", "sm8845", "sm8750",
                "mt6995", "mt6993", "mt6991", "s5e9965", "s5e9955",
            ).any(value::hasSocPrefix) ||
                listOf(
                    "8 elite", "8e6", "8e5", "8 gen 5", "kaanapali", "sun",
                    "dimensity 9600", "dimensity 9500", "dimensity 9400",
                    "xring o2", "xring o1", "xr02", "xr01",
                    "exynos 2600", "exynos 2500", "tensor g6", "tensor g5", "kirin 9030",
                ).any { if (it.contains(' ')) value.contains(it) else value.hasSocToken(it) } ||
                XringChip.entries.any { xringVariant(value, it) } ||
                value.contains("xring") || manufacturer.contains("xring", ignoreCase = true) -> SocTier.FLAGSHIP_8E_PLUS
            listOf("sm8735", "sm8650", "sm8635", "sm8550", "sm8475", "sm8450", "mt6989", "mt6985", "s5e9945").any(value::hasSocPrefix) ||
                listOf(
                    "8s gen 4", "8 gen 3", "8s gen 3", "8 gen 2", "8+ gen 1", "8 gen 1",
                    "pineapple", "cliffs", "kalama", "cape", "taro",
                    "dimensity 9300", "dimensity 9200", "exynos 2400",
                    "tensor g4", "tensor g3", "zumapro", "zuma", "kirin 9020", "kirin 9010",
                ).any { if (it.contains(' ')) value.contains(it) else value.hasSocToken(it) } -> SocTier.FLAGSHIP_PREV
            listOf("sm8350", "sm8250", "mt6895").any(value::hasSocPrefix) ||
                listOf("snapdragon 888", "snapdragon 865", "lahaina", "kona", "dimensity 8000", "dimensity 8100", "tensor g2", "gs201")
                    .any { if (it.contains(' ')) value.contains(it) else value.hasSocToken(it) } -> SocTier.ENTRY
            listOf("sm7675", "sm7635", "sm7550", "sm7475", "sm7435", "mt6899", "mt6897", "mt6896").any(value::hasSocPrefix) ||
                listOf("snapdragon 7", "dimensity 7", "dimensity 8", "exynos 1", "tensor g1", "kirin 9000s")
                    .any { if (it.contains(' ')) value.contains(it) else value.hasSocToken(it) } -> SocTier.MID
            else -> SocTier.UNKNOWN
        }
    }

    fun evaluate(
        manufacturer: String, model: String, androidRelease: String, sdkInt: Int,
        totalRamMb: Long, socModel: String, hardware: String, board: String,
        marketName: String = "", deviceName: String = "", socManufacturer: String = "",
    ): DeviceHardwareReport {
        val soc = classifySoc(socModel, hardware, board, socManufacturer)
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
            displaySocName = resolveSocMarketingName(socModel, hardware, board, socManufacturer),
        )
    }

    fun inspect(context: Context): DeviceHardwareReport {
        val ram = runCatching {
            val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }.totalMem / (1024L * 1024L)
        }.getOrDefault(0L)
        fun sysProp(key: String): String = runCatching {
            val properties = Class.forName("android.os.SystemProperties")
            val get = properties.getMethod("get", String::class.java, String::class.java)
            (get.invoke(null, key, "") as? String).orEmpty().trim()
        }.getOrDefault("")
        val marketName = sysProp("ro.product.marketname").ifBlank { sysProp("ro.product.vendor.marketname") }
        val deviceName = runCatching {
            android.provider.Settings.Global.getString(context.contentResolver, "device_name").orEmpty()
        }.getOrDefault("")
        val buildSoc = if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL.orEmpty().trim() else ""
        val propSoc = sysProp("ro.soc.model")
        val socManufacturer = sysProp("ro.soc.manufacturer")
        val bootHardware = sysProp("ro.boot.hardware")
        val chipName = sysProp("ro.hardware.chipname")
        val platform = sysProp("ro.board.platform")
        val mtkPlatform = sysProp("ro.mediatek.platform")
        val vendorDevice = sysProp("ro.product.vendor.device")
        val procSoc = runCatching { parseCpuInfoSocText(java.io.File("/proc/cpuinfo").readText()) }.getOrDefault("")
        val mergedSoc = listOf(buildSoc, propSoc, chipName, procSoc)
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .joinToString(" ")
        val mergedBoard = listOf(platform, mtkPlatform, Build.BOARD.orEmpty().trim(), vendorDevice)
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .joinToString(" ")
        return evaluate(
            Build.MANUFACTURER.orEmpty(), Build.MODEL.orEmpty(), Build.VERSION.RELEASE.orEmpty(),
            Build.VERSION.SDK_INT, ram, mergedSoc,
            listOf(Build.HARDWARE.orEmpty(), bootHardware, vendorDevice, procSoc).filter { it.isNotBlank() }.joinToString(" "),
            mergedBoard, marketName, deviceName, socManufacturer,
        )
    }

    @Volatile
    private var cachedReport: DeviceHardwareReport? = null

    fun inspectCached(context: Context): DeviceHardwareReport =
        cachedReport ?: inspect(context).also { cachedReport = it }

    fun tier(context: Context): RenderTier = inspectCached(context).recommendedTier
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

internal fun parseCpuInfoSocText(cpuInfo: String): String = cpuInfo.lineSequence()
    .mapNotNull { line ->
        val separator = line.indexOf(':')
        if (separator <= 0) return@mapNotNull null
        val key = line.substring(0, separator).trim().lowercase()
        if (key == "hardware" || key == "model name") line.substring(separator + 1).trim().takeIf { it.isNotBlank() }
        else null
    }
    .distinct()
    .joinToString(" ")
