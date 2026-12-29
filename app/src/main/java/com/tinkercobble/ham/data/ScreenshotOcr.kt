package com.tinkercobble.ham.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

object ScreenshotOcr {
    private const val LIMIT = 10L * 1024 * 1024

    /** Caller owns the private temporary copy. Original content URI is never changed. */
    suspend fun copy(context: Context, uri: Uri): File = withContext(Dispatchers.IO) {
        // Some sharesheet providers omit MIME on the URI despite an image/* intent.
        // The bounded file and bitmap decoder below validate actual image content.
        val folder = File(context.filesDir, "screenshot-drafts").apply { mkdirs() }
        val file = File(folder, "${UUID.randomUUID()}.img")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        require(total <= LIMIT) { "Image exceeds 10 MB" }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: error("Could not open image")
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            require(bounds.outWidth in 1..12000 && bounds.outHeight in 1..12000) { "Unsupported image" }
            file
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

    suspend fun read(context: Context, file: File): String = withContext(Dispatchers.Default) {
        val path = file.absolutePath
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val scale = sampleSize(bounds.outWidth, bounds.outHeight, 7_000_000, 5400)
        val bitmap = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = scale })
            ?: error("Could not decode image")
        val width = bitmap.width
        val height = bitmap.height
        val transparent = BooleanArray(height)
        val pixels = try {
            val gray = ByteArray(width * height)
            val row = IntArray(width)
            for (y in 0 until height) {
                bitmap.getPixels(row, 0, width, 0, y, width, 1)
                transparent[y] = row.all { it ushr 24 == 0 }
                row.forEachIndexed { x, color ->
                    val light = ((color shr 16 and 255) * 30 + (color shr 8 and 255) * 59 + (color and 255) * 11) / 100
                    gray[y * width + x] = (255 - (255 - light) * (color ushr 24) / 255).toByte()
                }
            }
            gray
        } finally { bitmap.recycle() }
        repairRules(pixels, width, height, transparent)
        val base = File(context.filesDir, "ocr")
        val tessdata = File(base, "tessdata").apply { mkdirs() }
        val trained = File(tessdata, "eng.traineddata")
        if (!trained.exists() || trained.length() != 4_113_088L) {
            context.assets.open("tessdata/eng.traineddata").use { src -> trained.outputStream().use(src::copyTo) }
        }
        val tess = TessBaseAPI()
        try {
            check(tess.init(base.absolutePath, "eng")) { "OCR could not start" }
            fun readPass(mode: Int): String {
                tess.setPageSegMode(mode)
                tess.setImage(pixels, width, height, 1, width)
                return tess.getUTF8Text().orEmpty().trim().also { tess.clear() }
            }
            // Phone captures often contain artwork, banners and widely separated rows.
            val first = if (height > width * 3 / 2) TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT
                else TessBaseAPI.PageSegMode.PSM_AUTO
            val initial = readPass(first)
            fun score(result: String): Int {
                val event = ScreenshotExtraction.parse(result)
                return (if (event.dates.isNotEmpty()) 4 else 0) + (if (event.start != null) 3 else 0) +
                    (if (event.title.isNotBlank()) 2 else 0) + (if (event.venue.isNotBlank() || event.address.isNotBlank()) 1 else 0)
            }
            val initialScore = score(initial)
            if (initialScore >= 9) initial else {
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                val retry = readPass(if (first == TessBaseAPI.PageSegMode.PSM_AUTO)
                    TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT else TessBaseAPI.PageSegMode.PSM_AUTO)
                if (score(retry) > initialScore || (initial.isBlank() && retry.isNotBlank())) retry else initial
            }
        } finally { tess.recycle() }
    }

    internal fun sampleSize(w: Int, h: Int, maxPixels: Long, maxSide: Int): Int {
        require(w in 1..12000 && h in 1..12000)
        return generateSequence(1) { it * 2 }.first {
            val width = (w + it - 1) / it
            val height = (h + it - 1) / it
            width <= maxSide && height <= maxSide && width.toLong() * height <= maxPixels
        }
    }

    /** Interpolate narrow, full-width dark dividers only when surrounded by a light background. */
    internal fun repairRules(gray: ByteArray, width: Int, height: Int, transparent: BooleanArray? = null) {
        fun level(i: Int) = gray[i].toInt() and 255
        val rows = IntArray(height) { y ->
            var dark = 0
            var light = 0
            for (i in y * width until (y + 1) * width) {
                val pixel = level(i)
                if (pixel < 180) dark++ else if (pixel > 200) light++
            }
            when {
                // Some long captures have transparent stitching seams instead of visible rules.
                transparent?.get(y) == true || dark * 10 >= width * 9 -> -1
                light * 10 >= width * 6 -> 1
                else -> 0
            }
        }
        for (y in 1 until height - 1) {
            if (rows[y] != -1 || rows[y - 1] != 1) continue
            val bottom = (y + 1..minOf(height - 1, y + 6)).firstOrNull { rows[it] != -1 } ?: continue
            if (rows[bottom] != 1) continue
            for (x in 0 until width) {
                val shade = ((level((y - 1) * width + x) + level(bottom * width + x)) / 2).toByte()
                for (line in y until bottom) gray[line * width + x] = shade
            }
        }
    }
}
