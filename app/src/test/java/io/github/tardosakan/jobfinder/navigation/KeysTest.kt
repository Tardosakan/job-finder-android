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
    fun openJobFromSaved() {
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey)
        backStack.openJob(7, fromSaved = true)
        assertEquals(listOf(FeedKey, SavedKey, JobKey(7, fromSaved = true)), backStack)
    }

    @Test
    fun openAddJobSitsOnSaved() {
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey)
        backStack.openAddJob()
        assertEquals(listOf(FeedKey, SavedKey, AddJobKey), backStack)
    }

    @Test
    fun openAddJobTwiceAddsOne() {
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey)
        backStack.openAddJob()
        backStack.openAddJob()
        assertEquals(listOf(FeedKey, SavedKey, AddJobKey), backStack)
    }

    @Test
    fun aSecondTapDoesNotOpenASecondJob() {
        val backStack = mutableListOf<NavKey>(FeedKey, JobKey(7))
        backStack.openJob(8)
        assertEquals(listOf(FeedKey, JobKey(7)), backStack)
    }

    @Test
    fun closeGoesBackToTheFeed() {
        val backStack = mutableListOf<NavKey>(FeedKey, JobKey(7))
        backStack.close(JobKey(7))
        assertEquals(listOf(FeedKey), backStack)
    }

    @Test
    fun aSecondTapOnBackLeavesTheFeed() {
        // The detail's arrow still takes taps while the screen slides away.
        val backStack = mutableListOf<NavKey>(FeedKey)
        backStack.close(JobKey(7))
        assertEquals(listOf(FeedKey), backStack)
    }

    @Test
    fun closeSaysWhetherItClosed() {
        // A fast second tap on "Interested" must not decide the job twice.
        val backStack = mutableListOf<NavKey>(FeedKey, JobKey(7))
        assertEquals(true, backStack.close(JobKey(7)))
        assertEquals(false, backStack.close(JobKey(7)))
    }

    @Test
    fun openFeedLeavesOnlyTheFeed() {
        // The morning notification's tap, from wherever the app was left.
        val backStack = mutableListOf<NavKey>(FeedKey, MeKey, MasterCvKey)
        backStack.openFeed()
        assertEquals(listOf(FeedKey), backStack)
    }

    @Test
    fun theMorningTapGoesToTheFeedAndReloadsIt() {
        // The app may have stayed in memory overnight: yesterday's cards must not stay.
        val backStack = mutableListOf<NavKey>(FeedKey, MeKey)
        var reloads = 0
        assertEquals(true, backStack.openFromNotification(FeedKey) { reloads++ })
        assertEquals(listOf(FeedKey), backStack)
        assertEquals(1, reloads)
    }

    @Test
    fun otherTapsDontReloadTheFeed() {
        val backStack = mutableListOf<NavKey>(FeedKey)
        var reloads = 0
        assertEquals(true, backStack.openFromNotification(SavedKey) { reloads++ })
        assertEquals(listOf(FeedKey, SavedKey), backStack)
        assertEquals(false, backStack.openFromNotification(null) { reloads++ })
        assertEquals(0, reloads)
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
    fun closingSavedGoesBackToTheFeedOnce() {
        // A second tap on Back while Saved slides away must not remove the Feed.
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey)
        backStack.close(SavedKey)
        backStack.close(SavedKey)
        assertEquals(listOf(FeedKey), backStack)
    }

    @Test
    fun openSavedFromADetailLeavesTheDetail() {
        val backStack = mutableListOf<NavKey>(FeedKey, JobKey(7))
        backStack.openSaved()
        assertEquals(listOf(FeedKey, SavedKey), backStack)
    }

    @Test
    fun openMeFromSavedGoesOnTheFeed() {
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey)
        backStack.openMe()
        assertEquals(listOf(FeedKey, MeKey), backStack)
    }

    @Test
    fun openingMeAgainStacksNothing() {
        val backStack = mutableListOf<NavKey>(FeedKey, MeKey)
        backStack.openMe()
        assertEquals(listOf(FeedKey, MeKey), backStack)
    }

    @Test
    fun filtersFromMeGoesBackToMe() {
        val backStack = mutableListOf<NavKey>(FeedKey, MeKey)
        backStack.openFilters()
        assertEquals(listOf(FeedKey, MeKey, FiltersKey), backStack)
        backStack.close(FiltersKey)
        assertEquals(listOf(FeedKey, MeKey), backStack)
    }

    @Test
    fun openingFiltersAgainStacksNothing() {
        val backStack = mutableListOf<NavKey>(FeedKey, FiltersKey)
        backStack.openFilters()
        assertEquals(listOf(FeedKey, FiltersKey), backStack)
    }

    @Test
    fun closeLeavesAKeyThatIsNotOnTop() {
        // Me under Filters: a late tap on Me's Back must not pop Filters.
        val backStack = mutableListOf<NavKey>(FeedKey, MeKey, FiltersKey)
        assertEquals(false, backStack.close(MeKey))
        assertEquals(listOf(FeedKey, MeKey, FiltersKey), backStack)
    }

    @Test
    fun openOnMeStacksOverMe() {
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey)
        backStack.openOnMe(MasterCvKey)
        assertEquals(listOf(FeedKey, MeKey, MasterCvKey), backStack)

        backStack.openOnMe(MasterCvKey) // a second tap adds nothing
        assertEquals(listOf(FeedKey, MeKey, MasterCvKey), backStack)
    }

    @Test
    fun backFromMasterCvIsMe() {
        val backStack = mutableListOf<NavKey>(FeedKey, MeKey)
        backStack.openOnMe(PhotoKey)
        backStack.close(PhotoKey)
        assertEquals(listOf(FeedKey, MeKey), backStack)
    }

    @Test
    fun notificationsOpensOnMeAndBackIsMe() {
        val backStack = mutableListOf<NavKey>(FeedKey)
        backStack.openOnMe(NotificationsKey)
        assertEquals(listOf(FeedKey, MeKey, NotificationsKey), backStack)

        backStack.close(NotificationsKey)
        assertEquals(listOf(FeedKey, MeKey), backStack)
    }

    @Test
    fun openCheckCvStacksOverSaved() {
        val backStack = mutableListOf<NavKey>(FeedKey, MeKey)
        backStack.openCheckCv(4)
        assertEquals(listOf(FeedKey, SavedKey, CheckCvKey(4)), backStack)

        backStack.openCheckCv(4) // a second tap adds nothing
        assertEquals(listOf(FeedKey, SavedKey, CheckCvKey(4)), backStack)
    }
}
