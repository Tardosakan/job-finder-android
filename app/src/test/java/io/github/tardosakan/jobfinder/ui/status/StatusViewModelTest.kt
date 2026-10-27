package io.github.tardosakan.jobfinder.ui.status

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.NextRunDto
import io.github.tardosakan.jobfinder.data.network.RunDto
import io.github.tardosakan.jobfinder.data.network.StatusDto
import io.github.tardosakan.jobfinder.model.NextRun
import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import io.github.tardosakan.jobfinder.model.Status
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** The shared run status: loaded at start and on refresh; a failure keeps what was there. */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle: still marked experimental
class StatusViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private fun dto(new: Int) =
        StatusDto(RunDto("ok", "Today 07:00", new), NextRunDto(today = false, time = "07:00"))

    private fun status(new: Int) =
        Status(RunStatus(RunLevel.OK, "Today 07:00", new), NextRun(today = false, time = "07:00"))

    private val api = FakeFeedApi(status = dto(new = 3))
    private val errors = mutableListOf<Exception>()

    private fun TestScope.loaded(): StatusViewModel {
        val viewModel = StatusViewModel(FeedRepository(api)) { _, e -> errors += e }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun nullUntilTheAnswerThenTheStatus() = runTest(rule.dispatcher) {
        val viewModel = StatusViewModel(FeedRepository(api))
        assertNull(viewModel.status.value)
        advanceUntilIdle()
        assertEquals(status(new = 3), viewModel.status.value)
    }

    @Test
    fun aRefreshTakesTheNewStatus() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.status = dto(new = 5)
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(status(new = 5), viewModel.status.value)
    }

    @Test
    fun aFailedRefreshKeepsTheLastStatus() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.statusError = IOException("Tailscale off")
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(status(new = 3), viewModel.status.value)
        assertEquals(1, errors.size)
    }

    @Test
    fun aFailedFirstLoadStaysNull() = runTest(rule.dispatcher) {
        // Not "No run yet": the app doesn't know, so it says nothing.
        api.statusError = IOException("Tailscale off")
        assertNull(loaded().status.value)
    }

    @Test
    fun noServerStaysNull() = runTest(rule.dispatcher) {
        val viewModel = StatusViewModel(repository = null)
        advanceUntilIdle()
        assertNull(viewModel.status.value)
    }
}
