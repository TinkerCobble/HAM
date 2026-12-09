package com.tinkercobble.ham

import com.tinkercobble.ham.data.EventImageAttachment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EventImageAttachmentTest {
    private val id = "11111111-1111-4111-8111-111111111111"

    @Test fun readsLegacyMarkerAndPreservesItWhenUpdatingNotes() {
        val old = "Legacy notes\r\n\r\nHAM image: ham-attachment://$id\r\nOpen in HAM on a connected device."
        val attachment = EventImageAttachment.read(old)
        assertEquals("Legacy notes", attachment.notes)
        assertEquals(id, attachment.id)
        assertEquals(EventImageAttachment("New notes", id),
            EventImageAttachment.read(attachment.withNotes("New notes")))
    }

    @Test fun ignoresAReferenceMentionedInOrdinaryNotes() {
        val note = "Example only: ham-attachment://$id"
        assertEquals(note, EventImageAttachment.read(note).notes)
        assertNull(EventImageAttachment.read(note).id)
    }
}
