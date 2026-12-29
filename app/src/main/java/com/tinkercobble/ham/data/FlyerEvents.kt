package com.tinkercobble.ham.data

import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

internal data class FlyerWord(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val centerY get() = (top + bottom) / 2
    val height get() = bottom - top
}

internal data class FlyerEvent(
    val date: LocalDate,
    val title: String,
    val notes: String,
    val inferredYear: Boolean,
    val weekdayMismatch: Boolean,
)

/** Reassembles printed rows by position when OCR reads the date and event columns separately. */
internal object FlyerEvents {
    private val months = Month.values().flatMap { month ->
        listOf(TextStyle.FULL, TextStyle.SHORT).map { month.getDisplayName(it, Locale.US).lowercase(Locale.US) to month }
    }.toMap() + ("sept" to Month.SEPTEMBER)
    private val weekdays = java.time.DayOfWeek.values().flatMap { day ->
        listOf(TextStyle.FULL, TextStyle.SHORT).map { day.getDisplayName(it, Locale.US).lowercase(Locale.US) to day }
    }.toMap()
    private val numericDate = Regex("""(\d{1,2})/(\d{1,2})(?:/(\d{2}|\d{4}))?""")
    private val dayOfMonth = Regex("""(\d{1,2})(?:st|nd|rd|th)?""")
    private val printedYear = Regex("""20\d\d""")
    private val letters = Regex("""\p{L}{2}""")

    private data class Anchor(
        val date: LocalDate,
        val words: Set<FlyerWord>,
        val inferredYear: Boolean,
        val weekdayMismatch: Boolean,
    ) {
        val left get() = words.minOf { it.left }
        val right get() = words.maxOf { it.right }
        val top get() = words.minOf { it.top }
        val bottom get() = words.maxOf { it.bottom }
    }

    /** A printed academic year applies across pages. Explicit row years always win. */
    fun schoolYear(words: List<FlyerWord>): Int? {
        val heading = lines(words.sortedBy { it.top }.take(36)).take(4).joinToString(" ")
        val range = Regex("""\b(20\d{2})\s*[-–—/]\s*(20\d{2}|\d{2})\b""").find(heading) ?: return null
        val first = range.groupValues[1].toInt()
        val last = range.groupValues[2].toInt().let { if (it < 100) 2000 + it else it }
        return first.takeIf { last == first + 1 }
    }

    fun parse(words: List<FlyerWord>, today: LocalDate, schoolYear: Int? = null): List<FlyerEvent> {
        val clean = words.filter { it.height > 0 && it.text.isNotBlank() }
        if (clean.isEmpty()) return emptyList()
        val height = clean.map { it.height }.sorted()[clean.size / 2].coerceAtLeast(1)
        val anchors = clean.mapNotNull { findDate(it, clean, today, height, schoolYear) }.sortedBy(Anchor::top)
        if (anchors.isEmpty()) return emptyList()
        val dateLeft = anchors.minOf(Anchor::left)
        val aligned = anchors.filter { it.left <= dateLeft + height * 3 }
        val dates = (if (aligned.size >= 2) aligned else anchors).take(100)
        val used = dates.flatMap { it.words }.toSet()
        val dateRight = dates.maxOf(Anchor::right)
        val stacked = dates.count { it.bottom - it.top > height * 3 / 2 } * 2 >= dates.size
        val columnWords = clean.filter { it.left >= dateRight + height / 3 && letters.containsMatchIn(it.text) }
        val tolerance = (height / 3).coerceAtLeast(1)
        val bodyLeft = if (stacked) columnWords.groupBy { it.left / tolerance }
            .maxByOrNull { (_, group) -> group.size }?.value?.takeIf { it.size >= dates.size }
            ?.minOf { it.left }?.minus(tolerance) ?: dateRight + tolerance else dateRight + tolerance
        val weekdayOffsets = dates.mapNotNull { date ->
            date.words.firstOrNull(::isMonth)?.let { it.top - date.top }?.takeIf { it > 0 }
        }.sorted()
        val weekdayOffset = weekdayOffsets.getOrElse(weekdayOffsets.size / 2) { 0 }
        fun rowTop(date: Anchor): Int = if (stacked) {
            date.words.firstOrNull(::isMonth)?.let { minOf(it.top - weekdayOffset, date.top) } ?: date.top
        } else date.top
        val spacing = dates.zipWithNext { a, b -> rowTop(b) - rowTop(a) }.filter { it > 0 }.sorted()
        val rowHeight = spacing.getOrElse(spacing.size / 2) { height * 6 }
        return dates.mapIndexedNotNull { index, date ->
            val start = rowTop(date) - height / 2
            val end = dates.getOrNull(index + 1)?.let { rowTop(it) - height / 2 }
                ?: (start + rowHeight + height / 2).coerceAtLeast(date.bottom + height * 2)
            val row = clean.filter { it !in used && it.centerY in start until end }
            val below = row.filter { it.top >= date.bottom - height / 4 }
            val beside = row.filter { it.left >= bodyLeft }
            val content = if (date.bottom - date.top <= height * 3 / 2) {
                row.filter { it.left >= date.right || it in below }
            } else if (beside.any { letters.containsMatchIn(it.text) }) beside
            else below
            val lines = lines(content)
            val first = lines.indexOfFirst { letters.containsMatchIn(it) }
            if (first < 0) return@mapIndexedNotNull null
            val headline = lines[first].trimStart('•', '-', '|', ' ').trim()
            val parts = headline.split(Regex(""":(?!\d)"""), limit = 2)
            val title = parts.first().trimEnd()
            val notes = (listOf(parts.getOrNull(1).orEmpty().trim()) + lines.drop(first + 1))
                .filter(String::isNotBlank).joinToString(" ")
            if (title.isBlank()) return@mapIndexedNotNull null
            FlyerEvent(date.date, title, notes, date.inferredYear, date.weekdayMismatch)
        }.distinctBy { Triple(it.date, it.title.lowercase(Locale.US), it.notes) }
    }

