package io.github.tardosakan.jobfinder.ui.feed

import io.github.tardosakan.jobfinder.model.Job
import org.junit.Assert.assertEquals
import org.junit.Test

class FeedUiStateTest {
    private val jobs =
        listOf(
            Job(12, "Rendszergazda", "Minta Kft. · Budapest · Hybrid", 3, "650 000 Ft gross"),
            Job(7, "Éjszakai operátor", "", -4, null)
        )
    private val loadFailed = FeedUiState.Error(Problem.LoadFailed)

    @Test
    fun startingFromLoadingIsLoading() {
        assertEquals(FeedUiState.Loading, startedState(FeedUiState.Loading))
    }

    @Test
    fun startingFromAnErrorIsLoading() {
        assertEquals(FeedUiState.Loading, startedState(loadFailed))
    }

    @Test
    fun startingFromReadyKeepsTheJobs() {
        assertEquals(
            FeedUiState.Ready(jobs, refreshing = true),
            startedState(FeedUiState.Ready(jobs, refreshFailed = true))
        )
    }

    @Test
    fun aFailedFirstLoadIsAnError() {
        assertEquals(loadFailed, failedState(FeedUiState.Loading))
    }

    @Test
    fun failingAgainStaysAnError() {
        assertEquals(loadFailed, failedState(loadFailed))
    }

    @Test
    fun aFailedRefreshKeepsTheJobs() {
        assertEquals(
            FeedUiState.Ready(jobs, refreshFailed = true),
            failedState(FeedUiState.Ready(jobs, refreshing = true))
        )
    }

    @Test
    fun onlyAReadyFeedCanDecide() {
        // After Android restarts the app on a job's detail, the Feed may still be loading.
        assertEquals(true, FeedUiState.Ready(jobs).canDecide())
        assertEquals(false, FeedUiState.Loading.canDecide())
        assertEquals(false, loadFailed.canDecide())
    }
}
