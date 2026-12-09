package com.tinkercobble.ham

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CalendarProviderKind
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.EventEntryTime
import com.tinkercobble.ham.data.EventImageAttachment
import com.tinkercobble.ham.data.VenueCandidate
import com.tinkercobble.ham.ui.HamViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalTime
import java.util.concurrent.atomic.AtomicInteger

class EventDetailsInstrumentedTest {
    @get:Rule val compose = createComposeRule()

    @Test fun savedEventStartsReadableAndEditorsFitInThePhoneDialog() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        check(context.packageName.endsWith(".debug"))
        check(android.os.Build.FINGERPRINT.contains("generic") || android.os.Build.MODEL.contains("SDK"))
        val source = CalendarSource("android:fixture", "Sample calendar", 7,
            provider = CalendarProviderKind.ANDROID)
        val marker = EventImageAttachment("Older imported notes", "11111111-1111-4111-8111-111111111111")
        val event = AgendaEvent(source.id, source.name, "Garden open house", "2027-02-03T11:00:00",
            "2027-02-03T13:00:00", false, marker.withNotes(), "123 Fictional St Sampletown NY",
            "fixture", null, source.provider)
        lateinit var model: HamViewModel
        compose.runOnUiThread {
            model = HamViewModel(context.applicationContext as Application)
            check(model.server.value.isBlank())
        }
        compose.setContent { MaterialTheme { EventDetails(event, source, model, {}, {}, {}) } }
        compose.onNodeWithText(event.summary).assertIsDisplayed()
        compose.onNodeWithText(event.location).assertExists()
        compose.onNodeWithText(
            "${EventEntryTime.display(LocalTime.of(11, 0))} – ${EventEntryTime.display(LocalTime.of(13, 0))}"
        ).assertExists()
        compose.onNodeWithText("Start time").assertDoesNotExist()
        compose.onNodeWithText(marker.notes).assertDoesNotExist()
        compose.onAllNodesWithText("ham-attachment://", substring = true).assertCountEquals(0)
        compose.onNodeWithText("Show notes").performScrollTo().performClick()
        compose.onNodeWithText(marker.notes).assertExists()
        compose.onNodeWithText("Edit title and time").performScrollTo().performClick()
        val start = compose.onNode(hasSetTextAction() and hasText("Start time"))
        val end = compose.onNode(hasSetTextAction() and hasText("End time"))
        start.performScrollTo().assertIsDisplayed()
        val startBounds = start.getUnclippedBoundsInRoot()
        assertTrue(startBounds.right - startBounds.left >= 125.dp)
        end.performScrollTo().assertIsDisplayed()
        val endBounds = end.getUnclippedBoundsInRoot()
        assertTrue(endBounds.top > start.getUnclippedBoundsInRoot().top)
        assertTrue(endBounds.right - endBounds.left >= 125.dp)
        compose.onNodeWithText("Edit location and notes").performScrollTo().performClick()
        compose.onNodeWithText("Check address").performScrollTo().assertIsEnabled()
        compose.onAllNodesWithText("ham-attachment://", substring = true).assertCountEquals(0)
    }

    @Test fun addressLookupIsExplicitAndCanRetryWithoutReplacingTheAddressAutomatically() {
        val entered = "123 Fictional St Sampletown NY"
        val matched = "123 Fictional Street, Sampletown, NY 12345"
        val location = mutableStateOf("Sample Community Center, $entered")
        val calls = AtomicInteger()
        compose.setContent { MaterialTheme { Column {
            AddressCheck(location.value, offline = false, onMatch = { location.value = it }, lookup = { _, query ->
                assertEquals(entered, query)
                if (calls.getAndIncrement() == 0) emptyList()
                else listOf(VenueCandidate("", matched, 0.0, 0.0))
            })
        } } }
        compose.runOnIdle { assertEquals(0, calls.get()) }
        compose.onNodeWithText("Check address").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("No address match found", substring = true)
            .fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Check again").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText(matched).fetchSemanticsNodes().isNotEmpty() }
        compose.runOnIdle { assertEquals("Sample Community Center, $entered", location.value) }
        compose.onNodeWithText(matched).performClick()
        compose.onNodeWithText("Address match selected").assertExists()
        compose.runOnIdle { assertEquals("Sample Community Center, $matched", location.value) }
    }
}
