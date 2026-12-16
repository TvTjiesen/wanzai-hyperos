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
}
