package io.github.tardosakan.jobfinder.ui.feed

import io.github.tardosakan.jobfinder.model.Swipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SwipingTest {
    // A 1000 px card: the threshold is 300 px either way.
    private val width = 1000f

    @Test
    fun releaseInPlaceSpringsBack() {
        assertNull(swipeOnRelease(0f, width))
    }

    @Test
    fun releaseJustUnderThresholdSpringsBack() {
        assertNull(swipeOnRelease(299f, width))
        assertNull(swipeOnRelease(-299f, width))
    }

    @Test
    fun releaseExactlyAtThresholdSpringsBack() {
        assertNull(swipeOnRelease(300f, width))
        assertNull(swipeOnRelease(-300f, width))
    }

    @Test
    fun releasePastThresholdRightLikes() {
        assertEquals(Swipe.LIKE, swipeOnRelease(301f, width))
    }

    @Test
    fun releasePastThresholdLeftPasses() {
        assertEquals(Swipe.PASS, swipeOnRelease(-301f, width))
    }

    @Test
    fun cardOfNoWidthNeverDecides() {
        assertNull(swipeOnRelease(0f, 0f))
    }

    @Test
    fun tiltFollowsTheOffset() {
        assertEquals(0f, tiltFor(0f), 0.001f)
        assertEquals(2f, tiltFor(40f), 0.001f)
        assertEquals(-2f, tiltFor(-40f), 0.001f)
    }

    @Test
    fun tiltStopsAtMax() {
        assertEquals(3f, tiltFor(200f), 0.001f)
        assertEquals(-3f, tiltFor(-200f), 0.001f)
    }

    @Test
    fun intentShowsFrom40dp() {
        assertNull(intentFor(39f))
        assertEquals(Swipe.LIKE, intentFor(40f))
        assertEquals(Swipe.PASS, intentFor(-40f))
    }

    @Test
    fun inPlaceIsNoProgress() {
        assertEquals(0f, nextCardProgress(0f, width), 0.001f)
    }

    @Test
    fun halfwayToTheLine() {
        assertEquals(0.5f, nextCardProgress(150f, width), 0.001f)
        assertEquals(0.5f, nextCardProgress(-150f, width), 0.001f)
    }

    @Test
    fun pastTheLineIsFullSize() {
        assertEquals(1f, nextCardProgress(600f, width), 0.001f)
    }

    @Test
    fun noWidthYetIsNoProgress() {
        assertEquals(0f, nextCardProgress(100f, 0f), 0.001f)
    }
}
