package com.tinkercobble.ham

import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CalendarSource
import org.junit.Assert.*
import org.junit.Test

class ScheduleMergeTest {
    private val source = CalendarSource("a", "Test", 5)
    private val row = FlyerDraft("2027-01-01", "  science   fair ", "Set up", inferred = true, selected = true)
    private val item = AgendaEvent("a", "Test", "Science Fair", row.date, "2027-01-02",
        true, "Existing note", "Hall", "one", null, recurrenceKnown = true)
    private fun plan(vararg events: AgendaEvent, merge: Boolean = true, rows: List<FlyerDraft> = listOf(row)) =
        planSchedule(source, rows, events.toList(), emptyList(), merge) { false }.changes.single()

    @Test fun bulkSelectionIncludesWarningsButNeverInvalidOrFinishedRows() {
        val checked = listOf(row, row.copy(suggested = true), row.copy(weekdayMismatch = true),
            row.copy(date = ""), row.copy(title = ""), row.copy(allDay = false), row.copy(status = "Saved")).checkReady(true)
        assertEquals(3, checked.count { it.selected })
        assertTrue(checked.take(3).all { it.selected })
        assertTrue(checked.checkReady(false).none { it.selected })
    }

    @Test fun duplicateByDefaultAndAdditiveWhenRequested() {
        assertEquals(ScheduleAction.SAME, plan(item, merge = false).action)
        val result = plan(item, rows = listOf(row, row.copy(notes = "SET UP\nBring pens")))
        assertEquals(ScheduleAction.MERGE, result.action)
        assertEquals("Existing note\n\nSet up\nBring pens", result.notes)
        assertEquals(ScheduleAction.SAME, plan(item.copy(description = result.notes)).action)
    }

    @Test fun differentDatesCalendarsAndTimesStaySeparate() {
        assertEquals(ScheduleAction.ADD, plan(item.copy(start = "2026-01-01"), item.copy(calendarId = "b")).action)
        val timed = item.copy(allDay = false, start = row.date + "T09:00:00")
        val morning = row.copy(allDay = false, start = "09:00", end = "10:00")
        assertEquals(ScheduleAction.MERGE, plan(timed, rows = listOf(morning)).action)
        assertEquals(ScheduleAction.ADD, plan(timed, rows = listOf(morning.copy(start = "08:00"))).action)
    }

    @Test fun protectAmbiguousOrUnsafeRecords() {
        assertEquals(ScheduleAction.AMBIGUOUS, plan(item, item.copy(uid = "two")).action)
        for (event in listOf(item.copy(rrule = "FREQ=WEEKLY"), item.copy(recurrenceKnown = false),
            item.copy(uid = null), item.copy(description = "x".repeat(65536)), item.copy(location = " Hall")))
            assertEquals(ScheduleAction.KEEP, plan(event).action)
        assertEquals(ScheduleAction.PENDING, planSchedule(source, listOf(row), emptyList(),
            listOf(item), true) { false }.changes.single().action)
    }
}
