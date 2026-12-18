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
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CalendarDisplay
import com.tinkercobble.ham.data.MonthLayout
import com.tinkercobble.ham.data.ScheduleWidget
import com.tinkercobble.ham.data.WeekStartPreferenceStore
import com.tinkercobble.ham.data.WidgetDay
import com.tinkercobble.ham.data.WidgetSchedule
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

abstract class CalendarGridWidget : ScheduleWidgetProvider() {
    internal abstract val widget: ScheduleWidget
    internal abstract val layout: Int
    internal override fun render(context: Context, manager: AppWidgetManager, id: Int) {
        val options = manager.getAppWidgetOptions(id)
        val snapshot = runCatching { CalendarWidgetSnapshot.read(context, widget) }.getOrNull()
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
            RemoteViews(sizes.associateWith { gridViews(context, snapshot, it.width.toInt(), it.height.toInt()) })
        } else {
            RemoteViews(gridViews(context, snapshot, maxWidth, minHeight),
                gridViews(context, snapshot, minWidth, maxHeight))
        }
        manager.updateAppWidget(id, views)
    }

    internal fun gridViews(context: Context, snapshot: CalendarWidgetSnapshot?, width: Int, height: Int,
        today: LocalDate = LocalDate.now()): RemoteViews {
        val views = base(context, layout)
        val firstDay = WeekStartPreferenceStore(context).load().firstDay()
        val settings = CalendarWidgetSettings(context)
        val showTitles = settings.showDetails(widget)
        val showTimes = if (widget == ScheduleWidget.MONTH) settings.monthShowsTimes() else settings.weeksShowTimes()
        val dates = if (widget == ScheduleWidget.MONTH) WidgetSchedule.monthDates(today, firstDay)
            else WidgetSchedule.weekDates(today, firstDay, settings.weekCount())
        val weekDays = RemoteViews(context.packageName, R.layout.calendar_widget_weekdays)
        MonthLayout.weekdays(firstDay).forEach { day ->
            val cell = RemoteViews(context.packageName, R.layout.calendar_widget_weekday)
            cell.setTextViewText(R.id.widget_weekday, day.getDisplayName(TextStyle.SHORT, Locale.getDefault()))
            weekDays.addView(R.id.widget_week_cells, cell)
        }
        val heading = if (widget == ScheduleWidget.MONTH) today.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
            else weekHeading(dates.first(), dates.last())
        views.setTextViewText(R.id.widget_heading, heading)
        views.setOnClickPendingIntent(R.id.widget_heading, CalendarWidgetNavigation.openDay(context, today))
        views.addView(R.id.widget_month_weeks, weekDays)
        val days = WidgetSchedule.days(snapshot?.events.orEmpty(), dates)
        val weeks = days.chunked(7)
        val fontScale = context.resources.configuration.fontScale.coerceAtLeast(1f)
        // Android supplies the widget's available size. Budget event rows after the
        // heading, weekday strip, footer, day number, and margins in each week.
        val eventHeight = (height - 62) / weeks.size - 7 - (14 * fontScale).toInt()
        val titleLines = if (eventHeight >= 70 * fontScale) 2 else 1
        val titleHeight = (titleLines * 13 * fontScale).toInt() + 1
        val timeHeight = (12 * fontScale).toInt()
        val overflowHeight = (10 * fontScale).toInt()
        val available = if (showTitles && width >= 210) eventHeight else 0
        weeks.forEach { week ->
            val row = RemoteViews(context.packageName, R.layout.calendar_widget_week)
            week.forEach { day ->
                row.addView(R.id.widget_week_cells, dayCell(context, day, today,
                    snapshot?.colors.orEmpty(), available, titleLines, titleHeight,
                    if (showTimes) timeHeight else 0, overflowHeight))
            }
            views.addView(R.id.widget_month_weeks, row)
        }
        views.setTextViewText(R.id.widget_saved, widgetStatus(snapshot) ?: snapshot.widgetSavedLabel())
        return views
    }

    private fun weekHeading(start: LocalDate, end: LocalDate): String {
        val day = DateTimeFormatter.ofPattern(if (start.year == end.year) "MMM d" else "MMM d, yyyy")
        return "${start.format(day)} – ${end.format(day)}"
    }

    private fun dayCell(context: Context, day: WidgetDay, today: LocalDate, colors: Map<String, String>,
        eventHeight: Int, titleLines: Int, titleHeight: Int, timeHeight: Int,
        overflowHeight: Int): RemoteViews {
        val cell = RemoteViews(context.packageName, R.layout.calendar_widget_day)
        if (day.date == today) cell.setInt(R.id.widget_day, "setBackgroundResource", R.drawable.calendar_widget_today)
        if (widget == ScheduleWidget.MONTH && day.date.month != today.month) cell.setTextColor(R.id.widget_day_number, Color.rgb(184, 159, 146))
        cell.setTextViewText(R.id.widget_day_number, day.date.dayOfMonth.toString())
        if (eventHeight >= titleHeight && day.events.isNotEmpty()) {
            var remaining = eventHeight
            var displayed = 0
            val candidates = day.events.take(4)
            for (event in candidates) {
                val hasMore = displayed + 1 < day.events.size
                val reserve = if (hasMore && displayed > 0) overflowHeight else 0
                if (remaining < titleHeight + reserve) break
                val localStart = AgendaEvent.instant(event.start)?.atZone(ZoneId.systemDefault())
                val timeFits = timeHeight > 0 && !event.allDay && localStart?.toLocalDate() == day.date &&
                    remaining >= titleHeight + timeHeight + reserve
                cell.addView(R.id.widget_day_list, eventView(context, event,
                    widgetColor(colors[event.calendarId]), titleLines, timeFits))
                remaining -= titleHeight + if (timeFits) timeHeight else 0
                displayed++
            }
            if (day.events.size > displayed && remaining >= overflowHeight) {
                cell.setTextViewText(R.id.widget_day_overflow, "+${day.events.size - displayed}")
                cell.setViewVisibility(R.id.widget_day_overflow, View.VISIBLE)
            }
        } else if (day.events.isNotEmpty()) {
            cell.setTextViewText(R.id.widget_day_dots, dots(day, colors))
            cell.setViewVisibility(R.id.widget_day_dots, View.VISIBLE)
        }
        cell.setContentDescription(R.id.widget_day,
            day.date.format(DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.FULL)) +
                when (day.events.size) { 0 -> ""; 1 -> ", 1 event"; else -> ", ${day.events.size} events" })
        cell.setOnClickPendingIntent(R.id.widget_day, CalendarWidgetNavigation.openDay(context, day.date))
        return cell
    }

    private fun eventView(context: Context, event: AgendaEvent, color: Int,
        titleLines: Int, showTimes: Boolean): RemoteViews =
        RemoteViews(context.packageName, R.layout.calendar_widget_day_event).apply {
            val label = SpannableString("• " + WidgetSchedule.title(event)).apply {
                setSpan(ForegroundColorSpan(color), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            setTextViewText(R.id.widget_event_title, label)
            setInt(R.id.widget_event_title, "setMaxLines", titleLines)
            if (showTimes) {
                setTextViewText(R.id.widget_event_time, CalendarDisplay.time(event.start))
                setViewVisibility(R.id.widget_event_time, View.VISIBLE)
            }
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
        internal fun base(context: Context, layout: Int): RemoteViews =
            RemoteViews(context.packageName, layout).apply {
                // A launcher can reapply these actions to the existing widget instead of inflating it.
                removeAllViews(R.id.widget_month_weeks)
            }
    }
}
