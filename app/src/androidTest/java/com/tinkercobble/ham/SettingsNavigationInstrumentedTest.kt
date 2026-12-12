package com.tinkercobble.ham

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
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
}
