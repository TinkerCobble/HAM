package com.tinkercobble.ham.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FlyerEventsTest {
    private val today = LocalDate.of(2025, 3, 1)

    private fun words(text: String, left: Int, top: Int, height: Int = 14): List<FlyerWord> {
        var x = left
        return text.split(" ").map { word ->
            val width = word.length * 8
            FlyerWord(word, x, top, x + width, top + height).also { x += width + 5 }
        }
    }

    @Test fun pairsStackedDatesWithTheTitleAndWrappingNotesInAnotherColumn() {
        val input = words("Workshop series", 5, 5, 24) +
            words("Monday", 15, 60) + words("March", 12, 76) + words("3", 32, 94, 27) +
            words("Paper Lab:", 180, 69, 20) + words("Bring a folder", 180, 93) +
            words("and scissors.", 180, 109) +
            words("Wednesday", 10, 145) + words("March", 22, 163) + words("5", 32, 180, 27) +
            words("Color Lab:", 180, 153, 20) + words("Bring a brush.", 180, 181) +
            words("example.invalid", 178, 238)

        val found = FlyerEvents.parse(input.reversed(), today)
        assertEquals(listOf(
            FlyerEvent(LocalDate.of(2025, 3, 3), "Paper Lab", "Bring a folder and scissors.", true, false),
            FlyerEvent(LocalDate.of(2025, 3, 5), "Color Lab", "Bring a brush.", true, false),
        ), found)
    }

    @Test fun inlineDatesCarryAnExplicitYearAndDoNotSplitNotesOnDateMentions() {
        val input = words("March 3 2027 Paper Lab: Bring folders", 10, 70) +
            words("Supplies from March 2 can be reused.", 10, 86) +
            words("3/4/2027 Color Lab: Paint day", 10, 120)
        val found = FlyerEvents.parse(input, today)
        assertEquals(listOf("Paper Lab", "Color Lab"), found.map { it.title })
        assertEquals(listOf(LocalDate.of(2027, 3, 3), LocalDate.of(2027, 3, 4)), found.map { it.date })
        assertEquals("Bring folders Supplies from March 2 can be reused.", found.first().notes)
        assertFalse(found.any { it.inferredYear })
    }

    @Test fun flagsMismatchedWeekdayAndUsesTheNearestYearAcrossNewYear() {
        val input = words("Tuesday January 2 Planning day", 10, 90)
        val found = FlyerEvents.parse(input, LocalDate.of(2026, 12, 29)).single()
        assertEquals(LocalDate.of(2027, 1, 2), found.date)
        assertTrue(found.inferredYear)
        assertTrue(found.weekdayMismatch)
    }

    @Test fun doesNotInventRowsFromATimestampOrDateWithoutAnEvent() {
        val input = words("9:07", 8, 8) + words("February 30", 10, 75) + words("March 3", 10, 120)
        assertTrue(FlyerEvents.parse(input, today).isEmpty())
    }
}
