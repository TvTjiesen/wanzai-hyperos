package com.muyao.wanzaihyperos.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/**
 * 设备渲染档位 —— 「这台机跑得动多少玻璃」的**唯一分级**。
 *
 * ## 为什么要有它
 *
 * 之前 [UiPrefs] 的冷启动默认是 `glassMode="liquid"` + `glassQuality="default"`，
 * 与设备能力**无关**。实测（同一首页、干净稳态滚动、`dumpsys gfxinfo`）：
 * Xiaomi 10 Ultra（骁龙 865 / SM8250 / SDK 33）在 liquid+max 下 P50=69ms、
 * jank=100%（约 15fps），关掉玻璃才回到 P50=13ms、jank=14%。
 * 也就是说默认值直接让中低端机第一眼就卡 —— 这正是「帧数有点低」的根因。
 *
 * ## 当前分级判据（启发式，不等于硬件实测）
 *
 * 暂以 SDK 版本作为保守的初始启发式：SDK≥35 且 RAM≥6GB → HIGH；SDK 34 或
 * 高 SDK 但 RAM<6GB → MID；其余 → LOW。已实测的 10U（SM8250 / SDK33）落 LOW，
 * 17U（SDK37 / 旗舰 SoC）落 HIGH；**其他机型的对应关系尚未验证**，不能把 Android
 * 大版本当作 GPU 能力的可靠代理。后续若增加设备覆盖，应优先改为真实 GPU/SoC 能力
 * 表或用户可调默认档，不要用 RAM/核数假装能测出着色器吞吐。
 *
 * 10U 实测也证明不能只看 RAM/核数：它有 11.8GB 内存、8 核，却在 liquid+max 下
 * 约 15fps；瓶颈是 GPU 着色器吞吐，不是内存。RAM 在这里仅用于拦截「小内存旗舰」。
 *
 * ## 红线
 *
 * 这里算的是**冷启动默认**，绝不覆盖用户已经手动选过的玻璃档（见 [UiPrefs] 的
 * `contains(KEY_GLASS_MODE)` 守卫）。假开关（显示一档、画面另一档）是业主点名禁的，
 * 本文件只往「首次安装没选过」这一条路上填值。
 */
enum class RenderTier { LOW, MID, HIGH }

object DeviceCapability {

    /** 高内存旗舰门槛（MB）：SDK≥35 且内存达标才认定 HIGH。 */
    private const val HIGH_RAM_MB = 6_000L

    /**
     * 纯函数分级：输入可单测，不碰任何 Android 运行时。
     * 见文件头 [DeviceCapability] 的判据说明。
     */
    fun tierFor(sdkInt: Int, totalRamMb: Long): RenderTier = when {
        sdkInt >= 35 && totalRamMb >= HIGH_RAM_MB -> RenderTier.HIGH
        sdkInt >= 34 -> RenderTier.MID
        else -> RenderTier.LOW
    }

    /** 真机入口：读 SDK 与总内存做一次分级。 */
    fun tier(context: Context): RenderTier {
        val ramMb = runCatching {
            val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val info = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(info)
            (info.totalMem / (1024L * 1024L))
        }.getOrDefault(0L)
        return tierFor(Build.VERSION.SDK_INT, ramMb)
    }

    /** 该档位的首次默认玻璃模式（对应 [UiPrefs.GLASS_MODES]）。 */
    fun defaultGlassMode(tier: RenderTier): String = when (tier) {
        RenderTier.HIGH -> "liquid"
        RenderTier.MID -> "frost"
        RenderTier.LOW -> "off"
    }

    /** 该档位的首次默认玻璃画质（对应 ThemeCustomization.glassQuality 的取值集）。 */
    fun defaultGlassQuality(tier: RenderTier): String = when (tier) {
        RenderTier.HIGH -> "max"
        RenderTier.MID -> "default"
        RenderTier.LOW -> "low"
    }
}
