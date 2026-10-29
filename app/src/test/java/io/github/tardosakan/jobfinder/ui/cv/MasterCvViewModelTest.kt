package io.github.tardosakan.jobfinder.ui.cv

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.FakeCvApi
import io.github.tardosakan.jobfinder.data.refusal
import io.github.tardosakan.jobfinder.data.sampleShown
import io.github.tardosakan.jobfinder.data.sampleView
import io.github.tardosakan.jobfinder.model.FieldValue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MasterCvViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val api = FakeCvApi(view = sampleView(sampleShown(3, "hu"), sampleShown(5, "en")))

    @Test
    fun loadsBothLanguages() = runTest(rule.dispatcher) {
        val viewModel = MasterCvViewModel(CvRepository(api))
        advanceTimeBy(1)

        val state = viewModel.uiState.value
        assertEquals(listOf("hu", "en"), state.cvs.map { it.language })
        assertEquals("hu", state.language) // the first one is shown
        assertEquals(3L, state.shown?.id)
        assertFalse(state.loading)
    }

    @Test
    fun pollsWhileOpen() = runTest(rule.dispatcher) {
        api.view = sampleView(sampleShown(3, "hu"), open = true)
        MasterCvViewModel(CvRepository(api))
        advanceTimeBy(1)
        assertEquals(1, api.viewCalls)

        advanceTimeBy(MASTER_POLL_MS)
        assertEquals(2, api.viewCalls)

        api.view = sampleView(sampleShown(3, "hu"), sampleShown(5, "en"))
        advanceTimeBy(MASTER_POLL_MS)
        assertEquals(3, api.viewCalls)
        advanceTimeBy(MASTER_POLL_MS * 3)
        assertEquals(3, api.viewCalls) // nothing open: no more polling
    }

    @Test
    fun editSendsPathAndValue() = runTest(rule.dispatcher) {
        val viewModel = MasterCvViewModel(CvRepository(api))
        advanceTimeBy(1)
        val field = viewModel.uiState.value.shown!!.sections[1].items[0].fields[0]

        viewModel.edit(field)
        viewModel.save(FieldValue.Text("Linux admin"))
        advanceTimeBy(1)

        assertEquals(listOf("field 3 skills[0].name \"Linux admin\""), api.sent)
        assertNull(viewModel.uiState.value.editing) // the editor closed
        assertEquals(2, api.viewCalls) // and the CV loaded again
    }

    @Test
    fun serverErrorShows422Text() = runTest(rule.dispatcher) {
        val viewModel = MasterCvViewModel(CvRepository(api))
        advanceTimeBy(1)
        val field = viewModel.uiState.value.shown!!.sections[1].items[0].fields[0]
        viewModel.edit(field)
        api.error = refusal(422, "Name: this can't be empty.")

        viewModel.save(FieldValue.Text(""))
        advanceTimeBy(1)

        val state = viewModel.uiState.value
        assertEquals(field, state.editing) // the editor stays open
        assertEquals("Name: this can't be empty.", state.editError)
    }

    @Test
    fun switchingLanguageShowsThatCv() = runTest(rule.dispatcher) {
        val viewModel = MasterCvViewModel(CvRepository(api))
        advanceTimeBy(1)

        viewModel.selectLanguage("en")

        assertEquals(5L, viewModel.uiState.value.shown?.id)
    }

    @Test
    fun aSecondVisitStartsWithTheLastCvs() = runTest(rule.dispatcher) {
        val repository = CvRepository(api)
        MasterCvViewModel(repository)
        advanceUntilIdle()
        val again = MasterCvViewModel(repository)
        val state = again.uiState.value
        assertEquals(false, state.loading)
        assertEquals(listOf("hu", "en"), state.cvs.map { it.language })
        assertEquals("hu", state.language)
    }
}
