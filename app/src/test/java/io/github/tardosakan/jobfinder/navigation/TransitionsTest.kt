package io.github.tardosakan.jobfinder.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class TransitionsTest {
    @Test
    fun feedToSavedGrows() {
        assertEquals(Motion.GROW, motionFor(FeedKey, SavedKey))
    }

    @Test
    fun feedToMeGrows() {
        assertEquals(Motion.GROW, motionFor(FeedKey, MeKey))
    }

    @Test
    fun backToTheFeedGrows() {
        assertEquals(Motion.GROW, motionFor(SavedKey, FeedKey))
        assertEquals(Motion.GROW, motionFor(MeKey, FeedKey))
    }

    @Test
    fun growOnlyFromTheFeed() {
        // A notification opens Saved over a CV screen: the heart isn't on screen.
        assertEquals(Motion.SLIDE, motionFor(MasterCvKey, SavedKey))
    }

    @Test
    fun backFromAddJobSlides() {
        assertEquals(Motion.SLIDE, motionFor(AddJobKey, SavedKey))
    }

    @Test
    fun theDetailSlides() {
        assertEquals(Motion.SLIDE, motionFor(FeedKey, JobKey(1)))
    }

    @Test
    fun unknownSlides() {
        assertEquals(Motion.SLIDE, motionFor(null, SavedKey))
    }
}
