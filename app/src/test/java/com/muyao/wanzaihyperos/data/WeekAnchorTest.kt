package com.muyao.wanzaihyperos.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * 教学周锚点的推算（[weekFrom]）。
 *
 * ## 为什么这一组测试重要
 *
 * 有了锚点，課表才能在「学在城院那支 teachingWeeks() 还没回来」时**立刻**画出来
 * （业主 2026-10-20：「我不想每次进来都要看到他重新加载一遍」）。
 * 但推算错一周，他会拿着错的周次去上课 —— 所以这里的每一条负数/越界路径都要钉死：
 * **宁可回 null 说"还不知道"，也不报一个看起来很像真的号。**
 */
class WeekAnchorTest {

    @Test
    fun `真实周一锚点当天就是那一周`() {
        val monday = java.time.LocalDate.of(2026, 9, 14).toEpochDay()
        assertEquals(6, weekFrom(anchorEpochDay = monday, anchorWeek = 6, todayEpochDay = monday))
    }

    @Test
    fun `周日到周一推进一周`() {
        val monday = java.time.LocalDate.of(2026, 9, 14).toEpochDay()
        assertEquals(6, weekFrom(monday, 6, monday + 6))
        assertEquals(7, weekFrom(monday, 6, monday + 7))
    }

    @Test
    fun `同一周内过几天还是同一周`() {
        // 周次按教学周走：锚点 +6 天仍在同一周
        assertEquals(6, weekFrom(100L, 6, 106L))
    }

    @Test
    fun `满一周才进一号`() {
        assertEquals(7, weekFrom(100L, 6, 107L))
        assertEquals(8, weekFrom(100L, 6, 120L))
    }

    @Test
    fun `锚点在未来不算`() {
        // 设备时钟被改到过未来，或锚点是别的学期留下的：不能倒推出一个号
        assertNull(weekFrom(100L, 6, 99L))
    }

    @Test
    fun `锚点太旧就不信`() {
        assertEquals(6 + 17, weekFrom(100L, 6, 100L + 120L))   // 边界：正好 120 天仍信
        assertNull(weekFrom(100L, 6, 100L + 121L))
        assertNull(weekFrom(100L, 6, 100L + 400L))
    }

    @Test
    fun `校准仅接受合法周次与非未来周一`() {
        val monday = java.time.LocalDate.of(2026, 9, 14).toEpochDay()
        assertTrue(UiPrefs.calibrateWeek(monday, 18, monday + 4, persist = false))
        assertEquals(18, UiPrefs.weekFromAnchor(monday + 4))
        assertFalse(UiPrefs.calibrateWeek(monday, 26, monday + 4, persist = false))
        assertFalse(UiPrefs.calibrateWeek(monday + 7, 2, monday + 4, persist = false))
        UiPrefs.restoreAutomaticWeek()
    }

    @Test
    fun `超出信任期一天即过期`() {
        val monday = java.time.LocalDate.of(2026, 9, 14).toEpochDay()
        assertEquals(23, weekFrom(monday, 6, monday + 120))
        assertNull(weekFrom(monday, 6, monday + 121))
    }

    @Test
    fun `算出非正数不算`() {
        assertNull(weekFrom(100L, 0, 100L))
        assertNull(weekFrom(100L, -3, 100L))
    }

    @Test
    fun `周中保存自动锚点归一化到周一并按周一跨周`() {
        UiPrefs.restoreAutomaticWeek()
        val wednesday = java.time.LocalDate.of(2026, 9, 16).toEpochDay()
        val sunday = java.time.LocalDate.of(2026, 9, 20).toEpochDay()
        val nextMonday = java.time.LocalDate.of(2026, 9, 21).toEpochDay()
        UiPrefs.saveWeekAnchor(wednesday, 1)
        assertEquals(1, UiPrefs.weekFromAnchor(sunday))
        assertEquals(2, UiPrefs.weekFromAnchor(nextMonday))
    }

    @Test
    fun `手动校准优先于自动同步且恢复自动后可再次接管`() {
        UiPrefs.restoreAutomaticWeek()
        val monday = java.time.LocalDate.of(2026, 9, 14).toEpochDay()
        assertTrue(UiPrefs.calibrateWeek(monday, 9, monday + 2, persist = false))
        assertEquals(9, UiPrefs.noteWeek(known = 3, todayEpochDay = monday + 2, persist = true))
        UiPrefs.restoreAutomaticWeek()
        assertEquals(3, UiPrefs.noteWeek(known = 3, todayEpochDay = monday + 2, persist = true))
        assertEquals(3, UiPrefs.weekFromAnchor(monday + 6))
        assertEquals(4, UiPrefs.weekFromAnchor(monday + 7))
    }
}
