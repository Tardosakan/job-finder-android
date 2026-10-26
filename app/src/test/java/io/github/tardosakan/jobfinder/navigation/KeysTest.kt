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
}
