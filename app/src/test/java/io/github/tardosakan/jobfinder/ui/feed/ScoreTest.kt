package io.github.tardosakan.jobfinder.ui.feed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ScoreTest {
    @Test
    fun positiveGetsAPlus() {
        assertEquals("+7", signed(7))
    }

    @Test
    fun zeroHasNoSign() {
        assertEquals("0", signed(0))
    }

    @Test
    fun negativeGetsARealMinus() {
        assertEquals("−4", signed(-4))
        assertNotEquals("-4", signed(-4)) // a hyphen, not U+2212
    }

    @Test
    fun smallestIntDoesNotOverflow() {
        // -Int.MIN_VALUE is Int.MIN_VALUE again (as in C#): don't build the text from -score.
        assertEquals("−2147483648", signed(Int.MIN_VALUE))
    }

    @Test
    fun signOfEachRange() {
        assertEquals(ScoreSign.UP, signOf(3))
        assertEquals(ScoreSign.ZERO, signOf(0))
        assertEquals(ScoreSign.DOWN, signOf(-1))
    }
}
