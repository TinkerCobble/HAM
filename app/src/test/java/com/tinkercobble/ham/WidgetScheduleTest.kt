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
}
