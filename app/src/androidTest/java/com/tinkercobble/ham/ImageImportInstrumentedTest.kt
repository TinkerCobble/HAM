package com.tinkercobble.ham

import android.Manifest
import android.app.Application
import android.content.ContentUris
import android.content.ContentValues
import android.graphics.Bitmap
import android.provider.CalendarContract
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.tinkercobble.ham.data.*
import com.tinkercobble.ham.ui.HamViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/** Disposable emulator-only fixture. No account, HA server, or household calendar is used. */
class ImageImportInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun focusingTimeKeepsTwelveHourDisplay() {
        val originalLocale = java.util.Locale.getDefault()
        java.util.Locale.setDefault(java.util.Locale.US)
        try {
            val value = androidx.compose.runtime.mutableStateOf("15:27")
            compose.setContent { MaterialTheme { EventTimeField(value.value, { value.value = it }, "Starts") } }
            compose.onNode(hasSetTextAction()).performClick().assertTextContains(EventEntryTime.display(java.time.LocalTime.of(15, 27), java.util.Locale.US))
            compose.onNode(hasSetTextAction()).performTextReplacement("4:45 PM")
            compose.runOnIdle { assertEquals(java.time.LocalTime.of(16, 45), EventEntryTime.parse(value.value)) }
        } finally { java.util.Locale.setDefault(originalLocale) }
    }

    @Test fun importedTimedEventSavesToAndroidWithoutHomeAssistant() = exercise(false, false)
    @Test fun importedAllDayEventSavesToAndroidWithoutHomeAssistant() = exercise(true, false)
    @Test fun optionalStorageNeedsSettingsAndPreservesDraftWithoutWriting() = exercise(false, true)

    private fun exercise(allDay: Boolean, keepImage: Boolean) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        check(context.packageName.endsWith(".debug"))
        check(android.os.Build.FINGERPRINT.contains("generic") || android.os.Build.MODEL.contains("SDK"))
        for (permission in listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
            instrumentation.uiAutomation.grantRuntimePermission(context.packageName, permission)
        val resolver = context.contentResolver
        val account = "ham-image-${UUID.randomUUID()}@example.test"
        val syncUri = CalendarContract.Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, account)
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL).build()
        val uri = requireNotNull(resolver.insert(syncUri, ContentValues().apply {
            put(CalendarContract.Calendars.ACCOUNT_NAME, account)
            put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            put(CalendarContract.Calendars.OWNER_ACCOUNT, account)
            put(CalendarContract.Calendars.NAME, "Synthetic image review")
            put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, "Synthetic image review")
            put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER)
            put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            put(CalendarContract.Calendars.VISIBLE, 1)
            put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, "UTC")
        }))
        val id = ContentUris.parseId(uri)
        val store = ScreenshotDraftStore(context)
        val file = File(context.filesDir, "screenshot-drafts/${UUID.randomUUID()}.img")
        file.parentFile!!.mkdirs()
        Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).let { bitmap ->
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
        val androidPrefs = context.getSharedPreferences("ham-android-calendars", 0)
        val oldEnabled = androidPrefs.getBoolean("enabled", false)
        androidPrefs.edit().putBoolean("enabled", false).commit()
        val date = LocalDate.of(2027, 2, 3)
        try {
            val provider = AndroidCalendarProvider(context)
            val source = provider.calendars().single { it.id == "android:$id" }
            store.save(ScreenshotDraft(file.name, "Synthetic image event", date.toString(), "3:27 PM", "4:27 PM",
                allDay, "", "", "Synthetic reviewed text", source.id, null, keepImage = keepImage), durable = true)
            assertEquals(keepImage, store.load()!!.keepImage)
            val saved = AtomicBoolean(false)
            val settings = AtomicBoolean(false)
            lateinit var model: HamViewModel
            compose.runOnUiThread {
                model = HamViewModel(context.applicationContext as Application)
                check(model.server.value.isBlank() && !model.hasAgendaSource) { "Test requires an isolated unsigned-in emulator" }
                model.calendars.value = listOf(source)
                model.androidVisibleIds.value = setOf(source.id)
            }
            compose.setContent { MaterialTheme {
                ScreenshotPage(model, null, {}, { saved.set(true) }, { settings.set(true) })
            } }
            compose.onNodeWithText("Save Event").performScrollTo().assertIsEnabled().performClick()
            if (keepImage) {
                compose.onNodeWithText("Home Assistant settings").performScrollTo().performClick()
                assertTrue(settings.get())
                assertFalse(saved.get())
                assertNotNull(store.load())
                assertFalse(store.load()!!.writeAttempted)
                assertTrue(file.exists())
                assertTrue(provider.events(listOf(source), DateRange(date, date.plusDays(1))).isEmpty())
            } else {
                try { compose.waitUntil(15_000) { saved.get() } }
                catch (failure: Throwable) { throw AssertionError(compose.onRoot().printToString(), failure) }
                val event = provider.events(listOf(source), DateRange(date, date.plusDays(1))).single()
                assertEquals("Synthetic image event", event.summary)
                assertEquals(allDay, event.allDay)
                assertEquals("Synthetic reviewed text", event.description)
                if (!allDay) assertEquals(15, AgendaEvent.instant(event.start)!!.atZone(java.time.ZoneId.systemDefault()).hour)
                assertNull(store.load())
                assertFalse(file.exists())
            }
        } finally {
            androidPrefs.edit().putBoolean("enabled", oldEnabled).commit()
            store.clear()
            file.delete()
            resolver.delete(ContentUris.withAppendedId(syncUri, id), null, null)
        }
    }
}
