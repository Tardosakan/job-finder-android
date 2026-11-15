package io.github.tardosakan.jobfinder.ui.me

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.SettingsDto
import io.github.tardosakan.jobfinder.model.PayPeriod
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

/** Settings → Pay: the saved choice, pressed at once, put back when the save fails. */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle
class PayViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val api = FakeFeedApi(settings = SettingsDto(cvAfterLike = true, payPeriod = "month"))
    private val errors = mutableListOf<Exception>()

    private fun TestScope.loaded(): PayViewModel {
        val viewModel = PayViewModel(FeedRepository(api)) { _, e -> errors += e }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun loadsTheSavedChoice() = runTest(rule.dispatcher) {
        assertEquals(PayUiState(PayPeriod.MONTH), loaded().uiState.value)
    }

    @Test
    fun noServerHasNoChoice() = runTest(rule.dispatcher) {
        val viewModel = PayViewModel(null) { _, e -> errors += e }
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.pay)
        assertTrue(viewModel.uiState.value.unreachable)
    }

    @Test
    fun setPayShowsAtOnce() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.settingsGate = CompletableDeferred()
        viewModel.choose(PayPeriod.WEEK) {}
        assertEquals(PayPeriod.WEEK, viewModel.uiState.value.pay) // before the answer
        api.settingsGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(PayUiState(PayPeriod.WEEK), viewModel.uiState.value)
        assertEquals(listOf("week"), api.savedPays)
    }

    @Test
    fun setPayFailedPutsTheOldOneBack() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.settingsError = IOException("no network")
        var saved = 0
        viewModel.choose(PayPeriod.YEAR) { saved++ }
        advanceUntilIdle()
        assertEquals(PayUiState(PayPeriod.MONTH, notSaved = true), viewModel.uiState.value)
        assertEquals(0, saved)
        assertEquals(1, errors.size)
    }

    @Test
    fun setPayRefreshesTheFeedOnce() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        var saved = 0
        viewModel.choose(PayPeriod.HOUR) { saved++ }
        advanceUntilIdle()
        assertEquals(1, saved)
    }

    @Test
    fun theSameChoiceAgainSavesNothing() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        var saved = 0
        viewModel.choose(PayPeriod.MONTH) { saved++ }
        advanceUntilIdle()
        assertEquals(emptyList<String>(), api.savedPays)
        assertEquals(0, saved)
    }

    @Test
    fun twoQuickTapsEndOnTheLastOneInOrder() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.settingsGate = CompletableDeferred()
        var saved = 0
        viewModel.choose(PayPeriod.WEEK) { saved++ }
        viewModel.choose(PayPeriod.YEAR) { saved++ }
        runCurrent()
        api.settingsGate?.complete(Unit) // the Week answer arrives first
        advanceUntilIdle()
        assertEquals(PayUiState(PayPeriod.YEAR), viewModel.uiState.value)
        assertEquals(listOf("week", "year"), api.savedPays) // the server ends on Year
        assertEquals(1, saved) // one Feed reload, for the last choice
    }

    @Test
    fun anEarlierFailedSaveDoesNotUndoALaterOne() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.failPays += "week"
        viewModel.choose(PayPeriod.WEEK) {}
        viewModel.choose(PayPeriod.YEAR) {}
        advanceUntilIdle()
        assertEquals(PayUiState(PayPeriod.YEAR), viewModel.uiState.value)
    }

    @Test
    fun aLaterFailedSaveGoesBackToWhatTheServerHas() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.failPays += "year"
        viewModel.choose(PayPeriod.WEEK) {}
        viewModel.choose(PayPeriod.YEAR) {}
        advanceUntilIdle()
        assertEquals(PayUiState(PayPeriod.WEEK, notSaved = true), viewModel.uiState.value)
    }

    @Test
    fun loadReadsTheServerAgain() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.settings = api.settings?.copy(payPeriod = "hour") // changed on the web
        viewModel.load()
        advanceUntilIdle()
        assertEquals(PayUiState(PayPeriod.HOUR), viewModel.uiState.value)
    }
}
