package io.github.tardosakan.jobfinder.ui.searches

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.SearchDto
import io.github.tardosakan.jobfinder.data.network.SearchesDto
import io.github.tardosakan.jobfinder.data.refusal
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** My searches: the account's own profession.hu keywords (the iPhone design, Part 3b/6). */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle
class SearchesViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val api =
        FakeFeedApi().apply {
            searches = SearchesDto(listOf(SearchDto(1, "rendszergazda", 2)), 5, 2)
        }

    private fun TestScope.loaded(): SearchesViewModel {
        val viewModel = SearchesViewModel(FeedRepository(api)) { _, _ -> }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun loadsTheList() = runTest(rule.dispatcher) {
        val state = loaded().uiState.value
        assertFalse(state.loading)
        assertEquals(listOf("rendszergazda"), state.searches.map { it.keyword })
        assertEquals(2, state.maxPages)
        assertEquals(2, state.pages)
    }

    @Test
    fun addShowsTheServersListAndTheNextRunLine() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.setKeyword("  Tesztelő ")
        viewModel.setPages(1)
        viewModel.add()
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(listOf("  Tesztelő " to 1), api.addedSearches)
        assertEquals(listOf("rendszergazda", "tesztelő"), state.searches.map { it.keyword })
        assertEquals("", state.keyword)
        assertTrue(state.added)
    }

    @Test
    fun aRefusalShowsTheServersWords() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.searchError = refusal(422, "At most 5 searches: remove one first.")
        viewModel.setKeyword("hatodik")
        viewModel.add()
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals("At most 5 searches: remove one first.", state.problem)
        assertEquals("hatodik", state.keyword)
        assertFalse(state.added)
    }

    @Test
    fun offlineSaysItFailed() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.searchError = IOException("no network")
        viewModel.setKeyword("tesztelő")
        viewModel.add()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.failed)
        assertNull(viewModel.uiState.value.problem)
    }

    @Test
    fun removeRedraws() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.remove(1)
        advanceUntilIdle()
        assertEquals(listOf(1L), api.removedSearches)
        assertEquals(emptyList<SearchDto>(), viewModel.uiState.value.searches)
    }

    @Test
    fun twoQuickAddsPostOnce() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.searchGate = CompletableDeferred()
        viewModel.setKeyword("tesztelő")
        viewModel.add()
        viewModel.add()
        assertTrue(viewModel.uiState.value.saving)
        api.searchGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, api.addedSearches.size)
    }

    @Test
    fun aBlankKeywordSendsNothing() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.setKeyword("   ")
        viewModel.add()
        advanceUntilIdle()
        assertEquals(emptyList<Pair<String, Int>>(), api.addedSearches)
    }

    @Test
    fun noServerIsUnreachable() = runTest(rule.dispatcher) {
        val viewModel = SearchesViewModel(null) { _, _ -> }
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.unreachable)
    }
}
