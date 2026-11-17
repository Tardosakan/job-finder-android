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
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Settings → Language: the account's choice wins on load; a tap applies at once and saves. */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle
class LanguageViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    /** The app's language as Android would hold it; [applied] lists every change asked for. */
    private class FakeAppLanguage(var now: String) : AppLanguage {
        val applied = mutableListOf<String>()

        override fun current(): String = now

        override fun apply(tag: String) {
            applied += tag
            now = tag
        }
    }

    private val api =
        FakeFeedApi(
            settings = SettingsDto(cvAfterLike = true, payPeriod = "month", language = "en")
        )
    private val errors = mutableListOf<Exception>()

    private fun TestScope.loaded(app: FakeAppLanguage): LanguageViewModel {
        val viewModel = LanguageViewModel(FeedRepository(api), app) { _, e -> errors += e }
        viewModel.load()
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun loadAppliesTheAccounts() = runTest(rule.dispatcher) {
        val app = FakeAppLanguage("hu")
        val viewModel = loaded(app)
        assertEquals(listOf("en"), app.applied)
        assertEquals(LanguageUiState("en"), viewModel.uiState.value)
    }

    @Test
    fun loadSameLanguageAppliesNothing() = runTest(rule.dispatcher) {
        val app = FakeAppLanguage("en")
        loaded(app)
        assertEquals(emptyList<String>(), app.applied)
    }

    @Test
    fun chooseAppliesAtOnceAndSaves() = runTest(rule.dispatcher) {
        val app = FakeAppLanguage("en")
        val viewModel = loaded(app)
        api.settingsGate = CompletableDeferred()
        viewModel.choose("hu")
        assertEquals(listOf("hu"), app.applied) // before the answer
        assertEquals("hu", viewModel.uiState.value.language)
        api.settingsGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(LanguageUiState("hu"), viewModel.uiState.value)
        assertEquals(listOf("hu"), api.savedLanguages)
    }

    @Test
    fun chooseFailedSaysNotSavedButKeepsTheAppsLanguage() = runTest(rule.dispatcher) {
        val app = FakeAppLanguage("en")
        val viewModel = loaded(app)
        api.settingsError = IOException("no network")
        viewModel.choose("hu")
        advanceUntilIdle()
        assertEquals(LanguageUiState("hu", notSaved = true), viewModel.uiState.value)
        assertEquals("hu", app.now)
        assertEquals(1, errors.size)
    }

    @Test
    fun noServerShowsTheAppsLanguage() = runTest(rule.dispatcher) {
        val app = FakeAppLanguage("hu")
        val viewModel = LanguageViewModel(null, app) { _, e -> errors += e }
        viewModel.load()
        advanceUntilIdle()
        assertEquals(LanguageUiState("hu"), viewModel.uiState.value)
        assertEquals(emptyList<String>(), app.applied)
    }

    @Test
    fun oldServerWithoutLanguageAppliesNothing() = runTest(rule.dispatcher) {
        api.settings = SettingsDto(cvAfterLike = true, payPeriod = "month", language = null)
        val app = FakeAppLanguage("hu")
        val viewModel = loaded(app)
        assertEquals(emptyList<String>(), app.applied)
        assertEquals(LanguageUiState("hu"), viewModel.uiState.value)
    }
}
