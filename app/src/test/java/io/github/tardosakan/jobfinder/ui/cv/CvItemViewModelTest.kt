package io.github.tardosakan.jobfinder.ui.cv

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.FakeCvApi
import io.github.tardosakan.jobfinder.data.refusal
import io.github.tardosakan.jobfinder.data.sampleShown
import io.github.tardosakan.jobfinder.data.sampleView
import io.github.tardosakan.jobfinder.navigation.CvItemKey
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CvItemViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val api = FakeCvApi(view = sampleView(sampleShown(3, "hu", "approved")))

    /** The page for [key], after the Master CV has loaded (the page reads its last view). */
    private suspend fun page(key: CvItemKey): CvItemViewModel {
        val repository = CvRepository(api)
        repository.master()
        return CvItemViewModel(key, repository)
    }

    @Test
    fun showsTheItemsFields() = runTest(rule.dispatcher) {
        val viewModel = page(CvItemKey(3, "experience", "experience[0]"))

        val state = viewModel.uiState.value
        assertEquals("Experience", state.title)
        assertEquals(listOf("experience[0].title"), state.fields.map { it.path })
        assertEquals("Helpdesk hu", state.texts["experience[0].title"])
        assertTrue(state.canRemove)
    }

    @Test
    fun saveSendsOnlyTheChangedFieldsByName() = runTest(rule.dispatcher) {
        val viewModel = page(CvItemKey(3, "experience", "experience[0]"))

        viewModel.setText("experience[0].title", "Rendszergazda")
        viewModel.save()
        advanceTimeBy(1)

        assertEquals(listOf("item 3 experience[0] {title=\"Rendszergazda\"}"), api.sent)
        assertTrue(viewModel.uiState.value.done)
    }

    @Test
    fun nothingChangedJustCloses() = runTest(rule.dispatcher) {
        val viewModel = page(CvItemKey(3, "experience", "experience[0]"))

        viewModel.save()
        advanceTimeBy(1)

        assertEquals(emptyList<String>(), api.sent)
        assertTrue(viewModel.uiState.value.done)
    }

    @Test
    fun aNewItemIsAdded() = runTest(rule.dispatcher) {
        val viewModel = page(CvItemKey(3, "skills", ""))
        assertFalse(viewModel.uiState.value.canRemove)

        viewModel.setText("name", "Bash")
        viewModel.save()
        advanceTimeBy(1)

        assertEquals(listOf("add 3 skills {name=\"Bash\"}"), api.sent)
    }

    @Test
    fun theSummaryGoesFieldByField() = runTest(rule.dispatcher) {
        val viewModel = page(CvItemKey(3, "goal", ""))
        assertFalse(viewModel.uiState.value.canRemove)

        viewModel.setText("goal", "Network engineer")
        viewModel.save()
        advanceTimeBy(1)

        assertEquals(listOf("field 3 goal \"Network engineer\""), api.sent)
    }

    @Test
    fun aRefusalShowsTheServersWordsAndStays() = runTest(rule.dispatcher) {
        val viewModel = page(CvItemKey(3, "experience", "experience[0]"))
        api.error = refusal(422, "Job title: this can't be empty.")

        viewModel.setText("experience[0].title", "")
        viewModel.save()
        advanceTimeBy(1)

        val state = viewModel.uiState.value
        assertEquals("Job title: this can't be empty.", state.error)
        assertFalse(state.done)
        assertFalse(state.saving)
    }

    @Test
    fun noServerSaysUnreachable() = runTest(rule.dispatcher) {
        val viewModel = page(CvItemKey(3, "experience", "experience[0]"))
        api.error = IOException("down")

        viewModel.setText("experience[0].title", "x")
        viewModel.save()
        advanceTimeBy(1)

        assertEquals("", viewModel.uiState.value.error) // the screen says "couldn't reach"
    }

    @Test
    fun removeSendsAndCloses() = runTest(rule.dispatcher) {
        val viewModel = page(CvItemKey(3, "skills", "skills[0]"))

        viewModel.remove()
        advanceTimeBy(1)

        assertEquals(listOf("remove 3 skills[0]"), api.sent)
        assertTrue(viewModel.uiState.value.done)
    }
}
