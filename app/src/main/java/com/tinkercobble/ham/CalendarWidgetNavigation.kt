package com.tinkercobble.ham

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.tinkercobble.ham.data.AgendaEvent
import java.time.LocalDate
import java.util.UUID

internal data class CalendarWidgetNavigation(val day: LocalDate, val add: Boolean,
    val eventKey: String?, private val tap: UUID = UUID.randomUUID()) {
    companion object {
        private const val OPEN = "com.tinkercobble.ham.OPEN_WIDGET_DAY"
        private const val ADD = "com.tinkercobble.ham.WIDGET_QUICK_ADD"
        private const val DAY = "widget_day"
        private const val EVENT = "widget_event"

        fun eventKey(event: AgendaEvent) = CalendarWidgetSettings.digest(event.identity)

        fun parse(intent: Intent?): CalendarWidgetNavigation? {
            val action = intent?.action ?: return null
            if (action != OPEN && action != ADD) return null
            val input = intent.getStringExtra(DAY)
            val day = if (input == null) LocalDate.now()
                else runCatching { LocalDate.parse(input) }.getOrNull() ?: return null
            val today = LocalDate.now()
            if (day.isBefore(today.minusYears(1)) || day.isAfter(today.plusYears(1))) return null
            val event = intent.getStringExtra(EVENT)?.takeIf { it.matches(Regex("[a-f0-9]{64}")) }
            return CalendarWidgetNavigation(day, action == ADD, event)
        }

        private fun activity(context: Context, action: String): Intent =
            Intent(context, MainActivity::class.java).setAction(action)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP)

        fun openDay(context: Context, day: LocalDate): PendingIntent = PendingIntent.getActivity(
            context, 0, activity(context, OPEN).setData(Uri.parse("widget://day/$day")).putExtra(DAY, day.toString()),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        fun quickAdd(context: Context): PendingIntent = PendingIntent.getActivity(
            context, 0, activity(context, ADD), PendingIntent.FLAG_IMMUTABLE)

        fun agendaTemplate(context: Context, id: Int): PendingIntent = PendingIntent.getActivity(
            context, id, activity(context, OPEN).setData(Uri.parse("widget://upcoming/$id")),
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        fun agendaRow(day: LocalDate, event: AgendaEvent?): Intent =
            Intent().putExtra(DAY, day.toString()).apply {
                event?.let { putExtra(EVENT, eventKey(it)) }
            }
    }
}
