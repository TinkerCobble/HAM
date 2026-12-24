package com.tinkercobble.ham.data

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** OCR suggestions are never authoritative. The review screen requires an explicit save. */
data class ScreenshotSuggestion(
    val title: String,
    val dates: List<LocalDate>,
    val start: LocalTime?,
    val end: LocalTime?,
    val venue: String,
    val address: String,
    val description: String,
    val warnings: List<String>,
)

object ScreenshotExtraction {
    private val namedDate = Regex(
        """\b(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:t(?:ember)?)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)\.?\s*(\d{1,2})(?:st|nd|rd|th)?(?:\s*[,·•]?\s*(20\d{2}))?\b""",
        RegexOption.IGNORE_CASE)
    private val months = java.time.Month.values().associateBy { it.name.take(3) }
    private val numericDate = Regex("\\b(0?[1-9]|1[0-2])/(0?[1-9]|[12]\\d|3[01])/(20\\d{2}|\\d{2})\\b")
    private val timeRange = Regex("\\b(1[0-2]|0?[1-9]):?([0-5]\\d)?\\s*(AM|PM)?\\s*[-–—to]+\\s*(1[0-2]|0?[1-9]):?([0-5]\\d)?\\s*(AM|PM)\\b", RegexOption.IGNORE_CASE)
    private val singleTime = Regex("\\b(1[0-2]|0?[1-9])(?::([0-5]\\d))?\\s*(AM|PM)\\b", RegexOption.IGNORE_CASE)
    private val street = Regex("\\b\\d{1,6}\\s+[\\w .'-]+\\s+(?:Street|St|Road|Rd|Avenue|Ave|Boulevard|Blvd|Drive|Dr|Lane|Ln|Court|Ct|Way|Square|Sq)\\.?\\b(?:[^\\n]{0,70})?", RegexOption.IGNORE_CASE)
    private val cityState = Regex("^[\\p{L} .'-]+,?\\s+[A-Z]{2}\\s+\\d{5}(?:-\\d{4})?$", RegexOption.IGNORE_CASE)

    fun parse(text: String): ScreenshotSuggestion {
        val lines = text.lineSequence().map(::cleanLine).filter { it.isNotEmpty() }.toList()
        val warnings = mutableListOf<String>()
        val dates = mutableListOf<LocalDate>()
        namedDate.findAll(text).forEach { match ->
            val year = match.groupValues[3].toIntOrNull()
            if (year == null) warnings += "A date has no year. Confirm it before saving."
            else runCatching {
                val month = months.getValue(match.groupValues[1].take(3).uppercase(Locale.US))
                LocalDate.of(year, month, match.groupValues[2].toInt())
            }.getOrNull()?.let { dates += it }
        }
        numericDate.findAll(text).forEach { match ->
            val year = match.groupValues[3].toInt().let { if (it < 100) 2000 + it else it }
            runCatching { LocalDate.of(year, match.groupValues[1].toInt(), match.groupValues[2].toInt()) }
                .getOrNull()?.let { dates += it }
        }
        val clockText = text.replace(Regex("""(?i)\b([01]?\d)\s*[:.]\s*([0-5Oo][0-9Oo])\s*([ap])\.?\s*m\.?\b""")) {
            it.groupValues[1] + ":" + it.groupValues[2].replace('o', '0', ignoreCase = true) + " " + it.groupValues[3] + "M"
        }.replace(Regex("(?i)\\b([ap])\\s*\\.\\s*m\\.?"), "$1M")
            .replace(Regex("(?<=\\d)\\s*:\\s*(?=\\d)"), ":")
        val expiry = Regex("(?i)\\b(?:expires?|expiration|expiry)\\b[^\\n]*").find(clockText)
        val expiryTime = expiry?.let { singleTime.find(it.value) ?: singleTime.find(clockText.substring(it.range.last + 1).lineSequence().firstOrNull { line -> line.isNotBlank() }.orEmpty()) }
        val range = if (expiryTime == null) timeRange.find(clockText) else null
        fun clock(hour: String, minute: String, meridiem: String): LocalTime {
            val h = hour.toInt() % 12 + if (meridiem.equals("PM", true)) 12 else 0
            return LocalTime.of(h, minute.ifBlank { "0" }.toInt())
        }
        val suffix = range?.groupValues?.get(6).orEmpty()
        val firstSuffix = range?.groupValues?.get(3)?.ifBlank { suffix }.orEmpty()
        val times = singleTime.findAll(clockText).toList()
        val alone = expiryTime ?: if (range == null && times.size == 1) times.single() else null
        if (expiryTime != null) warnings += "Expiration time selected. Confirm that this is when you want the event to start."
        else if (range == null && times.size > 1) warnings += "Several times found. Choose the intended event time."
        val start = if (range != null) clock(range.groupValues[1], range.groupValues[2], firstSuffix)
            else alone?.let { clock(it.groupValues[1], it.groupValues[2], it.groupValues[3]) }
        val end = if (range != null) clock(range.groupValues[4], range.groupValues[5], suffix) else null
        if (range == null && start == null) warnings += "No time found. Choose a time or all-day."
        if (dates.isEmpty()) warnings += "No unambiguous date with a year found. Enter the date."
        val addresses = lines.mapIndexedNotNull { index, line ->
            street.find(line)?.value?.let { found ->
                val next = lines.getOrNull(index + 1).orEmpty()
                if (cityState.matches(next) && !found.contains(Regex("\\b[A-Z]{2}\\s+\\d{5}\\b"))) "$found, $next" else found
            }
        }.distinct()
        if (addresses.size > 1) warnings += "Several addresses appear. Check which belongs to the event."
        val title = titleChoices(text).firstOrNull().orEmpty()
        val place = lines.firstNotNullOfOrNull { placeLine.matchEntire(it) }
        val sentenceWords = Regex("\\b(is|are|was|will|always|please|bring|join|make|your|the)\\b", RegexOption.IGNORE_CASE)
        val venue = place?.groupValues?.get(2) ?: lines.firstOrNull { line -> line != title && line.length in 4..70 &&
            venueWords.containsMatchIn(line) && !sentenceWords.containsMatchIn(line) &&
            !line.contains('!') && !line.contains('.') && !namedDate.containsMatchIn(line) &&
            !street.containsMatchIn(line) }.orEmpty()
        return ScreenshotSuggestion(title, dates.distinct(), start, end, venue, addresses.firstOrNull() ?: place?.groupValues?.get(1).orEmpty(),
            text.trim(), warnings.distinct())
    }

