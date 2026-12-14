package io.github.tardosakan.jobfinder.ui.me

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.ApplyDetailsInDto
import io.github.tardosakan.jobfinder.data.network.SettingsDto
import io.github.tardosakan.jobfinder.model.ApplyDetails
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Settings → Apply details: typed, saved with Save, kept when the save fails. */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle
class ApplyDetailsViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val api =
        FakeFeedApi(
            settings = SettingsDto(cvAfterLike = true, payPeriod = "month", applyStart = "2 hét")
        )

    private fun TestScope.loaded(): ApplyDetailsViewModel {
        val viewModel = ApplyDetailsViewModel(FeedRepository(api))
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun loadsTheDetails() = runTest(rule.dispatcher) {
        val state = loaded().uiState.value
        assertTrue(state.loaded)
        assertEquals(ApplyDetails(start = "2 hét"), state.details)
    }

    @Test
    fun saveSendsAllThreeTrimmed() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.type(ApplyDetail.SALARY, " 650 000 Ft ")
        viewModel.type(ApplyDetail.SIGN_OFF, "Minta Péter, rendszergazda")

        viewModel.save()
        advanceUntilIdle()

        assertEquals(
            listOf(ApplyDetailsInDto("650 000 Ft", "2 hét", "Minta Péter, rendszergazda")),
            api.savedApplyDetails
        )
        assertTrue(viewModel.uiState.value.saved)
        assertEquals("650 000 Ft", viewModel.uiState.value.details.salary)
    }

    @Test
    fun typingCutsAtTheServersLimit() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.type(ApplyDetail.START, "x".repeat(APPLY_DETAIL_MAX + 5))
        assertEquals(APPLY_DETAIL_MAX, viewModel.uiState.value.details.start.length)
    }

    @Test
    fun aFailedSaveKeepsTheTextAndSaysSo() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.type(ApplyDetail.SALARY, "700 000 Ft")
        api.settingsError = IOException("lost")

        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.notSaved)
        assertFalse(viewModel.uiState.value.saved)
        assertEquals("700 000 Ft", viewModel.uiState.value.details.salary)
    }

    @Test
    fun noServerIsUnreachable() = runTest(rule.dispatcher) {
        val viewModel = ApplyDetailsViewModel(null)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.unreachable)
        assertFalse(viewModel.uiState.value.loaded)
    }
}
