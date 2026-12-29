package com.tinkercobble.ham.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt

/** A scoped document may come from a pipe. Make it seekable without retaining the school document. */
internal object SchedulePdf {
    private const val MAX_BYTES = 25 * 1024 * 1024
    private const val MAX_PAGES = 32
    class Limit(message: String) : Exception(message)
    data class Row(val page: Int, val event: FlyerEvent)

    private suspend fun <T> open(context: Context, uri: Uri, read: suspend (PdfRenderer) -> T): T =
        withContext(Dispatchers.IO) {
            val file = File.createTempFile("schedule-", ".pdf", context.cacheDir)
            try {
                context.contentResolver.openInputStream(uri)!!.use { input ->
                    file.outputStream().use { output ->
                        val buffer = ByteArray(32768)
                        var total = 0
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buffer)
                            if (n < 0) break
                            total += n
                            if (total > MAX_BYTES) throw Limit("Choose a PDF smaller than 25 MB.")
                            output.write(buffer, 0, n)
                        }
                    }
                }
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                    file.delete()
                    PdfRenderer(fd).use { pdf ->
                        if (pdf.pageCount !in 1..MAX_PAGES) throw Limit("Choose a PDF with 1 to 32 pages.")
                        read(pdf)
                    }
                }
            } finally {
                file.delete()
            }
        }

    private fun PdfRenderer.Page.renderSheet(side: Int): Bitmap {
        require(width > 0 && height > 0)
        val scale = side.toDouble() / maxOf(width, height)
        val image = Bitmap.createBitmap((width * scale).roundToInt().coerceAtLeast(1),
            (height * scale).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        try {
            image.eraseColor(Color.WHITE)
            render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return image
        } catch (e: Exception) {
            image.recycle()
            throw e
        }
    }

    suspend fun preview(context: Context, uri: Uri, number: Int) = open(context, uri) { pdf ->
        pdf.openPage(number - 1).use { it.renderSheet(1500) }
    }

    suspend fun read(context: Context, uri: Uri, today: LocalDate,
        progress: suspend (Int, Int) -> Unit): List<Row> = open(context, uri) { pdf ->
        val result = mutableListOf<Row>()
        var schoolYear: Int? = null
        repeat(pdf.pageCount) { index ->
            currentCoroutineContext().ensureActive()
            progress(index + 1, pdf.pageCount)
            val words = pdf.openPage(index).use { page ->
                val bitmap = page.renderSheet(2200)
                try {
                    PhotoAppointmentOcr.scheduleWords(context, bitmap)
                } finally {
                    bitmap.recycle()
                }
            }
            currentCoroutineContext().ensureActive()
            if (words.size > 3000) throw Limit("Page ${index + 1} is too dense. Try a shorter list of dates.")
            schoolYear = FlyerEvents.schoolYear(words) ?: schoolYear
            val events = FlyerEvents.parse(words, today, schoolYear)
            if (events.size >= 100 || result.size + events.size > 500)
                throw Limit("Too many dates. Choose a shorter PDF or split the schedule into sections.")
            events.forEach { result.add(Row(index + 1, it)) }
        }
        result.distinctBy { Triple(it.event.date, it.event.title.trim().lowercase(), it.event.notes.trim()) }
    }
}