    fun stackedMonths(words: List<FlyerWord>): List<FlyerWord> {
        val names = words.filter(::isMonth)
        val column = names.map { sample ->
            names.filter { abs(it.left - sample.left) <= sample.height && abs(it.right - sample.right) <= sample.height * 2 }
        }.maxByOrNull { it.size }.orEmpty()
        return column.takeIf { it.size >= 3 && it.zipWithNext().all { (a, b) -> abs(a.top - b.top) > a.height * 2 } }
            .orEmpty().sortedBy { it.top }.take(100)
    }

    private fun isMonth(word: FlyerWord) = token(word) in months

    private fun findDate(word: FlyerWord, words: List<FlyerWord>, today: LocalDate, height: Int, schoolYear: Int?): Anchor? {
        val token = token(word)
        val numeric = numericDate.matchEntire(token)
        val month = months[token]?.value ?: numeric?.groupValues?.get(1)?.toInt() ?: return null
        val column = words.filter { abs(it.left - word.left) <= height * 2 }
        val weekday = words.filter { weekdays.containsKey(token(it)) && (
            (it.right <= word.left && word.left - it.right <= height * 2 && sameLine(it, word)) ||
                (it in column && it.bottom <= word.top + height / 4 && word.top - it.bottom <= height * 2)
            ) }.minByOrNull { abs(word.centerY - it.centerY) }
        // Date references inside prose are not the start of a new schedule row.
        if (words.any { it !in listOf(word, weekday) && it.right <= word.left &&
                word.left - it.right <= height * 2 && sameLine(it, word) && letters.containsMatchIn(it.text) }) return null
        val dayWord = if (numeric == null) {
            words.filter { it.left >= word.right && it.left - word.right <= height * 2 &&
                sameLine(it, word) && dayOfMonth.matches(token(it)) }.minByOrNull { it.left }
                ?: column.filter { it.top >= word.bottom - height / 4 && it.top - word.bottom <= height * 2 &&
                    dayOfMonth.matches(token(it)) }.minByOrNull { it.top }
        } else null
        val day = numeric?.groupValues?.get(2)?.toInt()
            ?: dayWord?.let { dayOfMonth.matchEntire(token(it))?.groupValues?.get(1)?.toInt() }
            ?: return null
        val last = dayWord ?: word
        val yearWord = words.filter { it.left >= last.right && it.left - last.right <= height * 2 &&
            sameLine(it, last) && printedYear.matches(token(it)) }.minByOrNull { it.left }
        val year = numeric?.groupValues?.get(3)?.toIntOrNull()?.let { if (it < 100) 2000 + it else it }
            ?: yearWord?.let { token(it).toInt() }
        val resolved = year ?: schoolYear?.let { if (month >= 7) it else it + 1 }
        val dates = (resolved?.let(::listOf) ?: listOf(today.year, today.year + 1, today.year - 1))
            .mapNotNull { runCatching { LocalDate.of(it, month, day) }.getOrNull() }
        val date = dates.minByOrNull { abs(ChronoUnit.DAYS.between(today, it)) } ?: return null
        val expected = weekday?.let { weekdays[token(it)] }
        return Anchor(date, listOfNotNull(weekday, word, dayWord, yearWord).toSet(), year == null,
            expected != null && expected != date.dayOfWeek)
    }

    private fun token(word: FlyerWord) = word.text.trim('.', ',', ':', ';', '(', ')').lowercase(Locale.US)

    private fun sameLine(a: FlyerWord, b: FlyerWord): Boolean =
        abs(a.centerY - b.centerY) * 2 <= maxOf(a.height, b.height)

    private fun lines(words: List<FlyerWord>): List<String> {
        val remaining = words.filter { it.text.any(Char::isLetterOrDigit) || it.text in setOf("&", "-", "–", "—", "/") }
            .sortedBy(FlyerWord::centerY).toMutableList()
        val result = mutableListOf<String>()
        while (remaining.isNotEmpty()) {
            val first = remaining.first()
            val line = remaining.filter { sameLine(first, it) }
            remaining.removeAll(line.toSet())
            result += line.sortedBy(FlyerWord::left).joinToString(" ") { it.text }
        }
        return result
    }
}