    private val venueWords = Regex("\\b(school|center|centre|library|club|hall|arena|church)\\b", RegexOption.IGNORE_CASE)
    private val placeLine = Regex("""^([\p{L} .’'-]{2,45},\s*[A-Z]{2})\s*(?:[—–•|]|-+)\s*([\p{L}\d].{2,78})$""")
    private val matchup = Regex("""(?i)\p{L}\s+v(?:s\.?|ersus)\s+\p{L}""")
    private val interfaceText = Regex(
        """(?i)\b(?:you (?:accepted|received)|show more|view seat map|get your tickets|add to wallet|manage tickets|ticket details|order number|section \d+|sec\.? \S+,? seat|sign in|google pay|transfer tickets|safetix)\b""")
    private val decoration = Regex("""^[^\p{L}\p{N}]+|[\s|•—–]+$""")
    private fun cleanLine(line: String) = line.trim().replace(decoration, "").trim()

    /** Prefer a matchup or the line directly before a date over navigation, branding or seat rows. */
    fun titleChoices(text: String): List<String> {
        val lines = text.lineSequence().map(::cleanLine).filter { it.length >= 2 }.toList()
        return lines.withIndex().filter { (_, line) ->
            line.length in 4..120 && line.count(Char::isLetter) >= 3 &&
                !namedDate.containsMatchIn(line) && !numericDate.containsMatchIn(line) &&
                !singleTime.containsMatchIn(line) && !street.containsMatchIn(line) &&
                !placeLine.matches(line) && !interfaceText.containsMatchIn(line) &&
                !line.startsWith("http", true)
        }.sortedByDescending { (index, line) ->
            val next = lines.getOrNull(index + 1).orEmpty()
            when {
                matchup.containsMatchIn(line) -> 3
                venueWords.containsMatchIn(line) -> 0
                namedDate.containsMatchIn(next) || numericDate.containsMatchIn(next) -> 2
                else -> 1
            }
        }.map { it.value }.distinct().take(12)
    }

    fun reviewWarnings(warnings: List<String>, date: String, start: String, allDay: Boolean): List<String> {
        val validDate = runCatching { LocalDate.parse(date.trim()) }.isSuccess
        val validTime = allDay || EventEntryTime.parse(start) != null
        return warnings.filterNot {
            (validTime && it == "No time found. Choose a time or all-day.") ||
                (validDate && it == "No unambiguous date with a year found. Enter the date.")
        }
    }

    fun eventLocation(venue: String, address: String): String {
        val cleanVenue = venue.trim()
        val cleanAddress = address.trim()
        if (cleanAddress.isBlank()) return cleanVenue
        if (cleanVenue.isBlank()) return cleanAddress
        val repeatsVenue = cleanAddress.startsWith(cleanVenue, ignoreCase = true) &&
            (cleanAddress.length == cleanVenue.length || cleanAddress[cleanVenue.length] in charArrayOf(',', ' '))
        return if (repeatsVenue) cleanAddress else "$cleanVenue, $cleanAddress"
    }
}
