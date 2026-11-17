package io.github.tardosakan.jobfinder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GreetingTest {
    @Test
    fun morningWithName() {
        assertEquals("Good morning, Anna", greeting("Anna", 9))
    }

    @Test
    fun morningStartsAtFiveAndEndsAtEleven() {
        assertEquals("Good morning, Anna", greeting("Anna", 5))
        assertEquals("Good morning, Anna", greeting("Anna", 11))
    }

    @Test
    fun afternoonFromTwelveToSeventeen() {
        assertEquals("Good afternoon, Anna", greeting("Anna", 12))
        assertEquals("Good afternoon, Anna", greeting("Anna", 17))
    }

    @Test
    fun eveningFromEighteenThroughTheNight() {
        assertEquals("Good evening, Anna", greeting("Anna", 18))
        assertEquals("Good evening, Anna", greeting("Anna", 23))
        assertEquals("Good evening, Anna", greeting("Anna", 4))
    }

    @Test
    fun missingOrBlankNameLeavesTheNameOut() {
        assertEquals("Good morning", greeting(null, 9))
        assertEquals("Good morning", greeting("", 9))
        assertEquals("Good morning", greeting("   ", 9))
    }

    @Test
    fun nameIsTrimmed() {
        assertEquals("Good morning, Anna", greeting("  Anna ", 9))
    }

    @Test
    fun hourOutsideTheDayIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { greeting("Anna", -1) }
        assertThrows(IllegalArgumentException::class.java) { greeting("Anna", 24) }
    }

    @Test
    fun dayPartFollowsTheHours() {
        assertEquals(DayPart.MORNING, dayPart(5))
        assertEquals(DayPart.MORNING, dayPart(11))
        assertEquals(DayPart.AFTERNOON, dayPart(12))
        assertEquals(DayPart.AFTERNOON, dayPart(17))
        assertEquals(DayPart.EVENING, dayPart(18))
        assertEquals(DayPart.EVENING, dayPart(4))
    }
}
