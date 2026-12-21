package com.tinkercobble.ham.data

import android.content.Context
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

internal data class WallCalendarPreferences(
    val selected: Set<String>? = null,
    val colors: Map<String, String> = emptyMap(),
    val openOnLaunch: Boolean = false,
    val weekByDefault: Boolean = false,
    val showMonthTimes: Boolean = false,
    val stayAwake: Boolean = false,
    val dimAtNight: Boolean = false,
) {
    fun shows(source: CalendarSource) = selected?.contains(source.wallCalendarKey) ?: true

    fun color(source: CalendarSource): String? =
        colors[source.wallCalendarKey] ?: source.haColor
}

// Android calendar row IDs can be reassigned. Keep choices bound to the same account/calendar.
internal val CalendarSource.wallCalendarKey: String
    get() = if (provider == CalendarProviderKind.ANDROID)
        id + ":" + (identityFingerprint ?: logicalIdentity ?: source) else id

internal class WallCalendarStore(context: Context) {
    private val store = context.getSharedPreferences("ham-wall-calendar", Context.MODE_PRIVATE)

    fun load(): WallCalendarPreferences {
        val colors = runCatching { JSONObject(store.getString("colors", "{}") ?: "{}") }
            .getOrElse { JSONObject() }
        return WallCalendarPreferences(
            store.getStringSet("selected", null)?.toSet(),
            colors.keys().asSequence().mapNotNull { key ->
                normalizeWallColor(colors.optString(key))?.let { key to it }
            }.toMap(),
            store.getBoolean("open", false),
            store.getBoolean("week", false),
            store.getBoolean("times", false),
            store.getBoolean("awake", false),
            store.getBoolean("dim", false),
        )
    }

    fun save(settings: WallCalendarPreferences): Boolean = store.edit()
        .putStringSet("selected", settings.selected)
        .putString("colors", JSONObject(settings.colors).toString())
        .putBoolean("open", settings.openOnLaunch)
        .putBoolean("week", settings.weekByDefault)
        .putBoolean("times", settings.showMonthTimes)
        .putBoolean("awake", settings.stayAwake)
        .putBoolean("dim", settings.dimAtNight)
        .commit()
}

internal fun normalizeWallColor(text: String): String? =
    text.trim().removePrefix("#").takeIf { it.matches(Regex("[0-9a-fA-F]{6}")) }
        ?.uppercase(java.util.Locale.ROOT)?.let { "#$it" }

/** One row per week, including across month and year boundaries. */
internal class WallCalendarWeeks(today: LocalDate, firstDay: DayOfWeek) {
    private val monthRange = MonthAgenda.range(today)
    val first: LocalDate = monthRange.start.with(TemporalAdjusters.previousOrSame(firstDay))
    val last: LocalDate = monthRange.endExclusive.minusDays(1)
        .with(TemporalAdjusters.previousOrSame(firstDay))
    val range = DateRange(first, last.plusWeeks(1))
    val count = rowFor(last) + 1

    fun rowFor(day: LocalDate): Int =
        (java.time.temporal.ChronoUnit.DAYS.between(first, day) / 7).toInt()

    fun startOf(row: Int): LocalDate = first.plusWeeks(row.toLong())
}

