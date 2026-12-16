package dev.yimura.ember.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.YearMonth

class MonthGridTest {
    // December 2026 starts on a Tuesday and has 31 days.
    private val december = YearMonth.of(2026, 12)

    @Test
    fun `every week has seven cells`() {
        val weeks = MonthGrid.weeks(december, DayOfWeek.MONDAY)
        assertEquals(true, weeks.all { it.size == MonthGrid.DAYS_PER_WEEK })
    }

    @Test
    fun `a monday-first month leaves one blank before the first on a tuesday`() {
        val first = MonthGrid.weeks(december, DayOfWeek.MONDAY).first()
        assertEquals(listOf(null, 1, 2, 3, 4, 5, 6), first)
    }

    @Test
    fun `a sunday-first month leaves two blanks`() {
        val first = MonthGrid.weeks(december, DayOfWeek.SUNDAY).first()
        assertEquals(listOf(null, null, 1, 2, 3, 4, 5), first)
    }

    @Test
    fun `the last week is padded with blanks after day 31`() {
        val last = MonthGrid.weeks(december, DayOfWeek.MONDAY).last()
        assertEquals(listOf(28, 29, 30, 31, null, null, null), last)
    }

    @Test
    fun `a month that fills its weeks exactly has no padding`() {
        // February 2027 starts on a Monday and has 28 days.
        val weeks = MonthGrid.weeks(YearMonth.of(2027, 2), DayOfWeek.MONDAY)
        assertEquals(4, weeks.size)
        assertEquals(false, weeks.flatten().contains(null))
    }

    @Test
    fun `headers start on the chosen first day`() {
        assertEquals(DayOfWeek.SUNDAY, MonthGrid.headers(DayOfWeek.SUNDAY).first())
        assertEquals(DayOfWeek.SATURDAY, MonthGrid.headers(DayOfWeek.SUNDAY).last())
    }
}
