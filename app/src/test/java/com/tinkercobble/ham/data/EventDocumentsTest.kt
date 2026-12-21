package com.tinkercobble.ham.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EventDocumentsTest {
    @Test fun readsNotesLinksAndOriginalImageWithoutTreatingEveryLinkAsADocument() {
        val imageId = "12345678-1234-1234-1234-123456789abc"
        val event = AgendaEvent("demo", "Demo", "Example", "2026-12-21", "2026-12-22", true,
            EventImageAttachment(
                "Flyer: https://example.org/doc/123\nRead (https://example.org/file.pdf).\n" +
                    "See https://example.org/about and https://username:password@example.org/file.pdf.",
                imageId,
            ).withNotes(), "", "demo-event", null,
            documentUrls = listOf("https://example.org/doc/123", "file:///secret.pdf"))
        val result = EventDocuments.read(event)
        assertEquals(listOf("https://example.org/doc/123", "https://example.org/file.pdf"),
            result.links.map { it.toString() })
        assertEquals(imageId, result.imageId)
        assertNull(EventDocuments.webUri("https://example.org@untrusted.example/file.pdf"))
    }

    @Test fun readsMultipleCalDavAttachmentsWithoutPuttingUrlsInEventNotes() {
        val ics = """
            BEGIN:VCALENDAR
            VERSION:2.0
            PRODID:-//Example//EN
            BEGIN:VEVENT
            UID:example-event
            DTSTAMP:20261220T150000Z
            DTSTART;VALUE=DATE:20261221
            DTEND;VALUE=DATE:20261222
            SUMMARY:Fixture calendar event
            DESCRIPTION:Keep the notes as-is
            ATTACH;FMTTYPE=application/pdf:https://example.org/schedule.pdf
            ATTACH:https://example.org/handout
            END:VEVENT
            END:VCALENDAR
        """.trimIndent().replace("\n", "\r\n") + "\r\n"
        val source = CalendarSource("dav-demo", "Demo", 0, provider = CalendarProviderKind.CALDAV)
        val event = IcsEventParser.parse(ics.toByteArray(), source).events.single()
        assertEquals("Keep the notes as-is", event.description)
        assertEquals(listOf("https://example.org/schedule.pdf", "https://example.org/handout"), event.documentUrls)
    }
}
