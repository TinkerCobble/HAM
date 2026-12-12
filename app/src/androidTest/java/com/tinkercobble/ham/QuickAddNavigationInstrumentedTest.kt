package com.tinkercobble.ham

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.provider.CalendarContract
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.tinkercobble.ham.data.AndroidCalendarProvider
import com.tinkercobble.ham.data.DateRange
import com.tinkercobble.ham.data.QuickAddDraft
import com.tinkercobble.ham.data.QuickAddDraftStore
import com.tinkercobble.ham.ui.HamViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class QuickAddNavigationInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun acceptedCreateClosesQuickAddAndDuplicateKeepsItOpen() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        check(context.packageName.endsWith(".debug"))
        check(android.os.Build.FINGERPRINT.contains("generic") || android.os.Build.MODEL.contains("SDK"))
        for (permission in listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)) {
            instrumentation.uiAutomation.grantRuntimePermission(context.packageName, permission)
        }
        val resolver = context.contentResolver
        val account = "ham-create-${UUID.randomUUID()}@example.test"
        val calendarName = "Synthetic Quick Add calendar"
        val calendarUri = CalendarContract.Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, account)
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            .build()
        val inserted = requireNotNull(resolver.insert(calendarUri, ContentValues().apply {
            put(CalendarContract.Calendars.ACCOUNT_NAME, account)
            put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            put(CalendarContract.Calendars.OWNER_ACCOUNT, account)
            put(CalendarContract.Calendars.NAME, calendarName)
            put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, calendarName)
            put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER)
            put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            put(CalendarContract.Calendars.VISIBLE, 1)
            put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, "UTC")
        }))
        val id = ContentUris.parseId(inserted)
        val draft = QuickAddDraftStore(context)
        val previousDraft = draft.load()
        val day = LocalDate.now().plusDays(2)
        val title = "Synthetic accepted Quick Add event"
        val provider = AndroidCalendarProvider(context)
        val model = compose.runOnUiThread { ViewModelProvider(compose.activity)[HamViewModel::class.java] }
        val wasAndroidEnabled = model.androidEnabled.value
        val source = provider.calendars().single { it.id == "android:$id" }
        try {
            compose.waitUntil(10_000) { !model.loading.value }
            compose.runOnUiThread { model.enableAndroidCalendars() }
            compose.waitUntil(10_000) {
                !model.loading.value && model.calendars.value.any { it.id == source.id }
            }
            compose.runOnUiThread { model.setCalendarVisible(source, true) }
            compose.waitUntil(10_000) { !model.loading.value && model.isCalendarVisible(source) }
            fun submitDraft() {
                draft.save(QuickAddDraft(title, "", "", day.toString(), false, "09:00", "10:00",
                    "", source.id, null, "4"))
                compose.onNodeWithText("+ Add").performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
                }
                compose.onNodeWithText("Review & Save Event").performScrollTo().assertIsEnabled().performClick()
                compose.onNodeWithText("Create", substring = false).performClick()
            }

            submitDraft()
            compose.waitUntil(10_000) {
                compose.onAllNodesWithText("Event created.").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Event created.").assertIsDisplayed()
            compose.onNodeWithText("Event title").assertDoesNotExist()
            compose.onNodeWithTag("calendar-agenda").assertIsDisplayed()
            val range = DateRange(day, day.plusDays(1))
            assertEquals(title, provider.events(listOf(source), range).single().summary)
            assertEquals(day, model.calendarAnchor.value)
            assertNull(draft.load())

            compose.waitUntil(10_000) { !model.loading.value }
            compose.waitUntil(10_000) {
                compose.onAllNodesWithText("Event created.").fetchSemanticsNodes().isEmpty()
            }
            submitDraft()
            compose.waitUntil(10_000) {
                compose.onAllNodesWithText("Show existing event on its calendar").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Event title").assertExists()
            assertEquals(title, provider.events(listOf(source), range).single().summary)
        } finally {
            compose.runOnUiThread {
                model.setCalendarVisible(source, false)
                if (!wasAndroidEnabled) model.disableAndroidCalendars()
            }
            if (previousDraft == null) draft.clear() else draft.save(previousDraft)
            resolver.delete(ContentUris.withAppendedId(calendarUri, id), null, null)
        }
    }
}
