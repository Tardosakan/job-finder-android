package io.github.tardosakan.jobfinder.ui.feed

import org.junit.Assert.assertEquals
import org.junit.Test

class FittingTest {
    @Test
    fun noItemsIsZero() {
        assertEquals(0, wholeItemsThatFit(emptyList(), gap = 4, available = 100))
    }

    @Test
    fun allFitWithRoomToSpare() {
        assertEquals(3, wholeItemsThatFit(listOf(10, 10, 10), gap = 4, available = 100))
    }

    @Test
    fun exactlyFits() {
        // 10 + 4 + 10 = 24: the gap only between the two.
        assertEquals(2, wholeItemsThatFit(listOf(10, 10), gap = 4, available = 24))
    }

    @Test
    fun onePixelShortDropsTheLast() {
        assertEquals(1, wholeItemsThatFit(listOf(10, 10), gap = 4, available = 23))
    }

    @Test
    fun aTooTallFirstStopsTheCount() {
        // The small one after it doesn't count: tasks keep their order.
        assertEquals(0, wholeItemsThatFit(listOf(50, 5), gap = 4, available = 20))
    }

    @Test
    fun noRoomIsZero() {
        assertEquals(0, wholeItemsThatFit(listOf(10), gap = 4, available = 0))
    }
}
