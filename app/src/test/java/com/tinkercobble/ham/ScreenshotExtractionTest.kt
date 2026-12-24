package com.tinkercobble.ham

import com.tinkercobble.ham.data.ScreenshotExtraction
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ScreenshotExtractionTest {
    @Test fun clearEventAndAddress() {
        val result = ScreenshotExtraction.parse("Community Fair\nTuesday, November 10, 2026\n7–9 PM\n123 Fictional Street, Exampletown, NY 00000")
        assertEquals("Community Fair", result.title)
        assertEquals(listOf(LocalDate.of(2026, 11, 10)), result.dates)
        assertEquals(LocalTime.of(19, 0), result.start)
        assertEquals(LocalTime.of(21, 0), result.end)
        assertTrue(result.address.contains("123 Fictional Street"))
    }

    @Test fun venueWithoutStreetIsUnverified() {
        val result = ScreenshotExtraction.parse("Book Fair\nExample School\n11/10/26")
        assertEquals("Example School", result.venue)
        assertEquals("", result.address)
        assertFalse(result.warnings.any { it.contains("unverified") })
    }

    @Test fun addressAcrossTwoLinesKeepsCityStateAndZip() {
        val result = ScreenshotExtraction.parse("Community Fair\nNovember 10, 2026\n123 Fictional Street\nExampletown, NY 00000")
        assertEquals("123 Fictional Street, Exampletown, NY 00000", result.address)
    }

    @Test fun squareAddressAndGeocoderVenueDoNotDuplicateLocation() {
        val result = ScreenshotExtraction.parse("Open House\nOctober 24, 2026\nBuffalo City Hall\n65 Niagara Square\nBuffalo, NY 14202")
        assertEquals("65 Niagara Square, Buffalo, NY 14202", result.address)
        assertEquals("Buffalo City Hall, 65 Niagara Square, Buffalo, NY 14202",
            ScreenshotExtraction.eventLocation(result.venue, result.address))
        assertEquals("Buffalo City Hall, 65, Niagara Square, Buffalo, New York",
            ScreenshotExtraction.eventLocation("Buffalo City Hall", "Buffalo City Hall, 65, Niagara Square, Buffalo, New York"))
    }

    @Test fun severalAddressesAndDatesRequireReview() {
        val result = ScreenshotExtraction.parse("Open House\n11/10/26\n11/11/26\n123 Fictional Road\n456 Imaginary Avenue")
        assertEquals(2, result.dates.size)
        assertTrue(result.warnings.any { it.contains("Several addresses") })
    }

    @Test fun missingYearAndEndNeverInvented() {
        val result = ScreenshotExtraction.parse("Open House\nTuesday, November 10\n7 PM")
        assertTrue(result.dates.isEmpty())
        assertNull(result.end)
        assertTrue(result.warnings.any { it.contains("no year") })
    }

    @Test fun sentenceAboutSchoolIsNotVenueAndSingleTimeHasNoExtractedEnd() {
        val result = ScreenshotExtraction.parse("Safety Patrol Meeting\nNovember 4, 2026\nOctober 2, 2026\n3:30 PM\nA good School Safety Patrol is always on the job! Make")
        assertEquals("", result.venue)
        assertEquals(LocalTime.of(15, 30), result.start)
        assertNull(result.end)
        assertEquals(2, result.dates.size)
        assertTrue(result.description.contains("always on the job"))
    }
    @Test fun receiptUsesExplicitExpirationRatherThanPurchaseTime() {
        val result = ScreenshotExtraction.parse("Parking expires\n12 : 45 P. M.\nTransaction details\nTime: 10:45 AM\n12/01/26")
        assertEquals(LocalTime.of(12, 45), result.start)
        assertNull(result.end)
        assertTrue(result.warnings.any { it.contains("Expiration") })
    }

    @Test fun unrelatedTimesAreNotInventedAsAnEventRange() {
        val result = ScreenshotExtraction.parse("Receipt\nPurchased 10:45 AM\nPrinted 11:15 AM")
        assertNull(result.start)
        assertNull(result.end)
        assertTrue(result.warnings.any { it.contains("Several times") })
    }

    @Test fun correctedFieldsClearMissingValueWarnings() {
        val warnings = ScreenshotExtraction.parse("Example event").warnings
        assertTrue(ScreenshotExtraction.reviewWarnings(warnings, "", "", false).isNotEmpty())
        assertTrue(ScreenshotExtraction.reviewWarnings(warnings, "2026-12-01", "3:27 PM", false).isEmpty())
        assertTrue(ScreenshotExtraction.reviewWarnings(warnings, "2026-12-01", "", true).isEmpty())
    }

    @Test fun tallTicketPrioritizesTheEventOverTheHeaderAndSeats() {
        val suggestion = ScreenshotExtraction.parse("""
            Box Office
            You accepted 2 tickets. Show More
            — Harbor Owls vs. North City Foxes
            Fri • Feb. 12, 2027 • 07:00 PM
            © Lakeville, PA — Riverside Center
            Get Your Tickets Ready
            Sec B, Seat 2
        """.trimIndent())
        assertEquals("Harbor Owls vs. North City Foxes", suggestion.title)
        assertEquals(listOf(LocalDate.of(2027, 2, 12)), suggestion.dates)
        assertEquals(LocalTime.of(19, 0), suggestion.start)
        assertNull(suggestion.end)
        assertEquals("Riverside Center", suggestion.venue)
        assertEquals("Lakeville, PA", suggestion.address)
        assertTrue(suggestion.warnings.isEmpty())
    }

    @Test fun abbreviatedDatesAcceptPrintedVariantsAndRejectImpossibleDates() {
        val result = ScreenshotExtraction.parse("Community day\nSept 3rd, 2028\nFeb. 30, 2029\n7 : O5 p. m.")
        assertEquals(listOf(LocalDate.of(2028, 9, 3)), result.dates)
        assertEquals(LocalTime.of(19, 5), result.start)
        assertEquals(listOf("Honors night", "Community Theatre"), ScreenshotExtraction.titleChoices(
            "Community Theatre\nHonors night\nApr 3, 2027\n8 PM\nView Seat Map"))
        assertTrue(ScreenshotExtraction.parse("Workshop\nApr 18").dates.isEmpty())
    }

    @Test fun dividerRemovalPreservesTextStrokesAndDarkArtwork() {
        val data = ByteArray(100 * 20) { 255.toByte() }
        for (y in 0..5) for (x in 0..99) data[y * 100 + x] = 0
        for (y in 9..10) for (x in 0..99) data[y * 100 + x] = 0
        for (y in 7..13) data[y * 100 + 25] = 0
        com.tinkercobble.ham.data.ScreenshotOcr.repairRules(data, 100, 20)
        assertEquals(255, data[909].toInt() and 255)
        assertEquals(0, data[925].toInt())
        assertEquals(0, data[405].toInt())
        assertEquals(1, com.tinkercobble.ham.data.ScreenshotOcr.sampleSize(1040, 2900, 7_000_000, 5400))
        assertEquals(8, com.tinkercobble.ham.data.ScreenshotOcr.sampleSize(12000, 12000, 7_000_000, 5400))
    }
}
