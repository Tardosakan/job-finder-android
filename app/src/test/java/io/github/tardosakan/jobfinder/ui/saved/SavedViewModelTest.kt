package io.github.tardosakan.jobfinder.ui.saved

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.AppliedDto
import io.github.tardosakan.jobfinder.data.network.HeadingInDto
import io.github.tardosakan.jobfinder.data.network.SavedCvDto
import io.github.tardosakan.jobfinder.data.network.SavedDto
import io.github.tardosakan.jobfinder.data.network.SavedRowDto
import io.github.tardosakan.jobfinder.data.toSavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.ui.feed.Problem
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** Saved: loading, refreshing, and Mark applied (not optimistic: the row waits for the server). */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle: still marked experimental
class SavedViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private fun row(id: Long) = SavedRowDto(
        id,
        id + 100,
        "Job $id",
        "Saved 21 Oct",
        2,
        "open",
        null,
        "https://example.com/$id"
    )

    private val rows = listOf(row(1), row(2), row(3))
    private val a = rows[0].toSavedJob()
    private val b = rows[1].toSavedJob()
    private val c = rows[2].toSavedJob()
    private val bApplied = b.copy(stage = Stage.APPLIED, applied = "Applied 26 Oct")
    private val api = FakeFeedApi(saved = SavedDto(rows))
    private val errors = mutableListOf<Exception>()
    private val messages = mutableListOf<String>()

    private fun TestScope.loaded(): SavedViewModel {
        val viewModel = SavedViewModel(FeedRepository(api)) { message, e ->
            messages += message
            errors += e
        }
        advanceUntilIdle()
        return viewModel
    }

    private fun SavedViewModel.ready() = uiState.value as SavedUiState.Ready

    private fun httpError(code: Int) =
        HttpException(Response.error<AppliedDto>(code, "".toResponseBody()))

    @Test
    fun loadsOnStart() = runTest(rule.dispatcher) {
        assertEquals(SavedUiState.Ready(listOf(a, b, c)), loaded().uiState.value)
    }

    @Test
    fun noServerIsNoServer() = runTest(rule.dispatcher) {
        val viewModel = SavedViewModel(null)
        advanceUntilIdle()
        assertEquals(SavedUiState.Error(Problem.NoServer), viewModel.uiState.value)
    }

    @Test
    fun aFailedFirstLoadIsAnError() = runTest(rule.dispatcher) {
        val failure = IOException("no route to host")
        api.error = failure
        assertEquals(SavedUiState.Error(Problem.LoadFailed), loaded().uiState.value)
        assertEquals(listOf(failure), errors)
        assertEquals(listOf("Couldn't load or mark Saved"), messages)
    }

    @Test
    fun aFailedRefreshKeepsTheRows() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.error = IOException("no route to host")
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(
            SavedUiState.Ready(listOf(a, b, c), refreshFailed = true),
            viewModel.uiState.value
        )
    }

    @Test
    fun markShowsPendingThenApplied() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.markApplied(2)
        assertEquals(
            SavedUiState.Ready(listOf(a, b, c), marking = setOf(2L)),
            viewModel.uiState.value
        )
        advanceUntilIdle()
        assertEquals(SavedUiState.Ready(listOf(a, bApplied, c)), viewModel.uiState.value)
        assertEquals(listOf(2L), api.marked)
    }

    @Test
    fun aSecondTapWhileMarkingSendsNothing() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val gate = CompletableDeferred<Unit>()
        api.markGate = gate
        viewModel.markApplied(2)
        advanceUntilIdle()
        viewModel.markApplied(2)
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf(2L), api.marked)
        assertEquals(listOf(a, bApplied, c), viewModel.ready().jobs)
    }

    @Test
    fun notSavedRemovesTheRow() = runTest(rule.dispatcher) {
        for (code in listOf(404, 409)) {
            val viewModel = loaded()
            api.markError = httpError(code)
            viewModel.markApplied(2)
            advanceUntilIdle()
            assertEquals(
                "HTTP $code",
                SavedUiState.Ready(listOf(a, c), notice = SavedNotice.NotSaved),
                viewModel.uiState.value
            )
        }
        assertEquals(emptyList<Exception>(), errors)
    }

    @Test
    fun aFailedMarkLeavesTheRow() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val failure = IOException("no route to host")
        api.markError = failure
        viewModel.markApplied(2)
        advanceUntilIdle()
        assertEquals(
            SavedUiState.Ready(listOf(a, b, c), notice = SavedNotice.MarkFailed),
            viewModel.uiState.value
        )
        assertEquals(listOf(failure), errors)
    }

    @Test
    fun aRefreshDuringTheMarkKeepsIt() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val gate = CompletableDeferred<Unit>()
        api.markGate = gate
        viewModel.markApplied(2)
        advanceUntilIdle()
        api.saved = SavedDto(listOf(row(2), row(3)))
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(setOf(2L), viewModel.ready().marking)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(SavedUiState.Ready(listOf(bApplied, c)), viewModel.uiState.value)
    }

    @Test
    fun noticeShownClearsOnlyThatNotice() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.markError = IOException("no route to host")
        viewModel.markApplied(2)
        advanceUntilIdle()
        viewModel.noticeShown(SavedNotice.NotSaved)
        assertEquals(SavedNotice.MarkFailed, viewModel.ready().notice)
        viewModel.noticeShown(SavedNotice.MarkFailed)
        assertEquals(null, viewModel.ready().notice)
    }

    @Test
    fun makeCvAsksTheServerThenReloads() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val before = api.savedCalls

        viewModel.makeCv(2)
        advanceTimeBy(1)

        assertEquals(listOf(2L), api.madeCv)
        assertEquals(before + 1, api.savedCalls)
    }

    @Test
    fun aRefusedMakeCvSaysSo() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.makeCvError = httpError(409)

        viewModel.makeCv(2)
        advanceTimeBy(1)

        assertEquals(SavedNotice.MakeCvFailed, viewModel.ready().notice)
    }

    @Test
    fun pollsWhileMaking() = runTest(rule.dispatcher) {
        val making = row(1).copy(cv = SavedCvDto("working"))
        api.saved = SavedDto(listOf(making))
        SavedViewModel(FeedRepository(api))
        advanceTimeBy(1)
        assertEquals(1, api.savedCalls)

        advanceTimeBy(SAVED_POLL_MS)
        assertEquals(2, api.savedCalls)

        api.saved = SavedDto(listOf(making.copy(cv = SavedCvDto("draft", tailoredId = 4))))
        advanceTimeBy(SAVED_POLL_MS)
        assertEquals(3, api.savedCalls)
        advanceTimeBy(SAVED_POLL_MS * 3)
        assertEquals(3, api.savedCalls) // ready: no more polling
    }

    @Test
    fun aSecondVisitStartsWithTheLastListAndNoSpinner() = runTest(rule.dispatcher) {
        val repository = FeedRepository(api)
        SavedViewModel(repository)
        advanceUntilIdle()
        api.saved = SavedDto(listOf(row(1)))
        val again = SavedViewModel(repository)
        assertEquals(SavedUiState.Ready(listOf(a, b, c)), again.uiState.value)
        advanceUntilIdle()
        assertEquals(SavedUiState.Ready(listOf(a)), again.uiState.value)
    }

    @Test
    fun aFailedQuietLoadKeepsTheLastList() = runTest(rule.dispatcher) {
        val repository = FeedRepository(api)
        SavedViewModel(repository)
        advanceUntilIdle()
        api.error = IOException("no route to host")
        val again = SavedViewModel(repository)
        advanceUntilIdle()
        assertEquals(
            SavedUiState.Ready(listOf(a, b, c), refreshFailed = true),
            again.uiState.value
        )
    }

    // ---- Jobs added by hand ----------------------------------------------------------

    @Test
    fun readAgainThenLoads() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val before = api.savedCalls

        viewModel.readAgain(2)
        advanceTimeBy(1)

        assertEquals(listOf(2L), api.readAgain)
        assertEquals(before + 1, api.savedCalls)
    }

    @Test
    fun pollsWhileReading() = runTest(rule.dispatcher) {
        val reading = row(1).copy(added = true, reading = "working")
        api.saved = SavedDto(listOf(reading))
        SavedViewModel(FeedRepository(api))
        advanceTimeBy(1)
        assertEquals(1, api.savedCalls)

        advanceTimeBy(SAVED_POLL_MS)
        assertEquals(2, api.savedCalls)

        api.saved = SavedDto(listOf(reading.copy(reading = null)))
        advanceTimeBy(SAVED_POLL_MS)
        assertEquals(3, api.savedCalls)
        advanceTimeBy(SAVED_POLL_MS * 3)
        assertEquals(3, api.savedCalls) // read: no more polling
    }

    @Test
    fun editSendsTitleAndCompany() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val before = api.savedCalls

        viewModel.editHeading(2, "Backend developer", "Példa Kft.")
        advanceTimeBy(1)

        assertEquals(listOf(2L to HeadingInDto("Backend developer", "Példa Kft.")), api.headings)
        assertEquals(before + 1, api.savedCalls)
    }

    @Test
    fun removeTakesTheRowOut() = runTest(rule.dispatcher) {
        // b is a found job (not added): Remove works for it too.
        val viewModel = loaded()
        assertFalse(b.added)

        viewModel.remove(2)
        advanceUntilIdle()

        assertEquals(listOf(2L), api.removed)
        assertEquals(listOf(a, c), viewModel.ready().jobs)
    }

    @Test
    fun removedRowStaysGoneAfterAnOlderLoad() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val gate = CompletableDeferred<Unit>()
        api.savedGate = gate
        viewModel.refresh() // started before the remove: it will answer a, b, c

        viewModel.remove(2)
        advanceTimeBy(1)
        api.savedGate = null
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(a, c), viewModel.ready().jobs)
    }

    @Test
    fun aRefreshDuringALoadLoadsAgainAfter() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val gate = CompletableDeferred<Unit>()
        api.savedGate = gate
        viewModel.refresh(quiet = true) // a poll: it will answer a, b, c
        advanceTimeBy(1)

        api.saved = SavedDto(rows + row(4)) // a job added meanwhile
        viewModel.refresh(quiet = true) // after the add: skipped, a load runs
        api.savedGate = null
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(3, api.savedCalls)
        assertEquals(listOf(a, b, c, row(4).toSavedJob()), viewModel.ready().jobs)
    }

    @Test
    fun oneLoadAfterManyAsks() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val gate = CompletableDeferred<Unit>()
        api.savedGate = gate
        viewModel.refresh(quiet = true)
        advanceTimeBy(1)

        repeat(3) { viewModel.refresh(quiet = true) }
        api.savedGate = null
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(3, api.savedCalls) // the first load, the gated one, one more
    }

    @Test
    fun aPullDuringAQuietLoadShowsTheSpinner() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val gate1 = CompletableDeferred<Unit>()
        val gate2 = CompletableDeferred<Unit>()
        api.savedGate = gate1
        viewModel.refresh(quiet = true) // a poll
        advanceTimeBy(1)

        viewModel.refresh() // the pull
        assertTrue(viewModel.ready().refreshing)
        api.savedGate = gate2
        gate1.complete(Unit)
        runCurrent()
        assertTrue(viewModel.ready().refreshing) // the pull's own load runs
        gate2.complete(Unit)
        advanceUntilIdle()

        assertFalse(viewModel.ready().refreshing)
        assertFalse(viewModel.ready().refreshFailed)
        assertEquals(3, api.savedCalls)
    }

    @Test
    fun aPullAfterAFailedQuietLoadShowsItsOwnAnswer() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val gate1 = CompletableDeferred<Unit>()
        val gate2 = CompletableDeferred<Unit>()
        api.savedGate = gate1
        viewModel.refresh(quiet = true)
        advanceTimeBy(1)

        viewModel.refresh()
        api.savedGate = gate2
        api.error = IOException("no route to host")
        gate1.complete(Unit)
        runCurrent()
        assertTrue(viewModel.ready().refreshing)
        assertFalse(viewModel.ready().refreshFailed)
        api.error = null
        gate2.complete(Unit)
        advanceUntilIdle()

        assertEquals(SavedUiState.Ready(listOf(a, b, c)), viewModel.uiState.value)
        assertEquals(1, errors.size)
    }

    @Test
    fun quietAsksStayQuiet() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val gate = CompletableDeferred<Unit>()
        api.savedGate = gate
        viewModel.refresh(quiet = true)
        advanceTimeBy(1)

        repeat(2) { viewModel.refresh(quiet = true) }
        assertFalse(viewModel.ready().refreshing)
        api.savedGate = null
        gate.complete(Unit)
        runCurrent()
        assertFalse(viewModel.ready().refreshing)
        advanceUntilIdle()
        assertFalse(viewModel.ready().refreshing)
    }

    @Test
    fun removeAppliedSaysSo() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.addedError = httpError(409)

        viewModel.remove(2)
        advanceUntilIdle()

        assertEquals(SavedNotice.RemoveApplied, viewModel.ready().notice)
        assertEquals(listOf(a, b, c), viewModel.ready().jobs)
    }

    @Test
    fun goneJobGoesWithNotSaved() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.addedError = httpError(404)

        viewModel.editHeading(2, "Backend developer", "")
        advanceUntilIdle()

        assertEquals(SavedNotice.NotSaved, viewModel.ready().notice)
        assertEquals(listOf(a, c), viewModel.ready().jobs)
    }

    @Test
    fun aFailedReadAgainSaysSo() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.addedError = IOException("no route to host")

        viewModel.readAgain(2)
        advanceUntilIdle()

        assertEquals(SavedNotice.ActionFailed, viewModel.ready().notice)
    }

    @Test
    fun readAgainWhileBeingReadJustReloads() = runTest(rule.dispatcher) {
        // A quick second Try again: the server says 409 (already being read). Not an error,
        // and certainly not "an applied job stays".
        val viewModel = loaded()
        val before = api.savedCalls
        api.addedError = httpError(409)

        viewModel.readAgain(2)
        advanceUntilIdle()

        assertNull(viewModel.ready().notice)
        assertEquals(before + 1, api.savedCalls)
    }
}
