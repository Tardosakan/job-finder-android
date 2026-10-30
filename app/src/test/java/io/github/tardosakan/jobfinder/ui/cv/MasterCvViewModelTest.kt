package io.github.tardosakan.jobfinder.ui.cv

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.CvLanguageMemory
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

    private class Memory(var language: String? = null) : CvLanguageMemory {
        override suspend fun last(): String? = language

        override suspend fun remember(language: String) {
            this.language = language
        }
    }

    @Test
    fun theLastLanguageComesBack() = runTest(rule.dispatcher) {
        val memory = Memory("en")
        val viewModel = MasterCvViewModel(CvRepository(api), memory = memory)
        advanceTimeBy(1)
        assertEquals("en", viewModel.uiState.value.language)

        viewModel.selectLanguage("hu")
        advanceTimeBy(1)

        assertEquals("hu", memory.language)
    }

    @Test
    fun aRememberedLanguageThatIsGoneFallsBack() = runTest(rule.dispatcher) {
        api.view = sampleView(sampleShown(3, "hu"))
        val viewModel = MasterCvViewModel(CvRepository(api), memory = Memory("en"))
        advanceTimeBy(1)
        assertEquals("hu", viewModel.uiState.value.language)
    }

    @Test
    fun retryMirrorAsksAndLoadsAgain() = runTest(rule.dispatcher) {
        val viewModel = MasterCvViewModel(CvRepository(api))
        advanceTimeBy(1)

        viewModel.retryMirror()
        advanceTimeBy(1)

        assertEquals(listOf("retry mirror"), api.sent)
        assertEquals(2, api.viewCalls)
    }

    @Test
    fun aSaveElsewhereLoadsAgain() = runTest(rule.dispatcher) {
        val repository = CvRepository(api)
        MasterCvViewModel(repository)
        advanceTimeBy(1)
        assertEquals(1, api.viewCalls)

        repository.saveItem(3, "skills[0]", mapOf("name" to FieldValue.Text("Bash")))
        advanceTimeBy(1)

        assertEquals(2, api.viewCalls)
    }
}
