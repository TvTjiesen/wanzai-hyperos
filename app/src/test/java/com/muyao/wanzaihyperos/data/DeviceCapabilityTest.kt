package com.muyao.wanzaihyperos.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceCapabilityTest {
    @Test fun `8E and newer flagship SoCs recommend highest glass`() {
        listOf("SM8750", "SM8850", "SM8950", "Snapdragon 8 Elite").forEach { soc ->
            val report = DeviceCapability.evaluate("Xiaomi", "Phone", "16", 36, 12_000, soc, "", "")
            assertEquals(SocTier.FLAGSHIP_8E_PLUS, DeviceCapability.classifySoc(soc))
            assertEquals(RenderTier.HIGH, report.recommendedTier)
            assertEquals("liquid", report.recommendedGlassMode)
            assertEquals("max", report.recommendedGlassQuality)
            assertTrue(report.isFlagship8EliteOrAbove)
        }
    }
    @Test fun `SM8250 verified 10U profile remains low`() {
        val report = DeviceCapability.evaluate("Xiaomi", "10 Ultra", "13", 33, 11_875, "SM8250", "", "")
        assertEquals(RenderTier.LOW, report.recommendedTier)
        assertEquals("off", report.recommendedGlassMode)
        assertEquals("low", report.recommendedGlassQuality)
    }
    @Test fun `mid tier and previous flagship are conservative`() {
        assertEquals(RenderTier.MID, DeviceCapability.evaluate("", "", "", 35, 8_000, "Snapdragon 7 Gen 3", "", "").recommendedTier)
        assertEquals(RenderTier.MID, DeviceCapability.evaluate("", "", "", 34, 8_000, "SM8550", "", "").recommendedTier)
    }
    @Test fun `legacy tierFor remains compatible`() {
        assertEquals(RenderTier.LOW, DeviceCapability.tierFor(33, 11_875))
        assertEquals(RenderTier.MID, DeviceCapability.tierFor(34, 8_000))
        assertEquals(RenderTier.HIGH, DeviceCapability.tierFor(35, 6_000))
    }

    @Test fun `device marketing aliases resolve real model names`() {
        assertEquals("Xiaomi 17 Ultra", resolveDeviceMarketingName("Xiaomi", "25128PNA1C"))
        assertEquals("Xiaomi 18", resolveDeviceMarketingName("Xiaomi", "M261DB"))
        assertEquals("Xiaomi 10 Ultra", resolveDeviceMarketingName("Xiaomi", "M2007J1SC"))
        assertEquals("OnePlus 15T", resolveDeviceMarketingName("OnePlus", "PLZ110"))
    }

    @Test fun `market name overrides codename aliases`() {
        assertEquals("My Xiaomi Phone", resolveDeviceMarketingName("Xiaomi", "25128PNA1C", marketName = "My Xiaomi Phone"))
    }

    @Test fun `soc codes resolve marketing names`() {
        assertEquals("高通骁龙 8 Elite", resolveSocMarketingName("SM8750"))
        assertEquals("高通骁龙 8 Elite Gen 5", resolveSocMarketingName("SM8850"))
        assertEquals("高通骁龙 8 Elite Gen 6", resolveSocMarketingName("SM8950"))
        assertEquals("高通骁龙 8 Elite Gen 6", resolveSocMarketingName("Snapdragon 8 Elite Gen 6"))
        assertEquals("高通骁龙 8 Elite Gen 6 Pro", resolveSocMarketingName("SM8975"))
        assertEquals("高通骁龙 8 Elite Gen 5", resolveSocMarketingName("Snapdragon 8 Elite Gen 5"))
        assertEquals("高通骁龙 8s Gen 4", resolveSocMarketingName("SM8735"))
        assertEquals("高通骁龙 865", resolveSocMarketingName("SM8250"))
        assertEquals("联发科天玑 9600", resolveSocMarketingName("MT6995"))
        assertEquals("联发科天玑 9500", resolveSocMarketingName("MT6993"))
        assertEquals("联发科天玑 9400", resolveSocMarketingName("MT6991"))
        assertEquals("小米玄戒 O1", resolveSocMarketingName("XRING O1"))
        assertEquals("SamsungUnknown", resolveSocMarketingName("SamsungUnknown"))
    }
}
