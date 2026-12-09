package com.tinkercobble.ham

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.ViewModelProvider
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.CalendarView
import com.tinkercobble.ham.ui.HamViewModel
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MonthAgendaInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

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
        compose.onNodeWithText("‹").performClick()
        compose.onNodeWithText("›").performClick()

        val dateHeading = DateTimeFormatter.ofPattern("EEEE, MMM d")
        val agenda = compose.onNode(hasScrollToIndexAction())
        agenda.performScrollToIndex(2)
        compose.onNodeWithText(today.format(dateHeading)).assertIsDisplayed()
        compose.onNodeWithText(first.format(dateHeading)).assertDoesNotExist()
        agenda.performScrollToIndex(4)
        compose.onNodeWithText(today.plusDays(1).format(dateHeading)).assertIsDisplayed()

        agenda.performScrollToIndex(0)
        val firstCell = first.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        compose.onNodeWithContentDescription("$firstCell, 1 events, Past fixture").performClick()
        agenda.performScrollToIndex(2)
        compose.onNodeWithText(first.format(dateHeading)).assertIsDisplayed()
    }
}
