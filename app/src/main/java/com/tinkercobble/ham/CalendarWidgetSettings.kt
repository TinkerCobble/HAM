package com.tinkercobble.ham

import android.content.Context
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.HomeAssistantClient
import com.tinkercobble.ham.data.ScheduleWidget
import java.security.MessageDigest

internal class CalendarWidgetSettings(context: Context) {
    private val prefs = context.getSharedPreferences("ham-widget-privacy", Context.MODE_PRIVATE)
    private val scope = scope(context)

    fun selection(widget: ScheduleWidget): Set<String>? =
        prefs.getStringSet(key(widget, "calendars"), null)?.toSet()

    fun setSelection(widget: ScheduleWidget, selection: Set<String>?): Boolean =
        prefs.edit().putStringSet(key(widget, "calendars"), selection).commit()

    fun showDetails(widget: ScheduleWidget): Boolean = prefs.getBoolean(detailsKey(widget), false)

    fun setDetails(widget: ScheduleWidget, enabled: Boolean): Boolean =
        prefs.edit().putBoolean(detailsKey(widget), enabled).commit()

    fun monthShowsTimes(): Boolean = prefs.getBoolean("month-show-times", false)

    fun setMonthShowsTimes(enabled: Boolean): Boolean =
        prefs.edit().putBoolean("month-show-times", enabled).commit()

    fun todayOnly(): Boolean = prefs.getBoolean("upcoming-today-only", false)

    fun setTodayOnly(enabled: Boolean): Boolean =
        prefs.edit().putBoolean("upcoming-today-only", enabled).commit()

    private fun key(widget: ScheduleWidget, property: String) =
        "${widget.name}-$property-${digest(scope)}"

    private fun detailsKey(widget: ScheduleWidget) =
        if (widget == ScheduleWidget.UPCOMING) "show-details" else "month-show-details"

    companion object {
        fun scope(context: Context): String = HomeAssistantClient(context).server ?: "android-device"

        fun calendarKey(source: CalendarSource): String = digest(
            "${source.provider}\n${source.id}\n${source.identityFingerprint.orEmpty()}")

        fun digest(value: String): String = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}
