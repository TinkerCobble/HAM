package com.tinkercobble.ham

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import com.tinkercobble.ham.data.ScheduleWidget
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executors

abstract class ScheduleWidgetProvider : AppWidgetProvider() {
    internal abstract fun render(context: Context, manager: AppWidgetManager, id: Int)

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        worker.execute {
            try {
                ids.forEach { id -> runCatching { render(context, manager, id) } }
            } finally {
                pending?.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        onUpdate(context, manager, intArrayOf(id))
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in timeActions) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, javaClass))
            if (ids.isNotEmpty()) onUpdate(context, manager, ids)
        } else super.onReceive(context, intent)
    }

    companion object {
        private val worker = Executors.newSingleThreadExecutor()
        private val timeActions = setOf(Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED)

        fun requestAll(context: Context) {
            ScheduleWidget.entries.forEach { request(context, it) }
        }

        internal fun provider(widget: ScheduleWidget): Class<out ScheduleWidgetProvider> = when (widget) {
            ScheduleWidget.UPCOMING -> HamAgendaWidget::class.java
            ScheduleWidget.MONTH -> CalendarMonthWidget::class.java
            ScheduleWidget.WEEKS -> CalendarWeeksWidget::class.java
        }

        internal fun isPinned(context: Context, widget: ScheduleWidget): Boolean =
            AppWidgetManager.getInstance(context)
                .getAppWidgetIds(ComponentName(context, provider(widget))).isNotEmpty()

        internal fun request(context: Context, widget: ScheduleWidget, clear: Boolean = false) {
            val provider = provider(widget)
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, provider))
            if (ids.isEmpty()) return
            if (clear) manager.updateAppWidget(ids, when (widget) {
                ScheduleWidget.UPCOMING -> HamAgendaWidget.base(context)
                ScheduleWidget.MONTH -> CalendarGridWidget.base(context, R.layout.calendar_month_widget)
                ScheduleWidget.WEEKS -> CalendarGridWidget.base(context, R.layout.calendar_weeks_widget)
            })
            context.sendBroadcast(Intent(context, provider).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            })
        }
    }
}

internal fun CalendarWidgetSnapshot?.widgetSavedLabel(): String =
    this?.savedAt?.let {
        val formatter = DateTimeFormatter.ofPattern("MMM d, h:mm a").withZone(ZoneId.systemDefault())
        "Saved ${formatter.format(it)}"
    }.orEmpty()

internal fun widgetStatus(snapshot: CalendarWidgetSnapshot?): String? = when {
    snapshot == null -> "Open CinderDiem to load calendars"
    !snapshot.hasSelectedCalendars -> "Choose calendars in Settings → Widgets"
    else -> null
}

internal fun widgetColor(value: String?): Int {
    val fallback = Color.rgb(255, 180, 119)
    val color = runCatching { Color.parseColor(value) }.getOrElse { return fallback }
    // Keep provider colors legible against the dark widget surface.
    return if (Color.luminance(color) >= 0.27f) color else androidx.core.graphics.ColorUtils.blendARGB(color, Color.WHITE, 0.58f)
}
