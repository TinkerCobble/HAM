package com.tinkercobble.ham.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

internal enum class ScheduleWidget(val label: String) {
    UPCOMING("Upcoming"), MONTH("Month"), WEEKS("Weeks")
}

internal data class WidgetDay(val date: LocalDate, val events: List<AgendaEvent>)

internal object WidgetSchedule {
    val weekCounts = 1..4

    fun weekDates(today: LocalDate, weekStart: DayOfWeek, weeks: Int): List<LocalDate> {
        require(weeks in weekCounts)
        val first = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(weekStart))
        return List(weeks * 7) { first.plusDays(it.toLong()) }
    }

    fun includeWidgetDates(range: DateRange, today: LocalDate, weekStart: DayOfWeek,
        includeMonth: Boolean, weeks: Int?): DateRange {
        if (!range.contains(today)) return range
        val weekGrid = weeks?.let { weekDates(today, weekStart, it) }.orEmpty()
        val monthGrid = if (includeMonth) monthDates(today, weekStart) else emptyList()
        val dates = weekGrid + monthGrid
        if (dates.isEmpty()) return range
        return DateRange(minOf(range.start, dates.min()), maxOf(range.endExclusive, dates.max().plusDays(1)))
    }

    fun monthDates(today: LocalDate, weekStart: DayOfWeek): List<LocalDate> =
        MonthLayout.cells(today.withDayOfMonth(1), today.lengthOfMonth(), weekStart)

    fun days(events: List<AgendaEvent>, dates: Iterable<LocalDate>,
        zone: ZoneId = ZoneId.systemDefault()): List<WidgetDay> = dates.map { date ->
        val display = CalendarDisplay.onDay(events, date, zone)
        WidgetDay(date, EventGroups.display(display).map { it.first() })
    }

    fun title(event: AgendaEvent): String = event.summary.replace(Regex("\\s+"), " ")
        .trim().ifBlank { "Untitled event" }.take(100)
}
