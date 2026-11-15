package io.github.tardosakan.jobfinder.ui.feed

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.FeedDto
import io.github.tardosakan.jobfinder.data.network.FeedRowDto
import io.github.tardosakan.jobfinder.model.Job
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle: still marked experimental
class FeedViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val oldJobs = listOf(Job(12, "Rendszergazda", "Minta Kft. · Budapest", 3, null))
    private val newJobs = listOf(Job(7, "Éjszakai operátor", "", -4, "650 000 Ft gross"))
    private val api = FakeFeedApi(feedOf(oldJobs))
    private val errors = mutableListOf<Exception>()
    private val messages = mutableListOf<String>()

    private fun viewModel() = FeedViewModel(FeedRepository(api)) { message, e ->
        messages += message
        errors += e
    }

    @Test
    fun startsLoadingThenShowsTheJobs() = runTest(rule.dispatcher) {
        val viewModel = viewModel()
        assertEquals(FeedUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(FeedUiState.Ready(oldJobs), viewModel.uiState.value)
    }

    @Test
    fun keepsHiddenAndTheRun() = runTest(rule.dispatcher) {
        api.feed = feedOf(emptyList()).copy(runInProgress = true, hidden = 2)
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(
            FeedUiState.Ready(emptyList(), hidden = 2, runInProgress = true),
            viewModel.uiState.value
        )
    }

    @Test
    fun noServerIsAnErrorAndLoadsNothing() = runTest(rule.dispatcher) {
        val viewModel = FeedViewModel(null)
        advanceUntilIdle()
        assertEquals(FeedUiState.Error(Problem.NoServer), viewModel.uiState.value)
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(FeedUiState.Error(Problem.NoServer), viewModel.uiState.value)
    }

    @Test
    fun aFailedFirstLoadIsAnError() = runTest(rule.dispatcher) {
        val failures =
            listOf(
                IOException("no route to host"),
                HttpException(Response.error<FeedDto>(500, "".toResponseBody())),
                SerializationException("missing field title")
            )
        for (failure in failures) {
            api.error = failure
            val viewModel = viewModel()
            advanceUntilIdle()
            assertEquals(FeedUiState.Error(Problem.LoadFailed), viewModel.uiState.value)
        }
        assertEquals(failures, errors)
        assertEquals(failures.map { "Couldn't load or save the feed" }, messages)
    }

    @Test
    fun refreshKeepsTheJobsWhileLoading() = runTest(rule.dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()
        api.feed = feedOf(newJobs)
        viewModel.refresh()
        assertEquals(FeedUiState.Ready(oldJobs, refreshing = true), viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(FeedUiState.Ready(newJobs), viewModel.uiState.value)
    }

    @Test
    fun aQuietRefreshShowsNoSpinner() = runTest(rule.dispatcher) {
        // A new pay choice: only the salary text changes, so nothing spins.
        val viewModel = viewModel()
        advanceUntilIdle()
        api.feed = feedOf(newJobs)
        viewModel.refresh(quiet = true)
        assertEquals(FeedUiState.Ready(oldJobs), viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(FeedUiState.Ready(newJobs), viewModel.uiState.value)
    }

    @Test
    fun aQuietRefreshRestartsALoadThatIsRunning() = runTest(rule.dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()
        api.feedGate = CompletableDeferred()
        viewModel.refresh() // waits at the gate: it may have read the old pay choice
        runCurrent()
        api.feed = feedOf(newJobs)
        viewModel.refresh(quiet = true) // a new pay choice: must not be dropped
        api.feedGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(3, api.sorts.size) // the first load, the pull, the quiet one
        assertEquals(FeedUiState.Ready(newJobs), viewModel.uiState.value)
    }

    @Test
    fun aFailedQuietRefreshKeepsTheJobsAsTheyWere() = runTest(rule.dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()
        api.error = IOException("Tailscale off")
        viewModel.refresh(quiet = true)
        advanceUntilIdle()
        assertEquals(FeedUiState.Ready(oldJobs), viewModel.uiState.value)
    }

    @Test
    fun aFailedRefreshKeepsTheJobs() = runTest(rule.dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()
        api.error = IOException("Tailscale off")
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(FeedUiState.Ready(oldJobs, refreshFailed = true), viewModel.uiState.value)
    }

    @Test
    fun refreshAfterAnErrorTriesAgain() = runTest(rule.dispatcher) {
        api.error = IOException("Tailscale off")
        val viewModel = viewModel()
        advanceUntilIdle()
        api.error = null
        viewModel.refresh()
        assertEquals(FeedUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(FeedUiState.Ready(oldJobs), viewModel.uiState.value)
    }

    @Test
    fun refreshWhileLoadingIsIgnored() = runTest(rule.dispatcher) {
        val viewModel = viewModel() // the first load starts here
        viewModel.refresh()
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(1, api.sorts.size)
        assertEquals(FeedUiState.Ready(oldJobs), viewModel.uiState.value)
    }

    @Test
    fun aSortReloadsWithItAndKeepsTheRows() = runTest(rule.dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()
        api.feed = feedOf(newJobs)
        viewModel.setSort(FeedSort.SALARY)
        assertEquals(oldJobs, (viewModel.uiState.value as FeedUiState.Ready).jobs)
        advanceUntilIdle()
        assertEquals(FeedUiState.Ready(newJobs), viewModel.uiState.value)
        assertEquals(listOf("score", "salary"), api.sorts)
        viewModel.refresh() // a pull keeps the sort
        advanceUntilIdle()
        assertEquals(listOf("score", "salary", "salary"), api.sorts)
    }

    @Test
    fun theSameSortLoadsNothing() = runTest(rule.dispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.setSort(FeedSort.SCORE)
        advanceUntilIdle()
        assertEquals(listOf("score"), api.sorts)
    }

    @Test
    fun aSortDuringALoadStillLoadsIt() = runTest(rule.dispatcher) {
        val viewModel = viewModel() // the first load hasn't run yet
        viewModel.setSort(FeedSort.NEWEST)
        advanceUntilIdle()
        assertEquals("newest", api.sorts.last())
    }
}

/** A server answer holding [jobs] (the reverse of `toJob()`). */
internal fun feedOf(jobs: List<Job>) = FeedDto(
    jobs.map { FeedRowDto(it.id, it.title, it.meta, it.score, it.salary) },
    capped = false,
    runInProgress = false
)
