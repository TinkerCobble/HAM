package com.tinkercobble.ham.data

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class CalendarLinksTest {
    private val eastern = ZoneId.of("America/New_York")
    private val google = "https://calendar.google.com/calendar/render?action=TEMPLATE&"
    private val dates = "dates=20300114T223000Z%2F20300114T225000Z"
    private fun parse(value: String) = CalendarLinks.parse(CalendarLinks.extract(value), eastern)

    @Test fun decodesSharedTemplateAndPreservesShortDuration() {
        val draft = parse("Add this event\n" + google + dates + "&text=Studio+tour&location=Room%20A&details=A%26B%2BC")
        assertEquals("Studio tour", draft.title)
        assertEquals("A&B+C", draft.description)
        assertEquals("Room A", draft.location)
        assertEquals("17:30", draft.startText)
        assertEquals("17:50", draft.endText)
        assertFalse(draft.allDay)
    }

    @Test fun allDayRangeUsesExclusiveEnd() {
        val draft = parse(google + "dates=20300804/20300807&text=Break")
        assertEquals(LocalDate.of(2030, 8, 4), draft.date)
        assertEquals(LocalDate.of(2030, 8, 7), draft.endExclusive)
        assertTrue(draft.allDay)
    }

    @Test fun floatingTimeWithSourceZoneCanCrossToPreviousDay() {
        val draft = parse("https://calendar.google.com/calendar/u/0/eventedit?dates=20300501T010000/20300501T020000&ctz=Europe%2FLondon")
        assertEquals(LocalDate.of(2030, 4, 30), draft.date)
        assertEquals("20:00", draft.startText)
    }

    @Test fun outlookComposeLink() {
        val draft = parse("https://outlook.live.com/calendar/0/deeplink/compose?subject=Workshop&startdt=2030-07-01T13%3A30%3A00Z&enddt=2030-07-01T14%3A00%3A00Z")
        assertEquals("Workshop", draft.title)
        assertEquals("09:30", draft.startText)
        assertEquals("10:00", draft.endText)
    }

    @Test fun subscriptionKeepsEscapedBytesAndUsesHttps() {
        assertEquals("https://example.org/feed.ics?a=b%2Fc",
            CalendarLinks.feed(CalendarLinks.extract("webcal://example.org/feed.ics?a=b%2Fc")))
    }

    @Test fun rejectOtherHostsAmbiguousInvalidAndUnsupportedEvents() {
        val good = google + dates
        listOf(good.replace("google.com", "google.com.example.org"), good.replace("google.com", "google.com@example.org"),
            good + " " + good, good + "&" + dates, good + "&recur=RRULE", google + "dates=20300230/20300302",
            good.replace("2250", "2210"), good.replace("2250", "2251").replace("225100", "225101"),
            google + "dates=20300114T223000Z/20300115T223000Z", good.replace("TEMPLATE", "VIEW"),
            good.replace("render", "unrelated"), "https://example.org/" + good,
            "webcal://name@example.org/feed.ics").forEach {
                assertTrue(runCatching { parse(it) }.isFailure)
            }
    }
}
