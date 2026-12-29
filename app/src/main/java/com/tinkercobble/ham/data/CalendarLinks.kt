package com.tinkercobble.ham.data

import java.net.URI
import java.net.URLDecoder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/** Parse locally. Never fetch the supplied URL or trust a calendar/account from it. */
internal object CalendarLinks {
    private val url = Regex("""(?i)(?:https|webcals?)://[^\s<>]+""")
    private val stamp = DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss")
        .withResolverStyle(ResolverStyle.STRICT)
    private val google = Regex("""/calendar/(?:u/\d+/)?(?:render|eventedit)/?""")
    private val outlook = Regex("""/calendar/(?:\d+/)?(?:deeplink/compose|action/compose)/?""")

    fun extract(text: String): URI {
        require(text.length <= 32768)
        val uri = URI(url.findAll(text).single().value)
        require(uri.host != null && uri.rawUserInfo == null && uri.port in setOf(-1, 443))
        return uri
    }

    fun feed(uri: URI): String? = when (uri.scheme.lowercase()) {
        "webcal", "webcals" -> "https:" + uri.rawSchemeSpecificPart
        else -> null
    }

    fun parse(uri: URI, zone: ZoneId = ZoneId.systemDefault()): IcsImportDraft {
        require(uri.scheme.equals("https", true) && uri.rawUserInfo == null && uri.port in setOf(-1, 443))
        val host = uri.host.lowercase()
        val path = uri.rawPath
        val isGoogle = host in setOf("calendar.google.com", "www.google.com") && google.matches(path)
        require(isGoogle || host in setOf("outlook.live.com", "outlook.office.com", "outlook.office365.com") &&
            outlook.matches(path))
        val fields = mutableMapOf<String, String>()
        fun decode(s: String) = URLDecoder.decode(s, "UTF-8")
        for (field in requireNotNull(uri.rawQuery).split('&')) {
            val key = decode(field.substringBefore('=')).lowercase()
            if (key in setOf("dates", "action", "text", "details", "location", "ctz", "recur",
                    "startdt", "enddt", "subject", "body", "allday", "rrule")) {
                require(fields.put(key, decode(field.substringAfter('=', ""))) == null)
            }
        }
        require(fields["recur"].isNullOrBlank() && fields["rrule"].isNullOrBlank())
        val times = if (isGoogle) {
            require(fields["action"]?.equals("TEMPLATE", true) ?: path.contains("eventedit"))
            fields.getValue("dates").split('/')
        } else listOf(fields.getValue("startdt"), fields.getValue("enddt"))
        require(times.size == 2)
        val title = fields[if (isGoogle) "text" else "subject"].orEmpty()
        val notes = fields[if (isGoogle) "details" else "body"].orEmpty()
        val location = fields["location"].orEmpty()
        val allDay = if (isGoogle) times.first().length == 8 else
            fields["allday"].equals("true", true) || fields["allday"] == "1" || times.first().length == 10
        if (allDay) {
            val days = times.map { value ->
                if (isGoogle) {
                    require(value.length == 8)
                    LocalDate.parse(value, DateTimeFormatter.BASIC_ISO_DATE)
                } else {
                    require(value.length == 10 || value.substring(10).matches(Regex("""T00:00(?::00(?:\.0+)?)?Z?""")))
                    LocalDate.parse(value.take(10))
                }
            }
            return days(days[0], days[1], title, notes, location)
        }
        fun instant(value: String): Instant {
            if (!isGoogle) runCatching { OffsetDateTime.parse(value).toInstant() }.getOrNull()?.let { return it }
            val local = if (isGoogle) LocalDateTime.parse(value.removeSuffix("Z"), stamp)
                else LocalDateTime.parse(value)
            val inputZone = if (value.endsWith("Z")) ZoneOffset.UTC else fields["ctz"]?.let(ZoneId::of) ?: zone
            return local.toInstant(inputZone.rules.getValidOffsets(local).single())
        }
        return timed(instant(times[0]), instant(times[1]), title, notes, location, zone)
    }

    private fun draft(date: LocalDate, title: String, notes: String, location: String): IcsImportDraft {
        require(date.year in 1..9998 && title.length <= 1000 && title.none { it.code < 32 })
        val details = EventDraftDetails.of(notes, location)
        return IcsImportDraft(date, title.trim(), true, "", "", details.description, details.location)
    }

    fun days(first: LocalDate, end: LocalDate, title: String, notes: String, location: String): IcsImportDraft {
        require(end > first && end.year <= 9999)
        return draft(first, title, notes, location).copy(endExclusive = end)
    }

    fun timed(start: Instant, end: Instant, title: String, notes: String, location: String,
        zone: ZoneId = ZoneId.systemDefault()): IcsImportDraft {
        val first = start.atZone(zone)
        val last = end.atZone(zone)
        val from = first.toLocalTime().toString()
        val until = last.toLocalTime().toString()
        val exact = TimedEventTime.parse(first.toLocalDate(), from, until, zone)
        require(exact.start.toInstant() == start && exact.end.toInstant() == end)
        return draft(first.toLocalDate(), title, notes, location).copy(allDay = false,
            startText = from, endText = until, deviceZoneId = zone.id)
    }
}
