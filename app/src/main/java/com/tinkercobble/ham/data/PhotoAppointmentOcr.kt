package com.tinkercobble.ham.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Reads a scoped image URI in memory for on-device recognition. */
object PhotoAppointmentOcr {
    private const val MAX_BYTES = 10 * 1024 * 1024
    private fun bitmap(context: Context, uri: Uri, angle: Float, cropPercent: Int): Bitmap {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                require(output.size() + read <= MAX_BYTES) { "Image exceeds 10 MB" }
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        } ?: error("Could not open photo")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth in 1..12000 && bounds.outHeight in 1..12000) { "Unsupported photo" }
        val sample = generateSequence(1) { it * 2 }.first {
            bounds.outWidth / it <= 2600 && bounds.outHeight / it <= 2600 }
        val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample }) ?: error("Could not decode photo")
        val cut = cropPercent.coerceIn(0, 40)
        val insetX = original.width * cut / 100
        val insetY = original.height * cut / 100
        val cropped = if (cut == 0) original else Bitmap.createBitmap(original, insetX, insetY,
            original.width - insetX * 2, original.height - insetY * 2)
        if (cropped !== original) original.recycle()
        if (angle == 0f) return cropped
        val rotated = Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height,
            Matrix().apply { postRotate(angle) }, true)
        if (rotated !== cropped) cropped.recycle()
        return rotated
    }

    suspend fun preview(context: Context, uri: Uri, angle: Float, cropPercent: Int): Bitmap =
        withContext(Dispatchers.IO) { bitmap(context, uri, angle, cropPercent) }

    suspend fun read(context: Context, uri: Uri, angle: Float, cropPercent: Int): String =
        recognize(context, uri, angle, cropPercent) { it.getUTF8Text().orEmpty() }

    internal suspend fun flyerWords(context: Context, uri: Uri, angle: Float, cropPercent: Int): List<FlyerWord> =
        recognize(context, uri, angle, cropPercent, prepare = ::flyerContrast) { tess ->
            positionedWords(tess)
        }

    internal suspend fun scheduleWords(context: Context, image: Bitmap): List<FlyerWord> =
        withContext(Dispatchers.IO) {
            withTesseract(context, image) { tess -> positionedWords(tess) }
        }

    private fun positionedWords(tess: TessBaseAPI): List<FlyerWord> {
        tess.setPageSegMode(TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT)
        tess.getUTF8Text()
        val words = mutableListOf<FlyerWord>()
        val iterator = tess.resultIterator
        if (iterator != null) try {
            val level = TessBaseAPI.PageIteratorLevel.RIL_WORD
            iterator.begin()
            do {
                val text = iterator.getUTF8Text(level)?.trim().orEmpty()
                if (text.isNotBlank()) {
                    val box = iterator.getBoundingRect(level)
                    words += FlyerWord(text, box.left, box.top, box.right, box.bottom)
                }
            } while (iterator.next(level))
        } finally {
            iterator.delete()
        }
        // Numbers printed below a month label are often treated as decoration by page OCR.
        tess.setPageSegMode(TessBaseAPI.PageSegMode.PSM_SINGLE_LINE)
        tess.setVariable(TessBaseAPI.VAR_CHAR_WHITELIST, "0123456789")
        for (month in FlyerEvents.stackedMonths(words)) {
            val width = month.right - month.left
            val top = month.bottom + 1
            val height = month.height * 5 / 2
            // Keep the rectangle within the image and the found text area.
            val bottom = (top + height).coerceAtMost(words.maxOf { it.bottom })
            if (width <= 0 || bottom <= top) continue
            tess.setRectangle(month.left, top, width, bottom - top)
            val day = tess.getUTF8Text()?.trim().orEmpty()
            val dayNumber = day.toIntOrNull() ?: continue
            if (dayNumber !in 1..31) continue
            words.removeAll { it.top >= top && it.centerY < bottom && it.left >= month.left &&
                it.right <= month.right && it.text.toIntOrNull() != null }
            words += FlyerWord(day, month.left, top, month.right, bottom)
        }
        return words
    }

    private fun flyerContrast(image: Bitmap): Bitmap {
        val width = image.width
        val height = image.height
        val pixels = IntArray(width * height)
        image.getPixels(pixels, 0, width, 0, 0, width, height)
        for (index in pixels.indices) {
            val rgb = pixels[index]
            val darkestChannel = minOf((rgb shr 16) and 255, (rgb shr 8) and 255, rgb and 255)
            pixels[index] = if (darkestChannel < 155) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private suspend fun <T> recognize(context: Context, uri: Uri, angle: Float, cropPercent: Int,
        prepare: (Bitmap) -> Bitmap = { it },
        extract: (TessBaseAPI) -> T): T =
        withContext(Dispatchers.IO) {
            val image = bitmap(context, uri, angle, cropPercent)
            try { withTesseract(context, image, prepare, extract) } finally { image.recycle() }
        }

    private fun <T> withTesseract(context: Context, image: Bitmap,
        prepare: (Bitmap) -> Bitmap = { it }, extract: (TessBaseAPI) -> T): T {
        val base = File(context.filesDir, "ocr")
        val tessdata = File(base, "tessdata").apply { mkdirs() }
        val trained = File(tessdata, "eng.traineddata")
        if (!trained.exists() || trained.length() != 4_113_088L) {
            context.assets.open("tessdata/eng.traineddata").use { src -> trained.outputStream().use(src::copyTo) }
        }
        val tess = TessBaseAPI()
        try {
            check(tess.init(base.absolutePath, "eng")) { "OCR could not start" }
            val input = prepare(image)
            try {
                tess.setImage(input)
                return extract(tess)
            } finally {
                if (input !== image) input.recycle()
            }
        } finally {
            tess.recycle()
        }
    }
}
