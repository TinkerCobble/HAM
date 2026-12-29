package com.tinkercobble.ham

import android.app.Application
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
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Save 0 events"))
        compose.onNodeWithText("Save 0 events").assertIsNotEnabled()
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
