package com.tinkercobble.ham

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.WallCalendarStartDay
import com.tinkercobble.ham.data.WallCalendarStore
import com.tinkercobble.ham.data.WallCalendarWeeks
import com.tinkercobble.ham.ui.HamViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter

class WallCalendarInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @After fun clearFixturePreferences() {
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences("ham-wall-calendar", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test fun monthLaunchesAtTodayAndScrollsToFutureWeeks() {
        val model = compose.runOnUiThread { ViewModelProvider(compose.activity)[HamViewModel::class.java] }
        val today = LocalDate.now()
        openWallCalendar()
        compose.onNodeWithTag("wallMonth").assertIsDisplayed()
        compose.onNodeWithTag("wallTodaySquare").assertIsDisplayed()
        compose.waitUntil(10_000) { !model.loading.value }
        verifyMonthScrolling(model, today)
    }

    private fun openWallCalendar() {
        val more = compose.onAllNodesWithText("More").fetchSemanticsNodes()
        if (more.isNotEmpty()) {
            compose.onNodeWithText("More").performClick()
            compose.onNodeWithText("Wall Calendar").performClick()
        } else {
            val hiddenNavigation = compose.onAllNodesWithContentDescription("Show navigation menu")
                .fetchSemanticsNodes()
            if (hiddenNavigation.isNotEmpty()) {
                compose.onNodeWithContentDescription("Show navigation menu").performClick()
            }
            compose.onAllNodesWithText("Wall Calendar")[0].performClick()
        }
    }

    private fun verifyMonthScrolling(model: HamViewModel, today: LocalDate) {
        val future = today.plusWeeks(5)
        val futureRow = compose.runOnUiThread {
            WallCalendarWeeks(today, model.weekStart.value.firstDay(compose.activity.resources.configuration.locales[0]))
                .rowFor(future)
        }
        compose.runOnUiThread {
            model.androidEnabled.value = false
            val source = CalendarSource("calendar.wall_fixture", "Fixture calendar", 0, haColor = "#357648")
            model.calendars.value = listOf(source)
            model.events.value = listOf(
                AgendaEvent(source.id, source.name, "Fixture today",
                    today.toString(), today.plusDays(1).toString(), true, "", "", "today", null),
                AgendaEvent(source.id, source.name, "Fixture next month",
                    future.toString(), future.plusDays(1).toString(),
                    true, "", "", "future", null),
            )
        }
        compose.onNodeWithText("Fixture today", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("wallMonth").performScrollToIndex(futureRow)
        compose.onNodeWithText("Fixture next month", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("wallTodaySquare").assertIsNotDisplayed()
        compose.onNodeWithText("Today").performClick()
        compose.onNodeWithTag("wallTodaySquare").assertIsDisplayed()
        compose.onNodeWithText("Wall Calendar settings").performClick()
        compose.onNodeWithText("Open in Wall Calendar").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithTag("wallMonth").performScrollToIndex(15)
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("wallMonth").assertIsDisplayed()
        compose.onNodeWithTag("wallTodaySquare").assertIsDisplayed()
        assertEquals(today, LocalDate.now())
    }

    @Test fun startDayChoicesChangeTheFirstColumnAndSaveOnTheDevice() {
        val model = compose.runOnUiThread { ViewModelProvider(compose.activity)[HamViewModel::class.java] }
        val today = compose.runOnUiThread { model.actualToday.value }
        val locale = compose.activity.resources.configuration.locales[0]
        val format = DateTimeFormatter.ofPattern("EEEE, MMMM d", locale)
        val appStart = compose.runOnUiThread { model.weekStart.value }

        fun choose(day: WallCalendarStartDay) {
            compose.onNodeWithText("Wall Calendar settings").performClick()
            compose.onNodeWithTag("wallStartDay").performClick()
            compose.onNodeWithTag("wallStartDayOptions").performScrollToIndex(day.ordinal)
            compose.onNodeWithTag("wallStartDay_${day.name}").performClick()
            compose.onNodeWithText("Done").performClick()
        }

        fun assertFirstColumn(day: LocalDate, listTag: String) {
            val date = compose.onNodeWithContentDescription(day.format(format)).fetchSemanticsNode()
            val list = compose.onNodeWithTag(listTag).fetchSemanticsNode()
            assertEquals(list.boundsInRoot.left, date.boundsInRoot.left, 1f)
        }

        openWallCalendar()
        choose(WallCalendarStartDay.SUNDAY)
        val sunday = WallCalendarWeeks(today, DayOfWeek.SUNDAY)
        assertFirstColumn(sunday.startOf(sunday.rowFor(today)), "wallMonth")
        compose.onNodeWithText("Week").performClick()
        choose(WallCalendarStartDay.WEDNESDAY)
        val wednesday = WallCalendarWeeks(today, DayOfWeek.WEDNESDAY)
        assertFirstColumn(wednesday.startOf(wednesday.rowFor(today)), "wallWeek")
        choose(WallCalendarStartDay.TODAY)
        assertFirstColumn(today, "wallWeek")
        compose.onNodeWithText("Month").performClick()
        assertFirstColumn(today, "wallMonth")
        assertEquals(appStart, compose.runOnUiThread { model.weekStart.value })
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(WallCalendarStartDay.TODAY, WallCalendarStore(context).load().startDay)
    }
}

