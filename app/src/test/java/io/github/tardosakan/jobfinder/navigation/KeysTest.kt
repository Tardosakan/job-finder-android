package io.github.tardosakan.jobfinder.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

class KeysTest {
    @Test
    fun openJobPutsTheJobOnTop() {
        val backStack = mutableListOf<NavKey>(FeedKey)
        backStack.openJob(7)
        assertEquals(listOf(FeedKey, JobKey(7)), backStack)
    }

    @Test
    fun aSecondTapDoesNotOpenASecondJob() {
        val backStack = mutableListOf<NavKey>(FeedKey, JobKey(7))
        backStack.openJob(8)
        assertEquals(listOf(FeedKey, JobKey(7)), backStack)
    }

    @Test
    fun closeJobGoesBackToTheFeed() {
        val backStack = mutableListOf<NavKey>(FeedKey, JobKey(7))
        backStack.closeJob(JobKey(7))
        assertEquals(listOf(FeedKey), backStack)
    }

    @Test
    fun aSecondTapOnBackLeavesTheFeed() {
        // The detail's arrow still takes taps while the screen slides away.
        val backStack = mutableListOf<NavKey>(FeedKey)
        backStack.closeJob(JobKey(7))
        assertEquals(listOf(FeedKey), backStack)
    }

    @Test
    fun closeJobSaysWhetherItClosed() {
        // A fast second tap on "Interested" must not decide the job twice.
        val backStack = mutableListOf<NavKey>(FeedKey, JobKey(7))
        assertEquals(true, backStack.closeJob(JobKey(7)))
        assertEquals(false, backStack.closeJob(JobKey(7)))
    }

    @Test
    fun openSavedPutsSavedOnTheFeed() {
        val backStack = mutableListOf<NavKey>(FeedKey)
        backStack.openSaved()
        assertEquals(listOf(FeedKey, SavedKey), backStack)
    }

    @Test
    fun openingSavedAgainStacksNothing() {
        // Else Back would need two taps to reach the Feed.
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey)
        backStack.openSaved()
        assertEquals(listOf(FeedKey, SavedKey), backStack)
    }

    @Test
    fun closeSavedGoesBackToTheFeedOnce() {
        // A second tap on Back while Saved slides away must not remove the Feed.
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey)
        backStack.closeSaved()
        backStack.closeSaved()
        assertEquals(listOf(FeedKey), backStack)
    }

    @Test
    fun openSavedFromADetailLeavesTheDetail() {
        val backStack = mutableListOf<NavKey>(FeedKey, JobKey(7))
        backStack.openSaved()
        assertEquals(listOf(FeedKey, SavedKey), backStack)
    }
}
