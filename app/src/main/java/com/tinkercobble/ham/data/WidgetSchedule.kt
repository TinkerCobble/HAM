package com.tinkercobble.ham.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

internal enum class ScheduleWidget(val label: String) {
    UPCOMING("Upcoming"), MONTH("Month")
}

internal data class WidgetDay(val date: LocalDate, val events: List<AgendaEvent>)

internal object WidgetSchedule {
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
