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
    fun openApplySitsOnSaved() {
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey)
        backStack.openApply(11, "Rendszergazda")
        assertEquals(listOf(FeedKey, SavedKey, ApplyKey(11, "Rendszergazda")), backStack)
    }

    @Test
    fun aSecondApplyTapOpensNoSecond() {
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey)
        backStack.openApply(11)
        backStack.openApply(12)
        assertEquals(listOf(FeedKey, SavedKey, ApplyKey(11)), backStack)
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
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey, CheckCvKey(4))
        backStack.openFeed()
        assertEquals(listOf(FeedKey), backStack)
    }

    @Test
    fun theMorningTapGoesToTheFeedAndReloadsIt() {
        // The app may have stayed in memory overnight: yesterday's cards must not stay.
        val backStack = mutableListOf<NavKey>(FeedKey, SettingsKey)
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
    fun filtersFromTheMenuGoesBackToTheFeed() {
        // Me is a side menu over the Feed (2026-11-19, as Telegram): it closes as Filters
        // opens, so Back from Filters is the Feed.
        val backStack = mutableListOf<NavKey>(FeedKey)
        backStack.openFilters()
        assertEquals(listOf(FeedKey, FiltersKey), backStack)
        backStack.close(FiltersKey)
        assertEquals(listOf(FeedKey), backStack)
    }

    @Test
    fun openingFiltersAgainStacksNothing() {
        val backStack = mutableListOf<NavKey>(FeedKey, FiltersKey)
        backStack.openFilters()
        assertEquals(listOf(FeedKey, FiltersKey), backStack)
    }

    @Test
    fun closeLeavesAKeyThatIsNotOnTop() {
        // Saved under Add: a late tap on Saved's Back must not pop Add.
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey, AddJobKey)
        assertEquals(false, backStack.close(SavedKey))
        assertEquals(listOf(FeedKey, SavedKey, AddJobKey), backStack)
    }

    @Test
    fun openFromMeStacksOnTheFeed() {
        val backStack = mutableListOf<NavKey>(FeedKey, SavedKey)
        backStack.openFromMe(MasterCvKey)
        assertEquals(listOf(FeedKey, MasterCvKey), backStack)

        backStack.openFromMe(MasterCvKey) // a second tap adds nothing
        assertEquals(listOf(FeedKey, MasterCvKey), backStack)
    }

    @Test
    fun backFromSettingsIsTheFeed() {
        val backStack = mutableListOf<NavKey>(FeedKey)
        backStack.openFromMe(SettingsKey)
        assertEquals(listOf(FeedKey, SettingsKey), backStack)

        backStack.close(SettingsKey)
        assertEquals(listOf(FeedKey), backStack)
    }

    @Test
    fun openCheckCvStacksOverSaved() {
        val backStack = mutableListOf<NavKey>(FeedKey, SettingsKey)
        backStack.openCheckCv(4)
        assertEquals(listOf(FeedKey, SavedKey, CheckCvKey(4)), backStack)

        backStack.openCheckCv(4) // a second tap adds nothing
        assertEquals(listOf(FeedKey, SavedKey, CheckCvKey(4)), backStack)
    }
}
