package com.muyao.wanzaihyperos.data.reminder

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveIslandNotifierTest {

    @Test
    fun `detectPlatform classifies mainstream OEMs and Android 16+ live updates`() {
        assertEquals(
            OemIslandPlatform.HYPEROS,
            LiveIslandNotifier.detectPlatform(manufacturer = "Xiaomi", brand = "Xiaomi", sdkInt = 37, miuiVersion = "V816"),
        )
        assertEquals(
            OemIslandPlatform.COLOROS_OXYGENOS,
            LiveIslandNotifier.detectPlatform(manufacturer = "OnePlus", brand = "OnePlus", sdkInt = 37, miuiVersion = ""),
        )
        assertEquals(
            OemIslandPlatform.COLOROS_OXYGENOS,
            LiveIslandNotifier.detectPlatform(manufacturer = "OPPO", brand = "OPPO", sdkInt = 35, miuiVersion = ""),
        )
        assertEquals(
            OemIslandPlatform.ORIGINOS,
            LiveIslandNotifier.detectPlatform(manufacturer = "vivo", brand = "iQOO", sdkInt = 35, miuiVersion = ""),
        )
        assertEquals(
            OemIslandPlatform.HARMONYOS,
            LiveIslandNotifier.detectPlatform(manufacturer = "HUAWEI", brand = "HUAWEI", sdkInt = 35, miuiVersion = ""),
        )
        assertEquals(
            OemIslandPlatform.ANDROID_LIVE_UPDATE,
            LiveIslandNotifier.detectPlatform(manufacturer = "Google", brand = "google", sdkInt = 36, miuiVersion = ""),
        )
        assertEquals(
            OemIslandPlatform.STANDARD,
            LiveIslandNotifier.detectPlatform(manufacturer = "Google", brand = "google", sdkInt = 34, miuiVersion = ""),
        )
    }

    @Test
    fun `privacy mode redacts course name and room from payload and HyperOS json`() {
        val now = 1_796_700_000_000L
        val target = now + 15 * 60 * 1000L
        val payload = LiveIslandNotifier.buildClassPayload(
            name = "数据结构基础",
            start = "13:30",
            period = "第6-7节",
            room = "教六 310",
            targetEpochMillis = target,
            nowMillis = now,
            privateMode = true,
            isPreview = false,
        )
        assertFalse(payload.title.contains("数据结构"))
        assertFalse(payload.subtitle.contains("教六"))
        assertFalse(payload.chipText.contains("310"))
        assertFalse(payload.ticker.contains("数据结构"))

        val jsonStr = LiveIslandNotifier.buildHyperOsFocusParam(payload, isPreview = false)
        assertFalse(jsonStr.contains("数据结构"))
        assertFalse(jsonStr.contains("教六"))

        val root = Json.parseToJsonElement(jsonStr).jsonObject
        val v2 = root.getValue("param_v2").jsonObject
        assertTrue(v2.getValue("updatable").jsonPrimitive.boolean)
        assertTrue(v2.getValue("islandFirstFloat").jsonPrimitive.boolean)
        val base = v2.getValue("baseInfo").jsonObject
        assertEquals(LiveIslandNotifier.FOCUS_PIC_BRAND_KEY, base.getValue("picFunction").jsonPrimitive.content)
        assertEquals(LiveIslandNotifier.BRAND_TEAL_HEX, base.getValue("colorContent").jsonPrimitive.content)
        assertTrue(v2.containsKey("progressInfo"))
        val island = v2.getValue("param_island").jsonObject
        assertEquals(1, island.getValue("islandProperty").jsonPrimitive.int)
        assertTrue(island.containsKey("bigIslandArea"))
        assertTrue(island.containsKey("smallIslandArea"))
    }

    @Test
    fun `non-private payload includes room chip and class details`() {
        val now = 1_796_700_000_000L
        val target = now + 10 * 60 * 1000L
        val payload = LiveIslandNotifier.buildClassPayload(
            name = "操作系统",
            start = "08:00",
            period = "第1-2节",
            room = "理四 205",
            targetEpochMillis = target,
            nowMillis = now,
            privateMode = false,
            isPreview = false,
        )
        assertEquals("理四205", payload.chipText)
        assertEquals("操作系统", payload.title)
        assertTrue(payload.subtitle.contains("理四 205"))
        assertTrue(payload.subtitle.contains("08:00开课"))
        assertTrue(payload.progressPercent in 12..94)
    }
}
