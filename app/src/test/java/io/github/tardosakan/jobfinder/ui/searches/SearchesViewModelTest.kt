package io.github.tardosakan.jobfinder.ui.searches

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.JobDto
import io.github.tardosakan.jobfinder.data.network.JobListItemDto
import io.github.tardosakan.jobfinder.data.network.MyJobsDto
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

/** A few jobs of the built-in list, as `GET /api/jobs/list` sends them. */
val LIST =
    listOf(
        JobListItemDto(
            "system-administrator",
            "rendszergazda",
            "system administrator",
            listOf("rendszermérnök", "sysadmin"),
            "it"
        ),
        JobListItemDto("helpdesk", "helpdesk", "helpdesk", listOf("service desk"), "it"),
        JobListItemDto(
            "network-engineer",
            "hálózati mérnök",
            "network engineer",
            listOf("hálózati rendszergazda"),
            "it"
        ),
        JobListItemDto("accountant", "könyvelő", "accountant", emptyList(), "finance")
    )

/** My searches: the account's jobs, picked from the built-in list. */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle
class SearchesViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val api =
        FakeFeedApi().apply {
            searches = MyJobsDto(listOf(JobDto("helpdesk", "helpdesk", "it")), 15)
            jobList = LIST
        }

    private fun TestScope.loaded(): SearchesViewModel {
        val viewModel = SearchesViewModel(FeedRepository(api)) { _, _ -> }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun loadsTheJobs() = runTest(rule.dispatcher) {
        val state = loaded().uiState.value
        assertFalse(state.loading)
        assertEquals(listOf("helpdesk"), state.jobs.map { it.id })
    }

    @Test
    fun suggestsForHungarianAndEnglishStarts() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.setTyped("rendsz")
        // A whole-name start first, then a word of a close name.
        assertEquals(
            listOf("system-administrator", "network-engineer"),
            viewModel.uiState.value.suggestions.map { it.id }
        )
        viewModel.setTyped("syst")
        assertEquals(
            listOf("system-administrator"),
            viewModel.uiState.value.suggestions.map { it.id }
        )
        viewModel.setTyped("HALOZATI")
        assertEquals(listOf("network-engineer"), viewModel.uiState.value.suggestions.map { it.id })
    }

    @Test
    fun pickedJobsAreNotSuggested() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.setTyped("help")
        assertEquals(emptyList<String>(), viewModel.uiState.value.suggestions.map { it.id })
        assertTrue(viewModel.uiState.value.noMatch)
    }

    @Test
    fun aTapPicksByIdAndShowsTheNextRunLine() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.setTyped("syst")
        viewModel.pick("system-administrator")
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(listOf("system-administrator"), api.pickedJobs)
        assertEquals(listOf("helpdesk", "system-administrator"), state.jobs.map { it.id })
        assertEquals("", state.typed)
        assertEquals(emptyList<JobListItemDto>(), state.suggestions)
        assertTrue(state.added)
    }

    @Test
    fun doneTakesTheFirstSuggestionAndFreeTextSendsNothing() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.setTyped("xyzzy")
        viewModel.pickFirst()
        advanceUntilIdle()
        assertEquals(emptyList<String>(), api.pickedJobs)
        assertTrue(viewModel.uiState.value.noMatch)
        viewModel.setTyped("könyv")
        viewModel.pickFirst()
        advanceUntilIdle()
        assertEquals(listOf("accountant"), api.pickedJobs)
    }

    @Test
    fun aRefusalShowsTheServersWords() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.searchError = refusal(422, "At most 15 jobs: remove one first.")
        viewModel.setTyped("könyv")
        viewModel.pick("accountant")
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals("At most 15 jobs: remove one first.", state.problem)
        assertEquals("könyv", state.typed)
        assertFalse(state.added)
    }

    @Test
    fun aLaterRefusalTakesTheAddedLineAway() = runTest(rule.dispatcher) {
        // "Searched after the next run" belongs to the last change: a refused one after
        // it must not leave it showing beside the refusal.
        val viewModel = loaded()
        viewModel.pick("accountant")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.added)
        api.searchError = refusal(422, "At most 15 jobs: remove one first.")
        viewModel.pick("network-engineer")
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.added)
    }

    @Test
    fun offlineSaysItFailed() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.searchError = IOException("no network")
        viewModel.pick("accountant")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.failed)
        assertNull(viewModel.uiState.value.problem)
    }

    @Test
    fun removeRedraws() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.remove("helpdesk")
        advanceUntilIdle()
        assertEquals(listOf("helpdesk"), api.removedJobs)
        assertEquals(emptyList<JobDto>(), viewModel.uiState.value.jobs)
    }

    @Test
    fun aJobRemovedElsewhereLeavesWithoutAnError() = runTest(rule.dispatcher) {
        // Removed on the other phone first: the 404 reads the list again, and the chip goes.
        val viewModel = loaded()
        api.searchError = refusal(404, "This job is no longer in your list.")
        api.searches = MyJobsDto(emptyList(), 15)
        viewModel.remove("helpdesk")
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(emptyList<JobDto>(), state.jobs)
        assertNull(state.problem)
        assertFalse(state.failed)
        assertFalse(state.saving)
    }

    @Test
    fun twoQuickPicksPostOnce() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.searchGate = CompletableDeferred()
        viewModel.pick("accountant")
        viewModel.pick("accountant")
        assertTrue(viewModel.uiState.value.saving)
        api.searchGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, api.pickedJobs.size)
    }

    @Test
    fun noServerIsUnreachable() = runTest(rule.dispatcher) {
        val viewModel = SearchesViewModel(null) { _, _ -> }
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.unreachable)
    }
}
