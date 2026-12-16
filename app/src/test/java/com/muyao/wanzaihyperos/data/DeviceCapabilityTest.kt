package com.muyao.wanzaihyperos.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * 分级渲染（A2）的判据守卫。
 *
 * 钉三件事：
 *  1. 两台目标机分档正确（10U/SDK33→LOW，17U/SDK37 旗舰→HIGH）；
 *  2. LOW 默认必须退到 off / 最轻画质（这是「关玻璃流畅」那条验收的根）；
 *  3. 默认值方向不可逆：能力越高档越重，且非旗舰永不被默认塞满血液态。
 * 这里测的是纯函数，不碰 Android 运行时，所以无需 Robolectric。
 */
class DeviceCapabilityTest {

    @Test
    fun `目标机分档正确`() {
        // Xiaomi 10 Ultra：SM8250 / SDK 33 / 11.8GB —— 内存充足也判 LOW，证明主信号是 SDK 不是 RAM。
        assertEquals(RenderTier.LOW, DeviceCapability.tierFor(sdkInt = 33, totalRamMb = 11_875L))
        // Xiaomi 17 Ultra：8 Elite Gen 5 / SDK 37 / 12GB+ —— 满血。
        assertEquals(RenderTier.HIGH, DeviceCapability.tierFor(sdkInt = 37, totalRamMb = 12_000L))
        // Android 14 次旗舰档 → MID。
        assertEquals(RenderTier.MID, DeviceCapability.tierFor(sdkInt = 34, totalRamMb = 8_000L))
        // SDK≥35 但内存偏小（<6GB）的「小内存旗舰」下探保险 → MID，不给满血。
        assertEquals(RenderTier.MID, DeviceCapability.tierFor(sdkInt = 35, totalRamMb = 4_000L))
    }

    @Test
    fun `低档默认退到关玻璃与最轻画质`() {
        assertEquals("off", DeviceCapability.defaultGlassMode(RenderTier.LOW))
        assertEquals("low", DeviceCapability.defaultGlassQuality(RenderTier.LOW))
        // 关键红线：非旗舰永不被默认塞满血液态玻璃。
        assertNotEquals("liquid", DeviceCapability.defaultGlassMode(RenderTier.LOW))
        assertNotEquals("liquid", DeviceCapability.defaultGlassMode(RenderTier.MID))
    }

    @Test
    fun `高档默认满血 且档位单调不降级`() {
        assertEquals("liquid", DeviceCapability.defaultGlassMode(RenderTier.HIGH))
        val modes = RenderTier.entries.map(DeviceCapability::defaultGlassMode)
        val qualities = RenderTier.entries.map(DeviceCapability::defaultGlassQuality)
        // 由 LOW→HIGH，模式与画质都只能变重，不能反向。
        val modeRank = mapOf("off" to 0, "frost" to 1, "liquid" to 2)
        val qualityRank = mapOf("low" to 0, "default" to 1, "max" to 2)
        assertTrueOrdered(modes.map { modeRank.getValue(it) })
        assertTrueOrdered(qualities.map { qualityRank.getValue(it) })
    }

    private fun assertTrueOrdered(ranks: List<Int>) {
        ranks.zipWithNext().forEach { (lower, higher) ->
            org.junit.Assert.assertTrue("档位必须单调递增：$ranks", lower <= higher)
        }
    }
}
