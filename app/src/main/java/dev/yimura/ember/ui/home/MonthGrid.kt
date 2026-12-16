package dev.yimura.ember.ui.home

import java.time.DayOfWeek
import java.time.YearMonth

/** The weeks of a month as rows of seven cells; a null cell is a day of the neighbouring month. */
object MonthGrid {
    const val DAYS_PER_WEEK = 7

    fun weeks(month: YearMonth, firstDay: DayOfWeek): List<List<Int?>> {
        val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + DAYS_PER_WEEK) % DAYS_PER_WEEK
        val cells = List(lead) { null } + (1..month.lengthOfMonth()).map { it }
        val padded = cells + List((DAYS_PER_WEEK - cells.size % DAYS_PER_WEEK) % DAYS_PER_WEEK) { null }
        return padded.chunked(DAYS_PER_WEEK)
    }

    /** The seven weekday initials in column order, for the header row. */
    fun headers(firstDay: DayOfWeek): List<DayOfWeek> = List(DAYS_PER_WEEK) { firstDay.plus(it.toLong()) }
}
