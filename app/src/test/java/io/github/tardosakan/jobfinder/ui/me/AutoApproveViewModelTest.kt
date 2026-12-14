package io.github.tardosakan.jobfinder.ui.me

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.SettingsDto
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Settings → Approve CVs automatically: Yes | No, pressed at once, put back when the save fails. */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle
class AutoApproveViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val api =
        FakeFeedApi(
            settings = SettingsDto(cvAfterLike = false, payPeriod = "month", autoApproveCv = true)
        )
    private val errors = mutableListOf<Exception>()

    private fun TestScope.loaded(): AutoApproveViewModel {
        val viewModel = AutoApproveViewModel(FeedRepository(api)) { _, e -> errors += e }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun loadsTheSavedChoice() = runTest(rule.dispatcher) {
        assertEquals(CvAutoUiState(true), loaded().uiState.value)
    }

    @Test
    fun noServerHasNoChoice() = runTest(rule.dispatcher) {
        val viewModel = AutoApproveViewModel(null) { _, e -> errors += e }
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.on)
        assertTrue(viewModel.uiState.value.unreachable)
    }

    @Test
    fun noShowsAtOnceAndSaves() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.settingsGate = CompletableDeferred()
        viewModel.choose(false)
        assertEquals(false, viewModel.uiState.value.on) // before the answer
        api.settingsGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(CvAutoUiState(false), viewModel.uiState.value)
        assertEquals(listOf(false), api.savedAutoApproveCv)
    }

    @Test
    fun aFailedSavePutsTheOldOneBack() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.settingsError = IOException("no network")
        viewModel.choose(false)
        advanceUntilIdle()
        assertEquals(CvAutoUiState(true, notSaved = true), viewModel.uiState.value)
        assertEquals(1, errors.size)
    }

    @Test
    fun theSameChoiceAgainSavesNothing() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.choose(true)
        advanceUntilIdle()
        assertEquals(emptyList<Boolean>(), api.savedAutoApproveCv)
    }

    @Test
    fun twoQuickTapsEndOnTheLastOne() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.settingsGate = CompletableDeferred()
        viewModel.choose(false)
        viewModel.choose(true)
        runCurrent()
        api.settingsGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(CvAutoUiState(true), viewModel.uiState.value)
        assertEquals(listOf(false, true), api.savedAutoApproveCv)
    }

    @Test
    fun loadReadsTheServerAgain() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.settings = api.settings?.copy(autoApproveCv = false) // changed on the web
        viewModel.load()
        advanceUntilIdle()
        assertEquals(CvAutoUiState(false), viewModel.uiState.value)
    }
}
