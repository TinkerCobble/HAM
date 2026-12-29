package com.tinkercobble.ham

import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CalendarProviderKind
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.EventDraftDetails
import com.tinkercobble.ham.data.EventEntryTime
import com.tinkercobble.ham.data.EventImageAttachment
import java.time.LocalDate
import java.util.UUID

internal data class FlyerDraft(
    val date: String,
    val title: String,
    val notes: String,
    val weekdayMismatch: Boolean = false,
    val page: Int? = null,
    val inferred: Boolean = false,
    val allDay: Boolean = true,
    val start: String = "",
    val end: String = "",
    val suggested: Boolean = false,
    val selected: Boolean = false,
    val status: String? = null,
    val id: UUID = UUID.randomUUID(),
) {
    val day get() = runCatching { LocalDate.parse(date) }.getOrNull()
    val from get() = EventEntryTime.parse(start)
    val until get() = EventEntryTime.parse(end)
    val validTime get() = allDay || from?.let { first -> until?.isAfter(first) } == true
    val ready get() = day != null && title.isNotBlank() && status == null && validTime

    fun matches(event: AgendaEvent): Boolean {
        if (normalized(event.summary) != normalized(title) || event.date != day) return false
        if (allDay || event.allDay) return true
        val existing = AgendaEvent.instant(event.start)?.atZone(java.time.ZoneId.systemDefault())?.toLocalTime()
        return existing == null || existing.withSecond(0).withNano(0) == from
    }
}

private val spacing = Regex("\\s+")
private fun normalized(value: String) = value.trim().replace(spacing, " ").lowercase(java.util.Locale.ROOT)

internal fun List<FlyerDraft>.checkReady(checked: Boolean) =
    map { it.copy(selected = checked && it.ready) }

internal enum class ScheduleAction(val label: String) {
    ADD("New event"), MERGE("Add to notes"), SAME("Already scheduled"),
    PENDING("Pending sync"), KEEP("Keep existing event"), AMBIGUOUS("Multiple matches · no change")
}

internal data class ScheduleChange(
    val rows: List<FlyerDraft>,
    val action: ScheduleAction,
    val event: AgendaEvent? = null,
    val addition: String = "",
) {
    val row get() = rows.first()
    val notes get() = listOf(event?.description.orEmpty(), addition).filter { it.isNotEmpty() }.joinToString("\n\n")
}

internal data class ScheduleReview(val source: CalendarSource, val changes: List<ScheduleChange>)

private fun newLines(existing: String, rows: List<FlyerDraft>): String {
    val seen = existing.lineSequence().map(::normalized).toMutableSet()
    return rows.flatMap { it.notes.lines() }.map { it.trim() }
        .filter { it.isNotEmpty() && seen.add(normalized(it)) }.joinToString("\n")
}

/** Only consider the chosen calendar. Never rewrite a title, location, time or series. */
internal fun planSchedule(
    source: CalendarSource, selected: List<FlyerDraft>, events: List<AgendaEvent>,
    pending: List<AgendaEvent>, merge: Boolean, blocked: (AgendaEvent) -> Boolean
): ScheduleReview {
    val byDay = events.filter { it.calendarId == source.id }.groupBy { it.date }
    val waiting = pending.filter { it.calendarId == source.id }.groupBy { it.date }
    val groups = selected.filter { it.selected && it.ready }.groupBy {
        Triple(it.day, normalized(it.title), if (it.allDay) null else it.from)
    }
    val proposed = groups.values.map { rows ->
        val row = rows.first()
        val matches = byDay[row.day].orEmpty().filter(row::matches)
        val event = matches.singleOrNull()
        when {
            waiting[row.day].orEmpty().any(row::matches) -> ScheduleChange(rows, ScheduleAction.PENDING)
            matches.isEmpty() -> ScheduleChange(rows, ScheduleAction.ADD, addition =
                if (merge && rows.size > 1) newLines("", rows) else row.notes.trim())
            !merge -> ScheduleChange(rows, ScheduleAction.SAME)
            event == null -> ScheduleChange(rows, ScheduleAction.AMBIGUOUS)
            else -> {
                val extra = newLines(event.description, rows)
                val update = ScheduleChange(rows, ScheduleAction.MERGE, event, extra)
                val valid = runCatching { EventDraftDetails.of(update.notes, event.location) }.getOrNull()
                when {
                    extra.isEmpty() -> update.copy(action = ScheduleAction.SAME)
                    blocked(event) -> update.copy(action = ScheduleAction.PENDING)
                    !source.canUpdate || source.provider != event.provider || event.uid.isNullOrBlank() ||
                        event.recurrenceId != null || !event.rrule.isNullOrBlank() ||
                        event.provider == CalendarProviderKind.ICS ||
                        event.provider == CalendarProviderKind.HOME_ASSISTANT && !event.recurrenceKnown ||
                        EventImageAttachment.read(update.notes).id != null ||
                        valid?.description != update.notes || valid.location != event.location ->
                            update.copy(action = ScheduleAction.KEEP)
                    else -> update
                }
            }
        }
    }
    // An all-day entry can match several timed imports. Never write competing edits to one record.
    val counts = proposed.mapNotNull { it.event?.identity }.groupingBy { it }.eachCount()
    return ScheduleReview(source, proposed.map {
        if (it.action == ScheduleAction.MERGE && counts.getValue(requireNotNull(it.event).identity) > 1)
            it.copy(action = ScheduleAction.AMBIGUOUS) else it
    })
}
