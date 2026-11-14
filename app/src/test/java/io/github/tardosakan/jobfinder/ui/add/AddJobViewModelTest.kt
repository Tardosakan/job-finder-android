package io.github.tardosakan.jobfinder.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.AddedInDto
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** The Add form's ViewModel: what it sends, when it is done, what it says on a failure. */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle: still marked experimental
class AddJobViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    private val api = FakeFeedApi()
    private val savedState = SavedStateHandle()
    private val ad = "Junior Python fejlesztő\nPélda Kft., Budapest\n" + "Feladatok… ".repeat(70)

    private fun viewModel() = AddJobViewModel(FeedRepository(api), savedState)

    private fun refusal(detail: String?) = HttpException(
        Response.error<Unit>(
            422,
            (if (detail == null) "{}" else """{"detail": "$detail"}""")
                .toResponseBody("application/json".toMediaType())
        )
    )

    @Test
    fun clearedMidSaveLogsNothing() = runTest(rule.dispatcher) {
        api.addGate = CompletableDeferred() // never answers
        val log = mutableListOf<String>()
        val viewModel = AddJobViewModel(FeedRepository(api), savedState) { m, _ -> log += m }
        viewModel.text(ad)
        viewModel.save()
        advanceUntilIdle()

        viewModel.viewModelScope.cancel() // what clearing the ViewModel does
        advanceUntilIdle()

        assertEquals(emptyList<String>(), log)
    }

    @Test
    fun saveSendsTrimmedTextAndLink() = runTest(rule.dispatcher) {
        val viewModel = viewModel()
        viewModel.text("\n  $ad  \n")
        viewModel.link("  https://example.com/ad/1 ")

        viewModel.save()
        advanceUntilIdle()

        assertEquals(listOf(AddedInDto(ad.trim(), "https://example.com/ad/1")), api.added)
    }

    @Test
    fun doneAfterTheServerSaysYes() = runTest(rule.dispatcher) {
        val gate = CompletableDeferred<Unit>()
        api.addGate = gate
        val viewModel = viewModel()
        viewModel.text(ad)

        viewModel.save()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.saving)
        assertFalse(viewModel.done.value)

        gate.complete(Unit)
        advanceUntilIdle()
        assertTrue(viewModel.done.value)
    }

    @Test
    fun secondSaveWhileSavingDoesNothing() = runTest(rule.dispatcher) {
        val gate = CompletableDeferred<Unit>()
        api.addGate = gate
        val viewModel = viewModel()
        viewModel.text(ad)

        viewModel.save()
        advanceUntilIdle()
        viewModel.save()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, api.added.size)
    }

    @Test
    fun nothingToSaveSendsNothing() = runTest(rule.dispatcher) {
        val viewModel = viewModel()
        viewModel.text("  \n ")

        viewModel.save()
        advanceUntilIdle()

        assertEquals(emptyList<AddedInDto>(), api.added)
    }

    @Test
    fun serverRefusalShowsItsWords() = runTest(rule.dispatcher) {
        api.addError = refusal("Paste the ad first.")
        val viewModel = viewModel()
        viewModel.text(ad)

        viewModel.save()
        advanceUntilIdle()

        assertEquals("Paste the ad first.", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.saving)
        assertFalse(viewModel.done.value)
    }

    @Test
    fun refusalWithoutWordsSaysAddFailed() = runTest(rule.dispatcher) {
        api.addError = refusal(null)
        val viewModel = viewModel()
        viewModel.text(ad)

        viewModel.save()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.error)
        assertEquals(R.string.add_failed, viewModel.uiState.value.errorRes)
    }

    @Test
    fun networkFailureShowsAddFailed() = runTest(rule.dispatcher) {
        api.addError = IOException("no route to host")
        val viewModel = viewModel()
        viewModel.text(ad)

        viewModel.save()
        advanceUntilIdle()

        assertEquals(R.string.add_failed, viewModel.uiState.value.errorRes)
        assertFalse(viewModel.done.value)
    }

    @Test
    fun typingClearsTheError() = runTest(rule.dispatcher) {
        api.addError = IOException("no route to host")
        val viewModel = viewModel()
        viewModel.text(ad)
        viewModel.save()
        advanceUntilIdle()

        viewModel.text(ad + "!")

        assertNull(viewModel.uiState.value.errorRes)
    }

    @Test
    fun pasteAddsToTheEnd() = runTest(rule.dispatcher) {
        val viewModel = viewModel()
        viewModel.paste("First part")
        viewModel.paste("second part")

        assertEquals("First part\nsecond part", viewModel.uiState.value.text)
    }

    @Test
    fun textSurvivesTheSavedState() = runTest(rule.dispatcher) {
        viewModel().apply {
            text(ad)
            link("https://example.com/ad/1")
        }

        val again = viewModel() // the phone turned: a new ViewModel, the same saved state

        assertEquals(ad, again.uiState.value.text)
        assertEquals("https://example.com/ad/1", again.uiState.value.link)
    }

    @Test
    fun aHugePasteIsNotKeptInTheSavedState() = runTest(rule.dispatcher) {
        // Android's saved state holds about 1 MB: a whole web page pasted would crash the
        // app when it goes to the background. Such a paste can't be saved anyway.
        val huge = "a".repeat(MAX_SAVED_CHARS + 1)
        viewModel().text(huge)

        assertNull(savedState.get<String>("text"))
        assertEquals("", viewModel().uiState.value.text)
    }
}
