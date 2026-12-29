package com.tinkercobble.ham

import android.Manifest
import android.app.Application
import android.content.ContentUris
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.toPixelMap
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

    @Test fun tallTicketOpensInReviewWithoutASecondReadTap() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        check(context.packageName.endsWith(".debug") && android.os.Build.MODEL.contains("SDK"))
        val store = ScreenshotDraftStore(context)
        check(store.load() == null)
        val image = File.createTempFile("synthetic-ticket-", ".png", context.cacheDir)
        try {
            val bitmap = Bitmap.createBitmap(920, 2520, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 40f }
            canvas.drawRect(0f, 220f, 920f, 860f, paint)
            canvas.drawText("Harbor Owls vs. City Foxes", 56f, 980f, paint)
            canvas.save()
            canvas.clipRect(0, 961, 920, 963)
            canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
            canvas.restore()
            canvas.drawText("Fri • Feb 12, 2027 • 07:00 PM", 56f, 1090f, paint)
            canvas.drawText("Lakeville, PA — River Hall", 56f, 1160f, paint)
            image.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val model = compose.runOnUiThread { HamViewModel(context.applicationContext as Application) }
            check(!model.hasAgendaSource && model.server.value.isBlank())
            compose.setContent { MaterialTheme {
                ScreenshotPage(model, Uri.fromFile(image), {}, { fail("Unexpected save") }, {}, {})
            } }
            compose.waitUntil(25_000) {
                compose.onAllNodesWithText("Review event").fetchSemanticsNodes().isNotEmpty()
            }
            compose.waitForIdle()
            val draft = requireNotNull(store.load())
            assertEquals("Harbor Owls vs. City Foxes", draft.title)
            assertEquals("2027-02-12", draft.date)
            assertEquals(java.time.LocalTime.of(19, 0), EventEntryTime.parse(draft.start))
            assertEquals("River Hall", draft.venue)
            assertTrue(draft.suggestedEnd)
            assertFalse(draft.keepImage || draft.writeAttempted)
            compose.onNodeWithText("Save Event").assertIsNotEnabled()
            compose.onNodeWithText("Cancel").performScrollTo().performClick()
            compose.waitUntil(5_000) { store.load() == null }
        } finally {
            store.clear()
            image.delete()
        }
    }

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

    @Test fun newImagePreviewsAndCanReplaceUnfinishedDraft() = exerciseNewImage(false)
    @Test fun newImagePreviewsButPreservesAnUncertainWrite() = exerciseNewImage(true)

    @Test fun flyerReviewSavesOneAllDayEventAndSkipsAnExistingDateAndTitle() {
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
        val photo = File.createTempFile("synthetic-flyer-", ".png", context.cacheDir)
        val androidPrefs = context.getSharedPreferences("ham-android-calendars", 0)
        val oldEnabled = androidPrefs.getBoolean("enabled", false)
        androidPrefs.edit().putBoolean("enabled", false).commit()
        val firstDay = LocalDate.of(2027, 3, 3)
        try {
            val bitmap = Bitmap.createBitmap(1050, 430, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD; textSize = 51f }
            canvas.drawText("March 3 2027   Paper Lab:", 35f, 105f, paint)
            canvas.drawText("Bring a folder.", 35f, 165f, paint)
            canvas.drawText("March 4 2027   Color Lab:", 35f, 300f, paint)
            canvas.drawText("Bring a brush.", 35f, 360f, paint)
            photo.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            bitmap.recycle()
            val provider = AndroidCalendarProvider(context)
            val source = provider.calendars().single { it.id == "android:$id" }
            provider.createAllDay(source, firstDay, "Paper Lab")
            val range = DateRange(firstDay, firstDay.plusDays(2))
            val openedDate = mutableStateOf<LocalDate?>(null)
            lateinit var model: HamViewModel
            compose.runOnUiThread {
                model = HamViewModel(context.applicationContext as Application)
                check(model.server.value.isBlank() && !model.hasAgendaSource)
                model.androidEnabled.value = true
                model.calendars.value = listOf(source)
                model.androidVisibleIds.value = setOf(source.id)
                model.androidEnabled.value = true
            }
            compose.setContent { MaterialTheme { FlyerEventPage(model, Uri.fromFile(photo), {}, { openedDate.value = it }) } }
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Read flyer"))
            compose.onNodeWithText("Read flyer").performClick()
            compose.waitUntil(20_000) {
                compose.onAllNodesWithText("2 all-day events to review").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithContentDescription("Flyer preview").assertIsDisplayed()
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Color Lab"))
            compose.onNodeWithText("Color Lab").assertIsDisplayed()
            compose.onNodeWithContentDescription("Flyer preview").assertIsDisplayed()
            compose.onNodeWithText("Fit whole flyer").performClick()
            compose.onNodeWithContentDescription("Flyer preview").assertIsDisplayed()
            compose.onNodeWithText("Read at full width").assertIsDisplayed()
            assertEquals(1, provider.events(listOf(source), range).size)
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Choose calendar"))
            compose.onNodeWithText("Choose calendar").performClick()
            compose.onNodeWithText(source.name).performClick()
            compose.onNodeWithText("Select all reviewed dates").performClick()
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Save 2 events"))
            compose.runOnIdle { model.androidEnabled.value = false }
            compose.onNodeWithText("Save 2 events").assertIsNotEnabled()
            assertEquals(1, provider.events(listOf(source), range).size)
            compose.runOnIdle {
                assertNull(openedDate.value)
                model.androidEnabled.value = true
            }
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Save 2 events"))
            compose.onNodeWithText("Save 2 events").performClick()
            compose.waitUntil(20_000) { openedDate.value != null }
            assertEquals(firstDay.plusDays(1), openedDate.value)
            assertEquals(2, provider.events(listOf(source), range).size)
            val created = provider.events(listOf(source), range).single { it.date == firstDay.plusDays(1) }
            assertEquals("Color Lab", created.summary)
            assertTrue(created.allDay)
            assertEquals("Bring a brush.", created.description)
        } finally {
            androidPrefs.edit().putBoolean("enabled", oldEnabled).commit()
            photo.delete()
            resolver.delete(ContentUris.withAppendedId(syncUri, id), null, null)
        }
    }

    private fun exerciseNewImage(uncertainWrite: Boolean) {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        check(context.packageName.endsWith(".debug"))
        check(android.os.Build.FINGERPRINT.contains("generic") || android.os.Build.MODEL.contains("SDK"))
        val store = ScreenshotDraftStore(context)
        check(store.load() == null)
        val previous = File(context.filesDir, "screenshot-drafts/${UUID.randomUUID()}.img")
        val picked = File.createTempFile("synthetic-invitation-", ".png", context.cacheDir)
        previous.parentFile!!.mkdirs()
        writeImage(previous, Color.RED)
        writeImage(picked, Color.BLUE, invitation = true)
        val oldDraft = ScreenshotDraft(previous.name, "Previous synthetic import", "2027-02-02",
            "15:00", "16:00", false, "", "", "", null, null, writeAttempted = uncertainWrite)
        val androidPrefs = context.getSharedPreferences("ham-android-calendars", 0)
        val oldEnabled = androidPrefs.getBoolean("enabled", false)
        androidPrefs.edit().putBoolean("enabled", false).commit()
        try {
            store.save(oldDraft, durable = true)
            val selected = mutableStateOf<Uri?>(Uri.fromFile(picked))
            lateinit var model: HamViewModel
            compose.runOnUiThread {
                model = HamViewModel(context.applicationContext as Application)
                check(model.server.value.isBlank() && !model.hasAgendaSource)
            }
            compose.setContent { MaterialTheme {
                ScreenshotPage(model, selected.value, {}, {}, {}, { selected.value = null })
            } }
            compose.waitUntil(10_000) {
                compose.onAllNodesWithContentDescription("Selected image").fetchSemanticsNodes().isNotEmpty()
            }
            val preview = compose.onNodeWithContentDescription("Selected image").captureToImage().toPixelMap()
            val corner = preview[preview.width / 2, preview.height * 9 / 10]
            assertTrue("The preview should show the newly selected blue image", corner.blue > 0.9f && corner.red < 0.1f)
            assertEquals(oldDraft, store.load())
            val read = compose.onNodeWithText("Read image")
            if (uncertainWrite) {
                read.assertIsNotEnabled()
                compose.onNodeWithText("Resume previous draft").performScrollTo().performClick()
                compose.onNodeWithText("Previous synthetic import").assertExists()
                assertEquals(oldDraft, store.load())
            } else {
                read.performScrollTo().assertIsEnabled().performClick()
                compose.onNodeWithText("Keep previous draft").performClick()
                assertEquals(oldDraft, store.load())
                read.performClick()
                compose.onNodeWithText("Read new image").performClick()
                compose.waitUntil(20_000) {
                    compose.onAllNodesWithText("Event title").fetchSemanticsNodes().isNotEmpty()
                }
                val replacement = requireNotNull(store.load())
                assertTrue(replacement.title.contains("GARDEN OPEN HOUSE", ignoreCase = true))
                assertTrue(replacement.originalText.contains("GARDEN OPEN HOUSE", ignoreCase = true))
                assertTrue(replacement.description.isEmpty())
                assertNotEquals(previous.name, replacement.filename)
                assertFalse(previous.exists())
                assertTrue(picked.exists())
            }
        } finally {
            androidPrefs.edit().putBoolean("enabled", oldEnabled).commit()
            store.clear()
            previous.delete()
            picked.delete()
        }
    }

    private fun writeImage(file: File, background: Int, invitation: Boolean = false) {
        val bitmap = Bitmap.createBitmap(1200, 600, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(background)
        if (invitation) {
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRect(20f, 20f, 1180f, 480f, paint)
            paint.color = Color.BLACK
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.textSize = 76f
            canvas.drawText("GARDEN OPEN HOUSE", 60f, 145f, paint)
            canvas.drawText("FEBRUARY 3, 2027", 60f, 260f, paint)
            canvas.drawText("3:30 PM", 60f, 375f, paint)
        }
        file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
    }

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
                model.androidEnabled.value = true
            }
            compose.setContent { MaterialTheme {
                ScreenshotPage(model, null, {}, { saved.set(true) }, { settings.set(true) }, {})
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
