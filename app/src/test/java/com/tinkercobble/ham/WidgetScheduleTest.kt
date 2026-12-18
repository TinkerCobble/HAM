package com.tinkercobble.ham

import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.WidgetSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class WidgetScheduleTest {
    @Test fun monthUsesChosenWeekStartAndIncludesEveryLeapDay() {
        val date = LocalDate.parse("2028-02-16")
        val monday = WidgetSchedule.monthDates(date, DayOfWeek.MONDAY)
        val sunday = WidgetSchedule.monthDates(date, DayOfWeek.SUNDAY)
        assertEquals(LocalDate.parse("2028-01-31"), monday.first())
        assertEquals(LocalDate.parse("2028-01-30"), sunday.first())
        assertEquals(29, monday.count { it.month == date.month })
        assertTrue(LocalDate.parse("2028-02-29") in sunday)
        assertEquals(0, sunday.size % 7)
    }

    @Test fun dayRowsRespectLocalTimeAndExclusiveAllDayEnd() {
        val zone = ZoneId.of("America/New_York")
        val day = LocalDate.parse("2026-12-18")
        val allDay = AgendaEvent("demo", "Demo", "Sample\nmeeting", "2026-12-18",
            "2026-12-20", true, "", "", null, null)
        val timed = allDay.copy(summary = "Evening", allDay = false,
            start = "2026-12-19T02:00:00Z", end = "2026-12-19T03:00:00Z")
        val rows = WidgetSchedule.days(listOf(timed, allDay), (0..2).map { day.plusDays(it.toLong()) }, zone)
        assertEquals(listOf(allDay, timed), rows[0].events)
        assertEquals(listOf(allDay), rows[1].events)
        assertTrue(rows[2].events.isEmpty())
        assertEquals("Sample meeting", WidgetSchedule.title(allDay))
    }

    @Test fun weeksStartOnThePreferredDayAndCoverTheSelectedWindow() {
        val today = LocalDate.of(2026, 12, 18)
        val t = com.tinkercobble.ham.data.WidgetSchedule
        val friday = java.time.DayOfWeek.FRIDAY
        assertEquals((0L..6L).map(today::plusDays), t.weekDates(today, friday, 1))
        val fourWeeks = t.weekDates(today, java.time.DayOfWeek.MONDAY, 4)
        assertEquals(28, fourWeeks.size)
        assertEquals(LocalDate.of(2026, 12, 14), fourWeeks.first())
        assertEquals(LocalDate.of(2027, 1, 10), fourWeeks.last())
        val display = com.tinkercobble.ham.data.DateRange(today, today.plusDays(1))
        val extended = t.includeWidgetDates(display, today, java.time.DayOfWeek.MONDAY, false, 4)
        assertEquals(fourWeeks.first(), extended.start)
        assertEquals(fourWeeks.last().plusDays(1), extended.endExclusive)
        val past = com.tinkercobble.ham.data.DateRange(today.minusYears(1), today.minusYears(1).plusDays(1))
        assertEquals(past, t.includeWidgetDates(past, today, friday, true, 4))
    }

}
