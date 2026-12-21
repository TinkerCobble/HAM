package com.tinkercobble.ham

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.ViewModelProvider
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.CalendarView
import com.tinkercobble.ham.data.MonthLayout
import com.tinkercobble.ham.data.QuickAddDraft
import com.tinkercobble.ham.data.QuickAddDraftStore
import com.tinkercobble.ham.ui.HamViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MonthAgendaInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun monthWeeks(first: LocalDate, model: HamViewModel): List<List<LocalDate>> {
        val locale = compose.activity.resources.configuration.locales[0]
        val firstDay = compose.runOnIdle { model.weekStart.value.firstDay(locale) }
        return MonthLayout.cells(first, first.lengthOfMonth(), firstDay).chunked(7)
    }

    @Test fun formatSwitchAnchorsEveryLayoutToToday() {
        val model = compose.runOnUiThread { ViewModelProvider(compose.activity)[HamViewModel::class.java] }
        compose.waitUntil(10_000) { !model.loading.value }
        compose.runOnUiThread {
            model.androidEnabled.value = false
            model.calendars.value = listOf(CalendarSource("calendar.format_fixture", "Format fixture", 0))
        }
        compose.onNodeWithText("Format").performClick()
        repeat(CalendarView.entries.size) {
            val expected = compose.runOnUiThread {
                model.calendarAnchor.value = LocalDate.now().minusMonths(3)
                model.selectMonthDay(model.calendarAnchor.value.plusDays(2))
                model.calendarView.value.next()
            }
            compose.onNodeWithText("Format").performClick()
            compose.runOnUiThread {
                assertEquals(expected, model.calendarView.value)
                assertEquals(LocalDate.now(), model.calendarAnchor.value)
                assertEquals(LocalDate.now(), model.selectedDate.value)
                assertEquals(LocalDate.now(), model.monthSelectedDate)
            }
        }
    }

    @Test fun dateTileBringsTheReadableTodaySquareIntoView() {
        val today = LocalDate.now()
        val source = CalendarSource("calendar.today_fixture", "Today fixture", 0)
        val model = compose.runOnUiThread { ViewModelProvider(compose.activity)[HamViewModel::class.java] }
        compose.waitUntil(10_000) { !model.loading.value }
        compose.runOnUiThread {
            model.androidEnabled.value = false
            model.calendars.value = listOf(source)
            val early = today.withDayOfMonth(1)
            model.events.value = (1..40).map { index ->
                AgendaEvent(source.id, source.name, "Fixture event $index with a title for a tall week",
                    early.toString(), early.plusDays(1).toString(), true, "", "", "fixture-$index", null)
            }
        }
        compose.onNodeWithText("Format").performClick()
        compose.runOnUiThread {
            model.calendarView.value = CalendarView.entries.first { it != CalendarView.MONTH }
            model.calendarAnchor.value = today.minusMonths(2)
        }
        val label = today.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        val cell = hasContentDescription("$label,", substring = true) and
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Today")
        compose.onNodeWithContentDescription("Go to today").performClick()
        compose.runOnUiThread {
            assertEquals(CalendarView.MONTH, model.calendarView.value)
            assertEquals(today, model.calendarAnchor.value)
        }
        val dayNumber = compose.onNode(hasText(today.dayOfMonth.toString()) and hasAnyAncestor(cell),
            useUnmergedTree = true)
        dayNumber.assertIsDisplayed()
        compose.onNodeWithContentDescription("Go to today").performClick()
        dayNumber.assertIsDisplayed()
    }

    @Test fun monthDayShowsSupportingDocumentsAndReturnsToDayMenu() {
        val day = LocalDate.now()
        val source = CalendarSource("calendar.document_fixture", "Document fixture", 0)
        val model = compose.runOnUiThread { ViewModelProvider(compose.activity)[HamViewModel::class.java] }
        compose.waitUntil(10_000) { !model.loading.value }
        compose.runOnUiThread {
            model.androidEnabled.value = false
            model.calendars.value = listOf(source)
            model.events.value = listOf(
                AgendaEvent(source.id, source.name, "Sample schedule", day.toString(),
                    day.plusDays(1).toString(), true, "Flyer: https://example.org/schedule.pdf",
                    "", "document-fixture", null),
                AgendaEvent(source.id, source.name, "No document", day.toString(),
                    day.plusDays(1).toString(), true, "", "", "plain-fixture", null),
            )
        }
        compose.onNodeWithText("Format").performClick()
        compose.runOnUiThread {
            model.calendarView.value = CalendarView.MONTH
            model.calendarAnchor.value = day
            model.selectMonthDay(day)
        }
        val label = day.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        compose.onNode(hasContentDescription("$label, 2 events", substring = true)).performClick()
        compose.onNodeWithText("Supporting documents").performClick()
        compose.onNodeWithText("schedule.pdf").assertIsDisplayed()
        compose.onNodeWithText("No supporting documents are linked to this day's events.").assertDoesNotExist()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText("View day agenda").assertIsDisplayed()
    }

    @Test fun monthGridShowsEveryEventAndGrowsTheWeek() {
        val date = LocalDate.of(2026, 12, 1)
        val source = CalendarSource("calendar.sample", "Sample calendar", 0)
        val titles = (1..23).map { "Fixture ${it.toString().padStart(2, '0')}" } +
            "Final event with a deliberately long title that wraps across several lines"
        val model = compose.runOnUiThread {
            ViewModelProvider(compose.activity)[HamViewModel::class.java]
        }
        compose.waitUntil(10_000) { !model.loading.value }
        compose.runOnUiThread {
            model.androidEnabled.value = false
            check(!model.hasAgendaSource)
            model.calendars.value = listOf(source)
            model.events.value = titles.mapIndexed { index, title ->
                val allDay = index < 8
                val minute = (index - 8).coerceAtLeast(0).toString().padStart(2, '0')
                val start = if (allDay) date.toString() else "${date}T09:$minute:00"
                val end = if (allDay) date.plusDays(1).toString() else "${date}T10:$minute:00"
                AgendaEvent(source.id, source.name, title, start, end, allDay, "", "", title, null)
            }
        }
        compose.onNodeWithText("Format").performClick()
        compose.runOnUiThread {
            model.calendarView.value = CalendarView.MONTH
            model.actualToday.value = date
            model.calendarAnchor.value = date
        }

        val dateLabel = DateTimeFormatter.ofPattern("EEE, MMM d")
        val busyDay = hasContentDescription("${date.format(dateLabel)}, ${titles.size} events", substring = true)
        val busyCell = compose.onNode(busyDay)
        val quietCell = compose.onNodeWithContentDescription("${date.plusDays(1).format(dateLabel)}, 0 events")
        val busyBounds = busyCell.getUnclippedBoundsInRoot()
        val quietBounds = quietCell.getUnclippedBoundsInRoot()
        assertEquals(busyBounds.top, quietBounds.top)
        assertEquals(busyBounds.bottom, quietBounds.bottom)
        val nextWeek = compose.onNodeWithContentDescription("${date.plusWeeks(1).format(dateLabel)}, 0 events")
        fun eventNode(title: String) =
            compose.onNode(hasText(title) and hasAnyAncestor(busyDay), useUnmergedTree = true)

        titles.forEach { title ->
            val event = eventNode(title)
            event.assertExists()
            assertTrue(event.getUnclippedBoundsInRoot().bottom <= busyBounds.bottom)
            val layouts = mutableListOf<TextLayoutResult>()
            event.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val result = layouts.single()
            assertFalse("Title clipped vertically: $title", result.didOverflowHeight)
            assertEquals(title.length, result.getLineEnd(result.lineCount - 1, visibleEnd = true))
            repeat(result.lineCount) { line ->
                assertFalse(result.isLineEllipsized(line))
                // Layout widths are rounded to whole pixels, but line edges can be fractional.
                assertTrue("Title clipped horizontally: $title, edge ${result.getLineRight(line)}, " +
                    "width ${result.size.width}", result.getLineRight(line) <= result.size.width + 1f)
            }
        }
        eventNode(titles.first()).assertIsDisplayed()
        eventNode(titles.last()).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("calendar-agenda").performScrollToIndex(1)
        nextWeek.assertIsDisplayed()
    }

    @Test fun monthCalendarVisibilityAndAllDayTreatment() {
        val date = LocalDate.of(2026, 12, 1)
        val activities = CalendarSource("calendar.layout_activities", "Activities fixture", 0)
        val home = CalendarSource("calendar.layout_home", "Home fixture", 0)
        val model = compose.runOnUiThread {
            ViewModelProvider(compose.activity)[HamViewModel::class.java]
        }
        compose.waitUntil(10_000) { !model.loading.value }
        compose.runOnUiThread {
            model.androidEnabled.value = false
            check(!model.hasAgendaSource)
            model.calendars.value = listOf(activities, home)
            model.calendarPreferences.value = model.calendarPreferences.value.copy(
                hidden = model.calendarPreferences.value.hidden - setOf(activities.id, home.id),
                defaultId = activities.id,
                view = CalendarView.MONTH,
            )
            model.events.value = listOf(
                AgendaEvent(activities.id, activities.name, "All-day fixture", date.toString(),
                    date.plusDays(1).toString(), true, "", "", "all-day", null),
                AgendaEvent(home.id, home.name, "Timed fixture", "${date}T14:00:00",
                    "${date}T15:00:00", false, "", "", "timed", null),
            )
        }
        compose.onNodeWithText("Format").performClick()
        compose.runOnUiThread {
            model.calendarView.value = CalendarView.MONTH
            model.actualToday.value = date
            model.calendarAnchor.value = date
        }

        compose.runOnUiThread {
            model.calendarPreferences.value = model.calendarPreferences.value.copy(view = CalendarView.MONTH)
        }

        val day = hasContentDescription(date.format(DateTimeFormatter.ofPattern("EEE, MMM d")), substring = true)
        val allDay = hasText("All-day fixture") and hasAnyAncestor(day)
        val timed = hasText("Timed fixture") and hasAnyAncestor(day)
        val allDayStyle = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "All day")
        val timedStyle = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Timed event")
        compose.onNode(allDay and hasAnyAncestor(allDayStyle), useUnmergedTree = true).assertIsDisplayed()
        compose.onNode(timed and hasAnyAncestor(timedStyle), useUnmergedTree = true).assertIsDisplayed()
        compose.onNode(allDay and hasAnyAncestor(timedStyle), useUnmergedTree = true).assertDoesNotExist()

        val toggle = compose.onNode(hasText("Activities fixture") and
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        val compact = compose.onAllNodes(hasText("Hide list")).fetchSemanticsNodes().isEmpty()
        if (compact) compose.onNode(hasText("Calendars") and hasClickAction()).performClick()
        toggle.assertIsDisplayed().assertIsOn().performClick().assertIsOff()
        if (compact) compose.onNodeWithText("Done").performClick()
        compose.onNode(allDay, useUnmergedTree = true).assertDoesNotExist()
        compose.onNode(timed, useUnmergedTree = true).assertIsDisplayed()
        compose.runOnIdle {
            assertTrue(activities.id in model.calendarPreferences.value.hidden)
            assertEquals(activities.id, model.calendarPreferences.value.defaultId)
            assertEquals(2, model.events.value.size)
        }

        if (compact) compose.onNode(hasText("Calendars") and hasClickAction()).performClick()
        toggle.assertIsOff().performClick().assertIsOn()
        if (compact) compose.onNodeWithText("Done").performClick()
        compose.onNode(allDay, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test fun returningToCurrentMonthStartsTheAgendaAtToday() {
        val today = LocalDate.of(2026, 12, 5)
        val first = today.withDayOfMonth(1)
        val source = CalendarSource("calendar.sample", "Sample calendar", 0)
        fun event(title: String, start: LocalDate, end: LocalDate) =
            AgendaEvent(source.id, source.name, title, start.toString(), end.toString(),
                true, "", "", title, null)
        val model = compose.runOnUiThread {
            ViewModelProvider(compose.activity)[HamViewModel::class.java]
        }
        compose.waitUntil(10_000) { !model.loading.value }
        compose.runOnUiThread {
            model.androidEnabled.value = false
            check(!model.hasAgendaSource)
            model.calendars.value = listOf(source)
            model.events.value = listOf(
                event("Past fixture", first, first.plusDays(1)),
                event("Ongoing fixture", first.plusDays(1), today.plusDays(1)),
                event("Upcoming fixture", today.plusDays(1), today.plusDays(2))
            )
        }
        compose.onNodeWithText("Format").performClick()
        compose.runOnUiThread {
            model.calendarView.value = CalendarView.MONTH
            model.actualToday.value = today
            model.calendarAnchor.value = today
        }
        val monthNavigation = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        compose.onNode(hasText("‹") and monthNavigation).performClick()
        compose.onNode(hasText("›") and monthNavigation).performClick()

        val dateHeading = DateTimeFormatter.ofPattern("EEEE, MMM d")
        val agenda = compose.onNodeWithTag("calendar-agenda")
        val weekCount = monthWeeks(first, model).size
        agenda.performScrollToIndex(weekCount + 1)
        compose.onNodeWithText(today.format(dateHeading)).assertIsDisplayed()
        compose.onNodeWithText(first.format(dateHeading)).assertDoesNotExist()
        agenda.performScrollToIndex(weekCount + 3)
        compose.onNodeWithText(today.plusDays(1).format(dateHeading)).assertIsDisplayed()

        agenda.performScrollToIndex(0)
        val firstCell = first.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        compose.onNodeWithContentDescription("$firstCell, 1 events, Past fixture").performClick()
        compose.onNodeWithText("Close").performClick()
        agenda.performScrollToIndex(weekCount + 1)
        compose.onNodeWithText(first.format(dateHeading)).assertIsDisplayed()
    }

    @Test fun dayActionsUseTheTappedDateWithOrWithoutEvents() {
        val day = LocalDate.of(2026, 12, 8)
        val empty = day.plusDays(1)
        val source = CalendarSource("calendar.sample", "Sample calendar", 0)
        val model = compose.runOnUiThread { ViewModelProvider(compose.activity)[HamViewModel::class.java] }
        compose.waitUntil(10_000) { !model.loading.value }
        compose.runOnUiThread {
            model.androidEnabled.value = false
            check(!model.hasAgendaSource)
            model.calendars.value = listOf(source)
            model.events.value = listOf(AgendaEvent(source.id, source.name, "Day actions fixture",
                day.toString(), empty.toString(), true, "", "", "fixture-day-actions", null))
        }
        compose.onNodeWithText("Format").performClick()
        compose.runOnUiThread {
            model.calendarView.value = CalendarView.MONTH
            model.calendarAnchor.value = day.withDayOfMonth(1)
        }
        val shortDate = DateTimeFormatter.ofPattern("EEE, MMM d")
        fun openDay(date: LocalDate, details: String) {
            val index = monthWeeks(date.withDayOfMonth(1), model).indexOfFirst { date in it }
            compose.onNodeWithTag("calendar-agenda").performScrollToIndex(index)
            compose.onNodeWithContentDescription("${date.format(shortDate)}, $details").performClick()
            compose.onNodeWithText(date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")))
                .assertIsDisplayed()
        }
        fun back() { compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() } }

        openDay(day, "1 events, Day actions fixture")
        compose.onNodeWithText("Export day as ICS").performClick()
        compose.onNodeWithText("Save 1 visible event for $day", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()

        openDay(day, "1 events, Day actions fixture")
        compose.onNodeWithText("View day agenda").performClick()
        compose.onNodeWithText("Day actions fixture").assertIsDisplayed()
        assertEquals(day, compose.runOnIdle { model.selectedDate.value })
        back()
        assertEquals("Calendar", compose.runOnIdle { model.activeAgenda.value })

        openDay(empty, "0 events")
        compose.onNodeWithText("Export day as ICS").assertDoesNotExist()
        compose.onNodeWithText("Find time").performClick()
        compose.onNodeWithText(empty.format(shortDate)).assertIsDisplayed()
        back()

        val store = QuickAddDraftStore(compose.activity)
        val previousDraft = store.load()
        val title = "Synthetic draft kept after choosing a different day"
        try {
            store.save(QuickAddDraft(title, "", "", day.toString(), true, "09:00", "10:00",
                empty.plusDays(1).toString(), null, null, "4"))
            openDay(empty, "0 events")
            compose.onNodeWithText("Add event").performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() &&
                    compose.runOnIdle { model.selectedDate.value == empty }
            }
            compose.onNodeWithText("Event title").assertExists()
            back()
        } finally {
            if (previousDraft == null) store.clear() else store.save(previousDraft)
        }

        compose.runOnUiThread { model.calendarView.value = CalendarView.WEEK }
        val weekDay = day.withDayOfMonth(1)
        compose.onNodeWithText(weekDay.format(DateTimeFormatter.ofPattern("EEEE, MMM d"))).performClick()
        compose.onNodeWithText(weekDay.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")))
            .assertIsDisplayed()
    }
}
