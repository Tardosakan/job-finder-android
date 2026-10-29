package io.github.tardosakan.jobfinder.ui.feed

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.DecisionDto
import io.github.tardosakan.jobfinder.data.network.DecisionInDto
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.model.Swipe
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** The Feed's decisions: the row goes at once, comes back if the save fails, Undo. */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle: still marked experimental
class FeedDecisionsTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val a = Job(1, "Rendszergazda", "Minta Kft.", 3, null)
    private val b = Job(2, "Linux rendszergazda", "", 2, null)
    private val c = Job(3, "Helpdesk", "", 0, null)
    private val api = FakeFeedApi(feedOf(listOf(a, b, c)), decisionId = 31)
    private val errors = mutableListOf<Exception>()

    private fun TestScope.loaded(): FeedViewModel {
        val viewModel = FeedViewModel(FeedRepository(api)) { _, e -> errors += e }
        advanceUntilIdle()
        return viewModel
    }

    private fun FeedViewModel.ready() = uiState.value as FeedUiState.Ready

    private fun httpError(code: Int) =
        HttpException(Response.error<DecisionDto>(code, "".toResponseBody()))

    @Test
    fun theCountFollowsDecisionsUndoAndRefresh() = runTest(rule.dispatcher) {
        // Capped: 3 rows sent of 5 to decide.
        api.feed = feedOf(listOf(a, b, c)).copy(capped = true, toDecide = 5)
        val viewModel = loaded()
        assertEquals(5, viewModel.ready().toDecide())
        viewModel.decide(2, Swipe.PASS)
        advanceUntilIdle()
        assertEquals(4, viewModel.ready().toDecide())
        viewModel.undo()
        advanceUntilIdle()
        assertEquals(5, viewModel.ready().toDecide())
        api.feed = feedOf(listOf(a)).copy(toDecide = 1)
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(1, viewModel.ready().toDecide())
    }

    @Test
    fun decideRemovesTheRowAtOnce() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.decide(2, Swipe.PASS)
        assertEquals(FeedUiState.Ready(listOf(a, c)), viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(
            FeedUiState.Ready(listOf(a, c), notice = Notice.Passed),
            viewModel.uiState.value
        )
        assertEquals(listOf(DecisionInDto(2, "pass")), api.decided)
    }

    @Test
    fun aFailedSaveBringsTheRowBack() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val failure = IOException("no route to host")
        api.saveError = failure
        viewModel.decide(2, Swipe.LIKE)
        advanceUntilIdle()
        assertEquals(
            FeedUiState.Ready(listOf(a, b, c), notice = Notice.SaveFailed),
            viewModel.uiState.value
        )
        assertEquals(listOf(failure), errors)
    }

    @Test
    fun aGoneJobStaysGone() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.saveError = httpError(404)
        viewModel.decide(2, Swipe.LIKE)
        advanceUntilIdle()
        assertEquals(FeedUiState.Ready(listOf(a, c), notice = Notice.Gone), viewModel.uiState.value)
        assertEquals(emptyList<Exception>(), errors)
    }

    @Test
    fun aRefusedJobStaysGone() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.saveError = httpError(409)
        viewModel.decide(2, Swipe.LIKE)
        advanceUntilIdle()
        assertEquals(
            FeedUiState.Ready(listOf(a, c), notice = Notice.Refused),
            viewModel.uiState.value
        )
        assertEquals(emptyList<Exception>(), errors)
    }

    @Test
    fun aRefreshDuringTheSaveDoesntBringItBack() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val gate = CompletableDeferred<Unit>()
        api.saveGate = gate
        viewModel.decide(2, Swipe.LIKE)
        viewModel.refresh() // the server hasn't saved it yet: the feed still has b
        advanceUntilIdle()
        assertEquals(listOf(a, b, c), viewModel.ready().jobs)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(
            FeedUiState.Ready(listOf(a, c), notice = Notice.Liked),
            viewModel.uiState.value
        )
    }

    @Test
    fun aRefreshKeepsTheNotice() = runTest(rule.dispatcher) {
        // Else a pull to refresh would close the snackbar, and its Undo with it.
        val viewModel = loaded()
        viewModel.decide(2, Swipe.PASS)
        advanceUntilIdle()
        api.feed = feedOf(listOf(a, c))
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(
            FeedUiState.Ready(listOf(a, c), notice = Notice.Passed),
            viewModel.uiState.value
        )
    }

    @Test
    fun undoPutsTheRowBack() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.decide(2, Swipe.PASS)
        advanceUntilIdle()
        viewModel.undo()
        advanceUntilIdle()
        assertEquals(FeedUiState.Ready(listOf(a, b, c)), viewModel.uiState.value)
        assertEquals(listOf(31L), api.undone)
        viewModel.undo()
        advanceUntilIdle()
        assertEquals(listOf(31L), api.undone)
    }

    @Test
    fun undoRefusedSaysSo() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.decide(2, Swipe.PASS)
        advanceUntilIdle()
        api.saveError = httpError(409)
        viewModel.undo()
        advanceUntilIdle()
        assertEquals(
            FeedUiState.Ready(listOf(a, c), notice = Notice.UndoRefused),
            viewModel.uiState.value
        )
    }

    @Test
    fun aFailedUndoSaysSo() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.decide(2, Swipe.PASS)
        advanceUntilIdle()
        api.saveError = IOException("no route to host")
        viewModel.undo()
        advanceUntilIdle()
        assertEquals(
            FeedUiState.Ready(listOf(a, c), notice = Notice.UndoFailed),
            viewModel.uiState.value
        )
        assertEquals(1, errors.size)
    }

    @Test
    fun undoWithoutADecisionDoesNothing() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.undo()
        advanceUntilIdle()
        assertEquals(FeedUiState.Ready(listOf(a, b, c)), viewModel.uiState.value)
        assertEquals(emptyList<Long>(), api.undone)
    }

    @Test
    fun noticeShownClearsOnlyThatNotice() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.decide(2, Swipe.PASS)
        advanceUntilIdle()
        viewModel.noticeShown(Notice.Gone)
        assertEquals(Notice.Passed, viewModel.ready().notice)
        viewModel.noticeShown(Notice.Passed)
        assertEquals(null, viewModel.ready().notice)
    }

    @Test
    fun aRefusedUndoKeepsANewerDecision() = runTest(rule.dispatcher) {
        // Undo of a is still running when b is saved; the server then refuses a's undo.
        val viewModel = loaded()
        viewModel.decide(1, Swipe.PASS)
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        api.undoGate = gate
        api.undoError = httpError(409)
        viewModel.undo()
        advanceUntilIdle()
        api.decisionId = 32
        viewModel.decide(2, Swipe.LIKE)
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()
        api.undoGate = null
        api.undoError = null
        viewModel.undo()
        advanceUntilIdle()
        assertEquals(listOf(31L, 32L), api.undone) // b can still be undone
    }

    @Test
    fun aLateUndoKeepsANewerDecisionAndItsNotice() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.decide(1, Swipe.PASS)
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        api.undoGate = gate
        viewModel.undo()
        advanceUntilIdle()
        api.decisionId = 32
        viewModel.decide(2, Swipe.LIKE)
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()
        // a is back, b stays gone and its "Saved as Interested" with Undo stays.
        assertEquals(
            FeedUiState.Ready(listOf(a, c), notice = Notice.Liked),
            viewModel.uiState.value
        )
        api.undoGate = null
        viewModel.undo()
        advanceUntilIdle()
        assertEquals(listOf(31L, 32L), api.undone)
    }

    @Test
    fun canUndoFollowsTheLatestDecision() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        assertEquals(false, viewModel.canUndo.value)
        viewModel.decide(2, Swipe.LIKE)
        advanceUntilIdle()
        assertEquals(true, viewModel.canUndo.value)
        viewModel.undo()
        advanceUntilIdle()
        assertEquals(false, viewModel.canUndo.value)
        api.saveError = IOException("no route to host")
        viewModel.decide(2, Swipe.LIKE)
        advanceUntilIdle()
        assertEquals(false, viewModel.canUndo.value)
    }

    @Test
    fun aRefusedUndoCantBeTriedAgain() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.decide(2, Swipe.LIKE)
        advanceUntilIdle()
        api.undoError = httpError(409)
        viewModel.undo()
        advanceUntilIdle()
        assertEquals(false, viewModel.canUndo.value)
    }
}
