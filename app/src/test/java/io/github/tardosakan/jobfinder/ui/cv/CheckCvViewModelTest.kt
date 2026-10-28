package io.github.tardosakan.jobfinder.ui.cv

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.FakeCvApi
import io.github.tardosakan.jobfinder.data.sampleTailored
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CheckCvViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val api = FakeCvApi(tailored = sampleTailored())

    @Test
    fun loadsTheCv() = runTest(rule.dispatcher) {
        val viewModel = CheckCvViewModel(9, CvRepository(api))
        advanceTimeBy(1)
        assertEquals("Junior SOC Analyst", viewModel.uiState.value.cv?.title)
    }

    @Test
    fun confirmSendsPath() = runTest(rule.dispatcher) {
        val viewModel = CheckCvViewModel(9, CvRepository(api))
        advanceTimeBy(1)

        viewModel.confirm("experience[0].bullets")
        advanceTimeBy(1)

        assertEquals(listOf("confirm 9 experience[0].bullets"), api.sent)
        assertEquals(2, api.tailoredCalls) // and it loaded again
    }

    @Test
    fun pollsWhileOpen() = runTest(rule.dispatcher) {
        api.tailored = sampleTailored(status = "rendering")
        CheckCvViewModel(9, CvRepository(api))
        advanceTimeBy(1)
        assertEquals(1, api.tailoredCalls)

        advanceTimeBy(CHECK_POLL_MS)
        assertEquals(2, api.tailoredCalls)

        api.tailored = sampleTailored(status = "approved")
        advanceTimeBy(CHECK_POLL_MS)
        assertEquals(3, api.tailoredCalls)
        advanceTimeBy(CHECK_POLL_MS * 3)
        assertEquals(3, api.tailoredCalls) // approved: no more polling
    }

    @Test
    fun approveDisabledUntilCanApprove() = runTest(rule.dispatcher) {
        val viewModel = CheckCvViewModel(9, CvRepository(api))
        advanceTimeBy(1)

        viewModel.approve()
        advanceTimeBy(1)
        assertEquals(emptyList<String>(), api.sent)

        api.tailored = sampleTailored(canApprove = true)
        viewModel.refresh()
        advanceTimeBy(1)
        viewModel.approve()
        advanceTimeBy(1)
        assertEquals(listOf("tapprove 9"), api.sent)
    }
}
