package com.tinkercobble.ham

import com.tinkercobble.ham.data.DavTaskPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.UUID

class DavTaskPayloadTest {
    private val id = UUID.fromString("00000000-0000-4000-8000-000000000123")
    private val now = Instant.parse("2026-01-02T03:04:05Z")

    @Test
    fun roundTripTaskTitleNotesAndCompletion() {
        val notes = "First line: commas, semicolons; and backslashes \\."
        val original = DavTaskPayload.create(id, "Sample, task", notes + "\n" + "é".repeat(80), now)
        val read = DavTaskPayload.read(original)
        assertEquals(id.toString(), read.uid)
        assertEquals("Sample, task", read.title)
        assertEquals(notes + "\n" + "é".repeat(80), read.notes)
        assertFalse(read.completed)
        val complete = DavTaskPayload.update(original, read, "Revised", read.notes, true, now)
        val saved = DavTaskPayload.read(complete)
        assertTrue(saved.completed)
        assertEquals(read.uid, saved.uid)
        assertEquals("Revised", saved.title)
        val reopened = DavTaskPayload.update(complete, saved, saved.title, "", false, now)
        assertFalse(DavTaskPayload.read(reopened).completed)
        assertEquals("", DavTaskPayload.read(reopened).notes)
        assertFalse(reopened.toString(Charsets.UTF_8).contains("\r\nCOMPLETED:"))
    }

    @Test
    fun keepsServerPropertiesAndRejectsRecurrenceEdits() {
        val original = DavTaskPayload.create(id, "Sample", "", now).toString(Charsets.UTF_8)
        val extended = original.replace("END:VTODO", "DUE;VALUE=DATE:20260104\r\nPRIORITY:5\r\nEND:VTODO")
        val read = DavTaskPayload.read(extended.toByteArray())
        val updated = DavTaskPayload.update(extended.toByteArray(), read, read.title, "", true, now)
            .toString(Charsets.UTF_8)
        assertTrue(updated.contains("DUE;VALUE=DATE:20260104"))
        assertTrue(updated.contains("PRIORITY:5"))
        val recurring = extended.replace("END:VTODO", "RRULE:FREQ=DAILY\r\nEND:VTODO").toByteArray()
        assertFalse(DavTaskPayload.read(recurring).editable)
    }
}
