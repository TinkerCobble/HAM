package com.tinkercobble.ham

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CalendarDisplay
import com.tinkercobble.ham.data.ScheduleWidget
import com.tinkercobble.ham.data.WidgetSchedule
import java.time.LocalDate

/** The existing receiver name keeps previously placed agenda widgets on the launcher. */
class HamAgendaWidget : ScheduleWidgetProvider() {
    internal override fun render(context: Context, manager: AppWidgetManager, id: Int) {
        val settings = CalendarWidgetSettings(context)
        val snapshot = runCatching { CalendarWidgetSnapshot.read(context, ScheduleWidget.UPCOMING) }.getOrNull()
        val today = LocalDate.now()
        val views = base(context)
        if (settings.todayOnly()) views.setTextViewText(R.id.widget_heading, "Today")
        val selection = settings.selection(ScheduleWidget.UPCOMING)?.sorted()?.joinToString(",") ?: "*"
        val adapterKey = CalendarWidgetSettings.digest(
            "$selection:${settings.showDetails(ScheduleWidget.UPCOMING)}:${settings.todayOnly()}")
        val adapter = Intent(context, UpcomingWidgetService::class.java)
            .setData(Uri.parse("widget://upcoming-rows/$id/$adapterKey"))
        views.setRemoteAdapter(R.id.widget_agenda_list, adapter)
        views.setPendingIntentTemplate(R.id.widget_agenda_list, CalendarWidgetNavigation.agendaTemplate(context, id))
        views.setEmptyView(R.id.widget_agenda_list, R.id.widget_agenda_empty)
        views.setTextViewText(R.id.widget_agenda_empty, widgetStatus(snapshot) ?: "No upcoming events")
        views.setViewVisibility(R.id.widget_agenda_list, View.VISIBLE)
        views.setTextViewText(R.id.widget_saved, snapshot.widgetSavedLabel())
        views.setOnClickPendingIntent(R.id.widget_heading, CalendarWidgetNavigation.openDay(context, today))
        views.setOnClickPendingIntent(R.id.widget_agenda_empty, CalendarWidgetNavigation.openDay(context, today))
        manager.updateAppWidget(id, views)
        @Suppress("DEPRECATION")
        manager.notifyAppWidgetViewDataChanged(id, R.id.widget_agenda_list)
    }

    companion object {
        internal fun base(context: Context): RemoteViews =
            RemoteViews(context.packageName, R.layout.calendar_upcoming_widget).apply {
                setOnClickPendingIntent(R.id.widget_quick_add, CalendarWidgetNavigation.quickAdd(context))
            }

        fun requestUpdate(context: Context) = ScheduleWidgetProvider.requestAll(context)
    }
}

class UpcomingWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = UpcomingWidgetRows(applicationContext)
}

internal class UpcomingWidgetRows(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    private data class Row(val day: LocalDate, val text: CharSequence, val event: AgendaEvent? = null)
    @Volatile private var rows = emptyList<Row>()

    override fun onCreate() = Unit
    override fun onDataSetChanged() {
        rows = runCatching { loadRows() }.getOrDefault(emptyList())
    }

    private fun loadRows(): List<Row> {
        val snapshot = CalendarWidgetSnapshot.read(context, ScheduleWidget.UPCOMING) ?: return emptyList()
        val settings = CalendarWidgetSettings(context)
        val today = LocalDate.now()
        val days = if (settings.todayOnly()) 1 else 7
        val dates = (0 until days).map { today.plusDays(it.toLong()) }
        val details = settings.showDetails(ScheduleWidget.UPCOMING)
        return WidgetSchedule.days(snapshot.events, dates).filter { it.events.isNotEmpty() }.flatMap { day ->
            val heading = CalendarDisplay.titleForDay(day.date, today)
            if (!details) listOf(Row(day.date, "$heading · ${day.events.size} " +
                if (day.events.size == 1) "event" else "events"))
            else listOf(Row(day.date, heading)) + day.events.map { event ->
                val time = if (event.allDay) "All day" else CalendarDisplay.time(event.start)
                val label = SpannableString("$time   ${WidgetSchedule.title(event)}")
                val color = widgetColor(snapshot.colors[event.calendarId])
                label.setSpan(ForegroundColorSpan(color), 0, time.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                Row(day.date, label, event)
            }
        }
    }

    override fun getViewAt(position: Int): RemoteViews? = rows.getOrNull(position)?.let { row ->
        RemoteViews(context.packageName, R.layout.calendar_widget_line).apply {
            setTextViewText(R.id.widget_line, row.text)
            if (row.event == null) setTextColor(R.id.widget_line, Color.rgb(255, 180, 119))
            setOnClickFillInIntent(R.id.widget_line, CalendarWidgetNavigation.agendaRow(row.day, row.event))
        }
    }

    override fun getCount() = rows.size
    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount() = 1
    override fun getItemId(position: Int) = position.toLong()
    override fun hasStableIds() = false
    override fun onDestroy() { rows = emptyList() }
}
