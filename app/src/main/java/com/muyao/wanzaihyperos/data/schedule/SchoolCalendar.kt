package com.muyao.wanzaihyperos.data.schedule

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 浙大城市学院校历参考（仅内置已有已核验样例学期，绝不臆造未发布的下学期）。
 *
 * 优先级：手动校准 > 学在城院实时同步/权威锚点 > 本校历参考估算 > null（提示手动校准）。
 */
object SchoolCalendar {
    data class Term(
        val name: String,
        val weekOneMonday: LocalDate,
        val totalWeeks: Int,
    ) {
        val lastDay: LocalDate = weekOneMonday.plusWeeks(totalWeeks.toLong()).minusDays(1)

        fun weekOf(date: LocalDate): Int? {
            if (date.isBefore(weekOneMonday) || date.isAfter(lastDay)) return null
            val days = ChronoUnit.DAYS.between(weekOneMonday, date)
            val week = (days / 7L).toInt() + 1
            return week.takeIf { it in 1..totalWeeks }
        }
    }

    /** 来自已核验校历样例（2026-2027 学年第一学期：2026-09-14 至 2027-01-17，共 18 周）。 */
    val VERIFIED_TERMS: List<Term>
        get() = listOf(
            Term(
                name = AppI18n.s(R.string.i18n_data_sched_0001),
                weekOneMonday = LocalDate.of(2026, 9, 14),
                totalWeeks = 18,
            ),
        )

    val REFERENCE_NOTICE: String
        get() = AppI18n.s(R.string.i18n_data_sched_0002)

    fun estimateWeek(today: LocalDate): Int? =
        VERIFIED_TERMS.firstNotNullOfOrNull { it.weekOf(today) }

    fun estimateWeek(todayEpochDay: Long): Int? =
        estimateWeek(LocalDate.ofEpochDay(todayEpochDay))

    fun mondayEpochDayOf(today: LocalDate): Long =
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
}
