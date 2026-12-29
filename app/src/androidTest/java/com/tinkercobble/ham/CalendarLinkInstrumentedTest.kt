package com.tinkercobble.ham

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.tinkercobble.ham.data.QuickAddDraft
import com.tinkercobble.ham.data.QuickAddDraftStore
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class CalendarLinkInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val google = "https://calendar.google.com/calendar/render?action=TEMPLATE&dates=20300114T223000Z%2F20300114T225000Z&text=Studio+tour&location=Gallery"

    private fun offered(intent: Intent) = context.packageManager.queryIntentActivities(
        intent.setPackage(context.packageName), PackageManager.MATCH_DEFAULT_ONLY).any {
            it.activityInfo.name == MainActivity::class.java.name
        }

    @Test fun matchesOnlyCalendarRoutesAndShares() {
        fun view(uri: String) = offered(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addCategory(Intent.CATEGORY_BROWSABLE))
        assertTrue(view(google))
        assertTrue(view("https://outlook.live.com/calendar/0/deeplink/compose?subject=Tour"))
        assertTrue(view("webcal://example.org/events.ics"))
        assertFalse(view("https://calendar.google.com/calendar/"))
        assertFalse(view("https://example.org/calendar/render"))
        assertTrue(offered(Intent(Intent.ACTION_SEND).setType("text/plain")))
        assertTrue(offered(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://example.org/1"), "text/calendar")))
        assertTrue(offered(Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)))
    }

    @Test fun sharedLinkAndNativeInsertPreserveDraft() {
        check(context.packageName.endsWith(".debug") && (android.os.Build.FINGERPRINT.contains("generic") ||
            android.os.Build.MODEL.contains("SDK")))
        val store = QuickAddDraftStore(context)
        val old = store.load()
        val activity = compose.activity
        val launchIntent = activity.intent
        val draft = QuickAddDraft("Original", "", "", "2030-01-02", true, "09:00", "10:00", "", null, null, "4")
        fun launch(intent: Intent, title: String) {
            compose.runOnUiThread {
                activity.startActivity(intent.setPackage(context.packageName).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
            }
            compose.waitUntil(20_000) { compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText("Linked event").assertIsDisplayed()
            compose.onNodeWithText("Review").assertIsDisplayed()
        }
        try {
            store.save(draft)
            launch(Intent(Intent.ACTION_VIEW, Uri.parse(google)), "Studio tour")
            launch(Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, google.replace("Studio+tour", "Gallery+visit")), "Gallery visit")
            launch(Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, "Native meeting")
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, Instant.parse("2030-01-14T15:00:00Z").toEpochMilli())
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, Instant.parse("2030-01-14T15:20:00Z").toEpochMilli()),
                "Native meeting")
            compose.waitForIdle()
            assertEquals(draft, store.load())
        } finally {
            // ActivityScenario identifies its launcher by intent during teardown.
            compose.runOnUiThread { activity.intent = launchIntent }
            if (old == null) store.clear() else store.save(old)
        }
    }
}
