package io.github.tardosakan.jobfinder.ui.filters

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.FilterLineDto
import io.github.tardosakan.jobfinder.data.network.FiltersDto
import io.github.tardosakan.jobfinder.model.FilterLine
import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.ui.feed.Problem
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Filters: loading, refreshing, failing; the same shape as Saved. */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle: still marked experimental
class FiltersViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private fun dto(hidden: Int) = FiltersDto(
        hidden,
        listOf("network"),
        emptyList(),
        listOf(FilterLineDto("senior title", "Hides", "Hides $hidden jobs")),
        emptyList()
    )

    private fun filters(hidden: Int) = Filters(
        hidden,
        listOf("network"),
        emptyList(),
        listOf(FilterLine("senior title", "Hides", "Hides $hidden jobs")),
        emptyList()
    )

    private val api = FakeFeedApi(filters = dto(9))
    private val errors = mutableListOf<Exception>()

    private fun TestScope.loaded(): FiltersViewModel {
        val viewModel = FiltersViewModel(FeedRepository(api)) { _, e -> errors += e }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun loadingThenReady() = runTest(rule.dispatcher) {
        val viewModel = FiltersViewModel(FeedRepository(api))
        assertEquals(FiltersUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(FiltersUiState.Ready(filters(9)), viewModel.uiState.value)
    }

    @Test
    fun aFailedFirstLoadIsAnError() = runTest(rule.dispatcher) {
        api.error = IOException("Tailscale off")
        assertEquals(FiltersUiState.Error(Problem.LoadFailed), loaded().uiState.value)
        assertEquals(1, errors.size)
    }

    @Test
    fun aRefreshTakesTheNewRules() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.filters = dto(12)
        viewModel.refresh()
        assertEquals(FiltersUiState.Ready(filters(9), refreshing = true), viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(FiltersUiState.Ready(filters(12)), viewModel.uiState.value)
    }

    @Test
    fun aFailedRefreshKeepsTheRules() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.error = IOException("Tailscale off")
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(
            FiltersUiState.Ready(filters(9), refreshFailed = true),
            viewModel.uiState.value
        )
    }

    @Test
    fun noServerIsAnErrorAtOnce() = runTest(rule.dispatcher) {
        val viewModel = FiltersViewModel(repository = null)
        assertEquals(FiltersUiState.Error(Problem.NoServer), viewModel.uiState.value)
    }

    @Test
    fun aSecondVisitStartsWithTheLastRules() = runTest(rule.dispatcher) {
        val repository = FeedRepository(api)
        FiltersViewModel(repository)
        advanceUntilIdle()
        api.filters = dto(4)
        val again = FiltersViewModel(repository)
        assertEquals(FiltersUiState.Ready(filters(9)), again.uiState.value)
        advanceUntilIdle()
        assertEquals(FiltersUiState.Ready(filters(4)), again.uiState.value)
    }

    private fun TestScope.families(viewModel: FiltersViewModel): List<String> {
        advanceUntilIdle()
        return (viewModel.uiState.value as FiltersUiState.Ready).filters.families
    }

    @Test
    fun addSendsTheWholeListAndShowsTheAnswer() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.addFamily("  help   desk ")
        assertEquals(listOf("network", "help desk"), families(viewModel))
        assertEquals(listOf(listOf("network", "help desk")), api.savedFamilies)
    }

    @Test
    fun aBlankOrRepeatedAddSendsNothing() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.addFamily("   ")
        viewModel.addFamily("Network")
        advanceUntilIdle()
        assertTrue(api.savedFamilies.isEmpty())
    }

    @Test
    fun removeSendsTheRestButNeverTheLastOne() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.removeFamily("network") // the only one
        advanceUntilIdle()
        assertTrue(api.savedFamilies.isEmpty())
        viewModel.addFamily("help desk")
        advanceUntilIdle()
        viewModel.removeFamily("network")
        assertEquals(listOf("help desk"), families(viewModel))
    }

    @Test
    fun aFailedSaveKeepsTheOldList() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.familiesError = IOException("Tailscale off")
        viewModel.addFamily("help desk")
        advanceUntilIdle()
        assertEquals(
            FiltersUiState.Ready(filters(9), saveFailed = true),
            viewModel.uiState.value
        )
        assertEquals(1, errors.size)
    }

    @Test
    fun aSecondChangeWaitsForTheFirst() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val gate = CompletableDeferred<Unit>()
        api.familiesGate = gate
        viewModel.addFamily("help desk")
        advanceUntilIdle()
        assertTrue((viewModel.uiState.value as FiltersUiState.Ready).saving)
        viewModel.addFamily("soc")
        gate.complete(Unit)
        assertEquals(listOf("network", "help desk"), families(viewModel))
        assertEquals(1, api.savedFamilies.size)
    }
}
