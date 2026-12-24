package com.tinkercobble.ham

import android.content.Context
import com.tinkercobble.ham.data.AgendaCache
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.AndroidCalendarProvider
import com.tinkercobble.ham.data.CalendarPreferenceStore
import com.tinkercobble.ham.data.CalendarProviderKind
import com.tinkercobble.ham.data.DavAccounts
import com.tinkercobble.ham.data.HomeAssistantClient
import com.tinkercobble.ham.data.IcsSubscriptions
import com.tinkercobble.ham.data.ScheduleWidget
import java.time.Instant

internal data class CalendarWidgetSnapshot(
    val events: List<AgendaEvent>,
    val colors: Map<String, String>,
    val savedAt: Instant?,
    val hasSelectedCalendars: Boolean
) {
    companion object {
        fun read(context: Context, widget: ScheduleWidget): CalendarWidgetSnapshot? {
            val client = HomeAssistantClient(context)
            val scope = client.server ?: "android-device"
            val cached = AgendaCache(context).load(scope) ?: return null
            val preferences = CalendarPreferenceStore(context).load(scope)
            val androidPrefs = context.getSharedPreferences("ham-android-calendars", Context.MODE_PRIVATE)
            val android = AndroidCalendarProvider(context)
            val enabled = androidPrefs.getBoolean("enabled", false) && android.canRead()
            val androidVisible = androidPrefs.getStringSet("visible", emptySet()).orEmpty()
            val currentAndroid = if (enabled) android.calendars().associateBy { it.id } else emptyMap()
            val davAccounts = DavAccounts(context).summaries().map { it.id }.toSet()
            val davVisible = context.getSharedPreferences("ham-dav-selection", Context.MODE_PRIVATE)
                .getStringSet("visible", emptySet()).orEmpty()
            val icsSubscriptions = IcsSubscriptions(context).summaries().map { "ics:${it.id}" }.toSet()
            val icsVisible = context.getSharedPreferences("ham-ics-selection", Context.MODE_PRIVATE)
                .getStringSet("visible", emptySet()).orEmpty()
            val selection = CalendarWidgetSettings(context).selection(widget)
            val selected = cached.calendars.filter { source ->
                val allowed = when (source.provider) {
                    CalendarProviderKind.HOME_ASSISTANT -> client.connected
                    CalendarProviderKind.ANDROID -> source.id in androidVisible &&
                        source.identityFingerprint != null &&
                        currentAndroid[source.id]?.identityFingerprint == source.identityFingerprint
                    CalendarProviderKind.CALDAV -> source.id in davVisible &&
                        davAccounts.any { source.id.startsWith("dav:$it:") }
                    CalendarProviderKind.ICS -> source.id in icsVisible && source.id in icsSubscriptions
                }
                allowed && source.id !in preferences.hidden && source.id !in preferences.mirrorHidden &&
                    source.id !in preferences.removed &&
                    (selection == null || CalendarWidgetSettings.calendarKey(source) in selection)
            }
            val allowedSources = selected.map { it.provider to it.id }.toSet()
            return CalendarWidgetSnapshot(
                cached.events.filter { (it.provider to it.calendarId) in allowedSources },
                selected.mapNotNull { source ->
                    (preferences.colors[source.id] ?: source.haColor)?.let { source.id to it }
                }.toMap(),
                cached.savedAt, selected.isNotEmpty())
        }
    }
}
