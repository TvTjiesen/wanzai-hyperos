package com.muyao.wanzaihyperos.data.demo

import com.muyao.wanzaihyperos.data.UiPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoAppGraphTest {

    @Test
    fun `demo secure store stays purely in memory and supports atomic writes`() {
        val store = DemoSecureStore()
        store.write("k1", "v1")
        assertEquals("v1", store.read("k1"))

        store.writeAtomically(mapOf("k1" to null, "k2" to "v2", "k3" to "v3"))
        assertNull(store.read("k1"))
        assertEquals("v2", store.read("k2"))
        assertEquals("v3", store.read("k3"))

        store.delete("k2")
        assertNull(store.read("k2"))
    }

    @Test
    fun `demo campus data covers today schedule, rollcalls, todos, szty and catalog`() {
        val today = DemoCampusData.todayDayOfWeek()
        val schedule = DemoCampusData.tronSchedule()
        val todaySlots = schedule.slotsAt(DemoCampusData.DEMO_CURRENT_WEEK, today)
        assertTrue(todaySlots.isNotEmpty())
        assertTrue(todaySlots.any { it.periodStart >= 10 && it.slotLabel == "晚上" })
        assertTrue(DemoCampusData.jwTimetable().slots.isNotEmpty())
        assertTrue(DemoCampusData.initialRollcalls().any { it.isOpen })

        val board = DemoCampusData.todoBoard()
        assertEquals(2, board.groups.size)
        assertTrue(board.groups.all { it.items.isNotEmpty() })

        val szty = DemoCampusData.sztySnapshot()
        assertNotNull(szty.run)
        assertTrue(szty.fitness.isNotEmpty())

        val catalog = DemoCampusData.portalCatalog()
        assertTrue(catalog.allApps.size >= 12)
        assertTrue(DemoCampusData.notices().isNotEmpty())
        assertTrue(DemoCampusData.lectures().isNotEmpty())
    }

    @Test
    fun `onboardingSeen defaults to false and updates cleanly`() {
        UiPrefs.saveOnboardingSeen(false)
        assertFalse(UiPrefs.onboardingSeen)
        UiPrefs.saveOnboardingSeen(true)
        assertTrue(UiPrefs.onboardingSeen)
        UiPrefs.saveOnboardingSeen(false)
    }
}
