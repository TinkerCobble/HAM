package com.tinkercobble.ham

import android.app.Application
import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.provider.CalendarContract
import androidx.compose.runtime.mutableStateOf
import com.tinkercobble.ham.data.AndroidCalendarProvider
import com.tinkercobble.ham.data.DateRange
import java.util.UUID
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.tinkercobble.ham.data.SchedulePdf
import com.tinkercobble.ham.ui.HamViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.LocalDate

class SchedulePdfInstrumentedTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun schedule(test: (Uri) -> Unit) {
        check(context.packageName.endsWith(".debug"))
        val file = File.createTempFile("synthetic-", ".pdf", context.cacheDir)
        try {
            val pdf = PdfDocument()
            try {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 24f }
                for (n in 1..2) {
                    val page = pdf.startPage(PdfDocument.PageInfo.Builder(720, 840, n).create())
                    fun printRows(canvas: Canvas) {
                        canvas.drawColor(Color.WHITE)
                        if (n == 1) canvas.drawText("December 18 2026    Winter Festival", 30f, 140f, paint)
                        else canvas.drawText("January 12 2027    Music Night 6:30 PM", 30f, 140f, paint)
                        canvas.drawText("March 10 2027    Science Fair", 30f, 250f, paint)
                    }
                    if (n == 1) printRows(page.canvas) else {
                        val image = Bitmap.createBitmap(720, 840, Bitmap.Config.ARGB_8888)
                        printRows(Canvas(image))
                        page.canvas.drawBitmap(image, 0f, 0f, null)
                    }
                    pdf.finishPage(page)
                }
                file.outputStream().use(pdf::writeTo)
            } finally { pdf.close() }
            test(Uri.fromFile(file))
        } finally { file.delete() }
    }

    @Test fun multiPageWithScanAndRepeatedRow() = schedule { uri ->
        val progress = mutableListOf<Int>()
        val rows = runBlocking {
            SchedulePdf.read(context, uri, LocalDate.of(2026, 12, 1)) { page, _ -> progress += page }
        }
        assertEquals(listOf(1, 2), progress)
        assertEquals(3, rows.size)
        assertTrue(rows.any { it.page == 1 && it.event.title.contains("Winter") })
        assertTrue(rows.any { it.page == 2 && it.event.title.contains("6:30") })
        assertEquals(1, rows.count { it.event.date == LocalDate.of(2027, 3, 10) })
        assertFalse(context.cacheDir.listFiles().orEmpty().any { it.name.startsWith("schedule-") })
    }

    @Test fun malformedPdfLeavesNoCopy() {
        val bad = File.createTempFile("invalid-", ".pdf", context.cacheDir)
        try {
            bad.writeText("not a document")
            val failed = runCatching { runBlocking {
                SchedulePdf.read(context, Uri.fromFile(bad), LocalDate.now()) { _, _ -> }
            } }.isFailure
            assertTrue(failed)
            assertFalse(context.cacheDir.listFiles().orEmpty().any { it.name.startsWith("schedule-") })
        } finally { bad.delete() }
    }

    @Test fun reviewIsEditableAndOptIn() = schedule { uri ->
        lateinit var model: HamViewModel
        compose.runOnUiThread { model = HamViewModel(context.applicationContext as Application) }
        compose.setContent { MaterialTheme { FlyerEventPage(model, uri, {}, { error("Unexpected save") }, pdf = true) } }
        compose.waitUntil(60_000) {
            compose.onAllNodesWithText("Review 3 events before saving.").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("View PDF · 2 pages").performClick()
        compose.onNodeWithText("Page 1 of 2").assertIsDisplayed()
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Page 2 of 2").assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Winter Festival"))
        compose.onNodeWithText("Winter Festival").performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Event title"))
        compose.onNodeWithText("Event title").assertIsDisplayed()
        compose.onNodeWithText("Save 0 events").assertIsNotEnabled()
        compose.onNodeWithText("Check all").performClick()
        compose.onNodeWithText("Save 3 events").assertIsDisplayed()
        compose.onNodeWithText("Clear all").performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Merge matching events"))
        compose.onNodeWithText("Merge matching events").assertIsOff().performClick()
        compose.onNodeWithText("Review (0)").assertIsNotEnabled()
        compose.onNodeWithText("Merge matching events").assertIsOn().performClick()
        compose.onNodeWithText("Save 0 events").assertIsNotEnabled()
    }

    @Test fun mergeOnlyAfterReview() = schedule { uri ->
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        check(context.packageName.endsWith(".debug"))
        check(android.os.Build.FINGERPRINT.contains("generic") || android.os.Build.MODEL.contains("SDK"))
        for (permission in listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
            instrumentation.uiAutomation.grantRuntimePermission(context.packageName, permission)
        val account = "ham-flyer-${UUID.randomUUID()}@example.test"
        val syncUri = CalendarContract.Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, account)
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL).build()
        val resolver = context.contentResolver
        val id = ContentUris.parseId(requireNotNull(resolver.insert(syncUri, ContentValues().apply {
            put(CalendarContract.Calendars.ACCOUNT_NAME, account)
            put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            put(CalendarContract.Calendars.OWNER_ACCOUNT, account)
            put(CalendarContract.Calendars.NAME, "Synthetic flyer destination")
            put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, "Synthetic flyer destination")
            put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER)
            put(CalendarContract.Calendars.SYNC_EVENTS, 1)
            put(CalendarContract.Calendars.VISIBLE, 1)
            put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, "UTC")
        })))
        val androidPrefs = context.getSharedPreferences("ham-android-calendars", 0)
        val oldEnabled = androidPrefs.getBoolean("enabled", false)
        androidPrefs.edit().putBoolean("enabled", false).commit()
        val firstDay = LocalDate.of(2026, 12, 18)
        try {
            val provider = AndroidCalendarProvider(context)
            val source = provider.calendars().single { it.id == "android:$id" }
            provider.createAllDay(source, firstDay, "Winter Festival", "Original", "Hall")
            val range = DateRange(firstDay, firstDay.plusDays(100))
            val openedDate = mutableStateOf<LocalDate?>(null)
            lateinit var model: HamViewModel
            compose.runOnUiThread {
                model = HamViewModel(context.applicationContext as Application)
                check(model.server.value.isBlank() && !model.hasAgendaSource)
                model.androidEnabled.value = true
                model.calendars.value = listOf(source)
                model.androidVisibleIds.value = setOf(source.id)
            }
            compose.setContent { MaterialTheme { FlyerEventPage(model, uri, {}, { openedDate.value = it }, pdf = true) } }
            compose.waitUntil(60_000) {
                compose.onAllNodesWithText("Check all").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Choose calendar").performClick()
            compose.onNodeWithText(source.name).performClick()
            compose.onNodeWithText("Check all").performClick()
            compose.onNodeWithText("Merge matching events").performClick()
            val list = compose.onNode(hasScrollToIndexAction())
            list.performScrollToNode(hasText("Winter Festival"))
            compose.onNodeWithText("Winter Festival").performClick()
            list.performScrollToNode(hasText("Notes"))
            compose.onNodeWithText("Notes").performTextInput("Bring paper")
            compose.onNodeWithText("Review (3)").performClick()
            fun waitFor(text: String) = compose.waitUntil(20_000) {
                compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
            }
            waitFor("2 new · 1 to merge · 0 unchanged")
            compose.onNodeWithText("Back").performClick()
            val original = provider.events(listOf(source), range).single()
            assertEquals("Original", original.description)
            compose.onNodeWithText("Review (3)").performClick()
            waitFor("Save changes")
            provider.updateDetails(source, original, "Updated elsewhere", "Hall")
            compose.onNodeWithText("Save changes").performClick()
            waitFor("Calendar changed · review again")
            assertEquals("Updated elsewhere", provider.events(listOf(source), range).single().description)
            compose.onNodeWithText("Save changes").performClick()
            compose.waitUntil(30_000) { openedDate.value != null }
            val events = provider.events(listOf(source), range)
            assertEquals(3, events.size)
            val merged = events.single { it.uid == original.uid }
            assertEquals("Updated elsewhere\n\nBring paper", merged.description)
            assertEquals("Hall", merged.location)
            assertEquals(original.start, merged.start)
        } finally {
            androidPrefs.edit().putBoolean("enabled", oldEnabled).commit()
            resolver.delete(ContentUris.withAppendedId(syncUri, id), null, null)
        }
    }

    @Test fun refreshNamesStayHiddenUntilRequested() {
        var calls = 0
        compose.setContent { MaterialTheme { CalendarRefreshNotice((1..22).map { "Sample $it" }, false) { calls++ } } }
        compose.onNodeWithText("Sample 1").assertDoesNotExist()
        compose.onNodeWithText("22 calendars didn’t sync").assertIsDisplayed()
        compose.onNodeWithText("Details").performClick()
        compose.onNodeWithText("Sample 1").assertIsDisplayed()
        compose.onNodeWithText("Sample 22").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText("Sample 1").assertDoesNotExist()
        compose.onNodeWithText("Retry").performClick()
        compose.runOnIdle { assertEquals(1, calls) }
    }
}
