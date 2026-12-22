package com.tinkercobble.ham

import com.tinkercobble.ham.data.CalendarProviderKind
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.WallCalendarPreferences
import com.tinkercobble.ham.data.WallCalendarStartDay
import com.tinkercobble.ham.data.WallCalendarWeeks
import com.tinkercobble.ham.data.normalizeWallColor
import com.tinkercobble.ham.data.wallCalendarKey
import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class WallCalendarTest {
    @Test fun wallWeekStartCanFollowTheAppChooseAWeekdayOrMoveWithToday() {
        val today = LocalDate.of(2026, 12, 31)
        val appStart = DayOfWeek.MONDAY
        fun rowStart(choice: WallCalendarStartDay, date: LocalDate = today): LocalDate {
            val weeks = WallCalendarWeeks(date, choice.firstDay(date, appStart))
            return weeks.startOf(weeks.rowFor(date))
        }
        assertEquals(LocalDate.of(2026, 12, 28), rowStart(WallCalendarStartDay.read(null)))
        assertEquals(LocalDate.of(2026, 12, 28), rowStart(WallCalendarStartDay.read("unknown")))
        assertEquals(LocalDate.of(2026, 12, 27), rowStart(WallCalendarStartDay.read("SUNDAY")))
        assertEquals(LocalDate.of(2026, 12, 30), rowStart(WallCalendarStartDay.WEDNESDAY))
        assertEquals(today, rowStart(WallCalendarStartDay.TODAY))
        assertEquals(today.plusDays(1), rowStart(WallCalendarStartDay.TODAY, today.plusDays(1)))
    }

    @Test fun todayStartsItsWeekAndRowsCrossMonthAndYearWithoutRepeatingDays() {
        val today = LocalDate.of(2027, 12, 31)
        val weeks = WallCalendarWeeks(today, DayOfWeek.MONDAY)
        val currentWeek = weeks.startOf(weeks.rowFor(today))
        assertEquals(LocalDate.of(2027, 12, 27), currentWeek)
        assertEquals(LocalDate.of(2028, 1, 3), weeks.startOf(weeks.rowFor(today) + 1))
        assertTrue(weeks.range.contains(today))
        assertTrue(weeks.range.contains(today.plusWeeks(4)))
        assertEquals(weeks.count * 7, weeks.range.days.toSet().size)
    }

    @Test fun defaultIsMonthAndCalendarColorsFollowTheirSourceUntilOverridden() {
        val first = CalendarSource("dav:first", "Fixture", 0, haColor = "#357648",
            provider = CalendarProviderKind.CALDAV)
        val second = first.copy(id = "dav:second", haColor = "#AC3912")
        val defaults = WallCalendarPreferences()
        assertFalse(defaults.weekByDefault)
        assertTrue(defaults.shows(first))
        assertEquals("#357648", defaults.color(first))
        val chosen = defaults.copy(selected = setOf(first.wallCalendarKey),
            colors = mapOf(first.wallCalendarKey to "#CD1324"))
        assertTrue(chosen.shows(first))
        assertFalse(chosen.shows(second))
        assertEquals("#CD1324", chosen.color(first))
        assertEquals("#AC3912", chosen.color(second))
        assertEquals("#224344", chosen.copy(colors = emptyMap()).color(first.copy(haColor = "#224344")))
        assertFalse(defaults.copy(selected = emptySet()).shows(first))
        assertEquals("#ED12A3", normalizeWallColor(" ed12a3 "))
        assertNull(normalizeWallColor("#1234"))
    }

    @Test fun recycledAndroidRowIdDoesNotInheritWallChoices() {
        val source = CalendarSource("android:7", "Fixture", 0, provider = CalendarProviderKind.ANDROID,
            identityFingerprint = "owner-a")
        val settings = WallCalendarPreferences(selected = setOf(source.wallCalendarKey),
            colors = mapOf(source.wallCalendarKey to "#AAAAAA"))
        val replacement = source.copy(identityFingerprint = "owner-b")
        assertFalse(settings.shows(replacement))
        assertNull(settings.color(replacement))
    }
}

