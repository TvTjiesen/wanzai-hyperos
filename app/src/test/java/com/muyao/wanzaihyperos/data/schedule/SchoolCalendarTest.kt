package com.muyao.wanzaihyperos.data.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SchoolCalendarTest {

    @Test
    fun `first day of term is week 1`() {
        assertEquals(1, SchoolCalendar.estimateWeek(LocalDate.of(2026, 9, 14)))
    }

    @Test
    fun `sunday stays in week 1 and monday advances to week 2`() {
        assertEquals(1, SchoolCalendar.estimateWeek(LocalDate.of(2026, 9, 20)))
        assertEquals(2, SchoolCalendar.estimateWeek(LocalDate.of(2026, 9, 21)))
    }

    @Test
    fun `last day of verified term is week 18`() {
        assertEquals(18, SchoolCalendar.estimateWeek(LocalDate.of(2027, 1, 17)))
    }

    @Test
    fun `dates outside verified term return null instead of guessing`() {
        assertNull(SchoolCalendar.estimateWeek(LocalDate.of(2026, 9, 13)))
        assertNull(SchoolCalendar.estimateWeek(LocalDate.of(2027, 1, 18)))
    }
}
