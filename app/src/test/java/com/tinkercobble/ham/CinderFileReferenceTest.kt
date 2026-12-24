package com.tinkercobble.ham

import com.tinkercobble.ham.data.CinderFileReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CinderFileReferenceTest {
    private val link = "cinderfile://paper/5a4795c3-b129-4e96-82d8-7d2834ccff20"

    @Test fun paperDraftKeepsInclusiveDateRangeAndOpaqueReference() {
        val draft = CinderFileReference.draft("Sample schedule", "2027-01-04", "2027-01-29", link)
        assertNotNull(draft)
        assertEquals(LocalDate.of(2027, 1, 30), draft?.endExclusive)
        assertEquals(link, CinderFileReference.read(draft!!.description).toString())
    }

    @Test fun invalidLinkAndDatesAreRejected() {
        assertNull(CinderFileReference.draft("Sample", "2027-01-04", "2027-01-03", link))
        assertNull(CinderFileReference.draft("Sample", "2027-01-04", "2027-01-04", "$link?other=value"))
        assertNull(CinderFileReference.read("CinderFile paper: https://example.test/paper"))
    }
}
