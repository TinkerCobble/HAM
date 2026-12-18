package com.tinkercobble.ham

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.util.SizeF
import android.widget.RemoteViews
import com.tinkercobble.ham.data.MonthLayout
import com.tinkercobble.ham.data.ScheduleWidget
import com.tinkercobble.ham.data.WeekStartPreferenceStore
import com.tinkercobble.ham.data.WidgetDay
import com.tinkercobble.ham.data.WidgetSchedule
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class CalendarMonthWidget : ScheduleWidgetProvider() {
    internal override fun render(context: Context, manager: AppWidgetManager, id: Int) {
        val options = manager.getAppWidgetOptions(id)
        val snapshot = runCatching { CalendarWidgetSnapshot.read(context, ScheduleWidget.MONTH) }.getOrNull()
        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        val maxWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, minWidth)
        val maxHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, minHeight)
        @Suppress("DEPRECATION")
        val sizes = if (Build.VERSION.SDK_INT >= 31) {
            options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty()
                .distinct().take(4)
        } else emptyList()
        val views = if (Build.VERSION.SDK_INT >= 31 && sizes.isNotEmpty()) {
            RemoteViews(sizes.associateWith { monthViews(context, snapshot, it.width.toInt(), it.height.toInt()) })
        } else {
            RemoteViews(monthViews(context, snapshot, maxWidth, minHeight),
                monthViews(context, snapshot, minWidth, maxHeight))
        }
        manager.updateAppWidget(id, views)
    }

    internal fun monthViews(context: Context, snapshot: CalendarWidgetSnapshot?, width: Int, height: Int,
        today: LocalDate = LocalDate.now()): RemoteViews {
        val views = base(context)
        val firstDay = WeekStartPreferenceStore(context).load().firstDay()
        val details = CalendarWidgetSettings(context).showDetails(ScheduleWidget.MONTH)
        val weekDays = RemoteViews(context.packageName, R.layout.calendar_widget_weekdays)
        MonthLayout.weekdays(firstDay).forEach { day ->
            val cell = RemoteViews(context.packageName, R.layout.calendar_widget_weekday)
            cell.setTextViewText(R.id.widget_weekday, day.getDisplayName(TextStyle.SHORT, Locale.getDefault()))
            weekDays.addView(R.id.widget_week_cells, cell)
        }
        views.setTextViewText(R.id.widget_heading, today.format(DateTimeFormatter.ofPattern("MMMM yyyy")))
        views.setOnClickPendingIntent(R.id.widget_heading, CalendarWidgetNavigation.openDay(context, today))
        views.addView(R.id.widget_month_weeks, weekDays)
        val dates = WidgetSchedule.monthDates(today, firstDay)
        val days = WidgetSchedule.days(snapshot?.events.orEmpty(), dates)
        days.chunked(7).forEach { week ->
            val row = RemoteViews(context.packageName, R.layout.calendar_widget_week)
            week.forEach { day ->
                row.addView(R.id.widget_week_cells, dayCell(context, day, today,
                    snapshot?.colors.orEmpty(), details && width >= 335 && height >= 230))
            }
            views.addView(R.id.widget_month_weeks, row)
        }
        views.setTextViewText(R.id.widget_saved, widgetStatus(snapshot) ?: snapshot.widgetSavedLabel())
        if (height >= 290 && snapshot?.hasSelectedCalendars == true) {
            val events = days.first { it.date == today }.events
            val summary = when {
                events.isEmpty() -> "Today · No events"
                details -> "Today · " + events.take(2).joinToString(" · ", transform = WidgetSchedule::title)
                events.size == 1 -> "Today · 1 event"
                else -> "Today · ${events.size} events"
            }
            views.setTextViewText(R.id.widget_month_agenda, summary)
            views.setViewVisibility(R.id.widget_month_agenda, View.VISIBLE)
            views.setOnClickPendingIntent(R.id.widget_month_agenda, CalendarWidgetNavigation.openDay(context, today))
        }
        return views
    }

    private fun dayCell(context: Context, day: WidgetDay, today: LocalDate, colors: Map<String, String>,
        showTitle: Boolean): RemoteViews {
        val cell = RemoteViews(context.packageName, R.layout.calendar_widget_day)
        if (day.date == today) cell.setInt(R.id.widget_day, "setBackgroundResource", R.drawable.calendar_widget_today)
        if (day.date.month != today.month) cell.setTextColor(R.id.widget_day_number, Color.rgb(184, 159, 146))
        cell.setTextViewText(R.id.widget_day_number, day.date.dayOfMonth.toString())
        cell.setContentDescription(R.id.widget_day,
            day.date.format(DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.FULL)) +
                if (day.events.isEmpty()) "" else ", ${day.events.size} events")
        val eventLabel = if (showTitle && day.events.isNotEmpty()) {
            val event = day.events.first()
            cell.setTextColor(R.id.widget_day_events, widgetColor(colors[event.calendarId]))
            WidgetSchedule.title(event)
        } else dots(day, colors)
        cell.setTextViewText(R.id.widget_day_events, eventLabel)
        cell.setViewVisibility(R.id.widget_day_events, if (eventLabel.isEmpty()) View.GONE else View.VISIBLE)
        cell.setOnClickPendingIntent(R.id.widget_day, CalendarWidgetNavigation.openDay(context, day.date))
        return cell
    }

    private fun dots(day: WidgetDay, colors: Map<String, String>): CharSequence {
        val visible = day.events.map { widgetColor(colors[it.calendarId]) }.distinct().take(3)
        return SpannableString("●".repeat(visible.size)).apply {
            visible.forEachIndexed { index, color ->
                setSpan(ForegroundColorSpan(color), index, index + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    companion object {
        internal fun base(context: Context): RemoteViews =
            RemoteViews(context.packageName, R.layout.calendar_month_widget).apply {
                // A launcher can reapply these actions to the existing widget instead of inflating it.
                removeAllViews(R.id.widget_month_weeks)
                setTextViewText(R.id.widget_month_agenda, "")
                setViewVisibility(R.id.widget_month_agenda, View.GONE)
            }
    }
}
