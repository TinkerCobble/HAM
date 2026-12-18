package com.tinkercobble.ham

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.ScheduleWidget
import com.tinkercobble.ham.ui.HamViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Navigation-only acceptance on isolated emulator; no account or event writes. */
class SettingsNavigationInstrumentedTest {
    @get:Rule val compose = createComposeRule()
    private fun show(): HamViewModel {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        check(context.packageName.endsWith(".debug"))
        check(android.os.Build.FINGERPRINT.contains("generic") || android.os.Build.MODEL.contains("SDK"))
        lateinit var model: HamViewModel
        compose.runOnUiThread {
            model = HamViewModel(context.applicationContext as Application)
            check(model.server.value.isBlank() && !model.connected.value)
        }
        compose.setContent { MaterialTheme { SettingsPage(model, {}, false, {}, {}) } }
        return model
    }
    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test fun statusTextOpensExactConnectionWithoutSearching() {
        val model = show()
        tap("Home Assistant not connected")
        tap("Not connected")
        compose.onNodeWithText("Home Assistant address").assertIsDisplayed()
        compose.onNodeWithText("Connect ${BuildConfig.APP_NAME} to Home Assistant").assertIsDisplayed()
        compose.runOnIdle { assertFalse(model.connected.value); assertNull(model.authRequest.value) }
    }
    @Test fun missingCalendarAndAddFlowReachSpecificSetup() {
        show()
        tap("Missing a calendar?")
        tap("Not connected · connect to find its calendars")
        compose.onNodeWithText("Home Assistant address").assertIsDisplayed()
        tap("‹ Back")
        tap("Add calendar")
        compose.onNode(hasText("Home Assistant") and hasAnyAncestor(isDialog())).performScrollTo().performClick()
        compose.onNodeWithText("Home Assistant address").assertIsDisplayed()
    }
    @Test fun appearanceSheetDoesNotChangeChoicesOnDismissal() {
        val model = show()
        val initial = model.calendarPreferences.value
        tap("Appearance")
        tap("Default view")
        compose.onNodeWithText("Full month").assertIsDisplayed()
        compose.onNodeWithText("Done").performClick()
        compose.runOnIdle { assertEquals(initial, model.calendarPreferences.value) }
        tap("‹ Back")
        compose.onNodeWithText("Calendars").assertIsDisplayed()
    }
    @Test fun calendarListLinksToMissingSourceAndKeepsChoices() {
        val model = show()
        val initial = model.calendarPreferences.value
        tap("Calendars")
        tap("Missing a calendar?")
        tap("Not connected · connect to find its calendars")
        compose.onNodeWithText("Home Assistant address").assertIsDisplayed()
        compose.runOnIdle { assertEquals(initial, model.calendarPreferences.value) }
    }

    @Test fun widgetSettingsSaveIndependentCalendarChoices() {
        val model = show()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val settings = CalendarWidgetSettings(context)
        val old = ScheduleWidget.entries.associateWith(settings::selection)
        val first = CalendarSource("calendar.widget_sample_a", "Sample family", 0)
        val second = CalendarSource("calendar.widget_sample_b", "Sample work", 0)
        try {
            ScheduleWidget.entries.forEach { settings.setSelection(it, null) }
            tap("Widgets")
            // Let the initial provider refresh finish before supplying this test's own sources.
            compose.waitUntil(timeoutMillis = 20_000) { !model.loading.value }
            compose.runOnIdle {
                model.calendars.value = listOf(first, second)
                model.calendarPreferences.value = model.calendarPreferences.value.copy(
                    hidden = emptySet(), mirrorHidden = emptySet())
            }
            tap("Upcoming calendars")
            compose.onNode(hasText("Sample work", substring = true) and isToggleable()).performClick()
            compose.onNodeWithText("Save").performClick()
            tap("Month calendars")
            compose.onNode(hasText("Sample family", substring = true) and isToggleable()).performClick()
            compose.onNodeWithText("Save").performClick()
            assertEquals(setOf(CalendarWidgetSettings.calendarKey(first)), settings.selection(ScheduleWidget.UPCOMING))
            assertEquals(setOf(CalendarWidgetSettings.calendarKey(second)), settings.selection(ScheduleWidget.MONTH))
        } finally {
            old.forEach { (widget, selection) -> settings.setSelection(widget, selection) }
        }
    }
}
