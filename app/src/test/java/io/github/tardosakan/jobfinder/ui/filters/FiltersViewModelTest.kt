package io.github.tardosakan.jobfinder.ui.filters

import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.FakeFeedApi
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.FiltersDto
import io.github.tardosakan.jobfinder.data.network.FormDto
import io.github.tardosakan.jobfinder.data.refusal
import io.github.tardosakan.jobfinder.data.toForm
import io.github.tardosakan.jobfinder.model.FilterForm
import io.github.tardosakan.jobfinder.model.FilterState
import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.model.Level
import io.github.tardosakan.jobfinder.ui.feed.Problem
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Filters: loading, refreshing, failing (the same shape as Saved), and each form change. */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle: still marked experimental
class FiltersViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    // A made-up form.
    private val formDto = FormDto(
        places = listOf("Szeged"),
        remoteOk = false,
        level = "junior",
        maxYears = 3,
        languages = listOf("english"),
        hideTitles = listOf("senior"),
        hideStudents = false,
        studentWords = listOf("intern")
    )

    private fun dto(hidden: Int, state: String = "confirmed") = FiltersDto(hidden, state, formDto)

    private fun filters(hidden: Int, state: FilterState = FilterState.CONFIRMED) =
        Filters(hidden, state, formDto.toForm())

    private val api = FakeFeedApi(filters = dto(9))
    private val errors = mutableListOf<Exception>()

    private fun TestScope.loaded(): FiltersViewModel {
        val viewModel = FiltersViewModel(FeedRepository(api)) { _, e -> errors += e }
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.ready(viewModel: FiltersViewModel): FiltersUiState.Ready {
        advanceUntilIdle()
        return viewModel.uiState.value as FiltersUiState.Ready
    }

    private fun TestScope.form(viewModel: FiltersViewModel): FilterForm =
        ready(viewModel).filters.form

    @Test
    fun loadingThenReady() = runTest(rule.dispatcher) {
        val viewModel = FiltersViewModel(FeedRepository(api))
        assertEquals(FiltersUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(FiltersUiState.Ready(filters(9)), viewModel.uiState.value)
    }

    @Test
    fun aFailedFirstLoadIsAnError() = runTest(rule.dispatcher) {
        api.error = IOException("Tailscale off")
        assertEquals(FiltersUiState.Error(Problem.LoadFailed), loaded().uiState.value)
        assertEquals(1, errors.size)
    }

    @Test
    fun aRefreshTakesTheNewFilters() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.filters = dto(12)
        viewModel.refresh()
        assertEquals(FiltersUiState.Ready(filters(9), refreshing = true), viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(FiltersUiState.Ready(filters(12)), viewModel.uiState.value)
    }

    @Test
    fun aFailedRefreshKeepsTheForm() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.error = IOException("Tailscale off")
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(
            FiltersUiState.Ready(filters(9), refreshFailed = true),
            viewModel.uiState.value
        )
    }

    @Test
    fun noServerIsAnErrorAtOnce() = runTest(rule.dispatcher) {
        val viewModel = FiltersViewModel(repository = null)
        assertEquals(FiltersUiState.Error(Problem.NoServer), viewModel.uiState.value)
    }

    @Test
    fun aSecondVisitStartsWithTheLastFilters() = runTest(rule.dispatcher) {
        val repository = FeedRepository(api)
        FiltersViewModel(repository)
        advanceUntilIdle()
        api.filters = dto(4)
        val again = FiltersViewModel(repository)
        assertEquals(FiltersUiState.Ready(filters(9)), again.uiState.value)
        advanceUntilIdle()
        assertEquals(FiltersUiState.Ready(filters(4)), again.uiState.value)
    }

    @Test
    fun addingAChipSendsTheWholeFormAndShowsTheAnswer() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.addChip(ChipList.PLACES, "  Hódmező   vásárhely ")
        assertEquals(listOf("Szeged", "Hódmező vásárhely"), form(viewModel).places)
        assertEquals(
            listOf(formDto.copy(places = listOf("Szeged", "Hódmező vásárhely"))),
            api.savedForms
        )
    }

    @Test
    fun eachChipListGoesToItsOwnField() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.addChip(ChipList.LANGUAGES, "angol")
        advanceUntilIdle()
        viewModel.addChip(ChipList.HIDE_TITLES, "raktár")
        val form = form(viewModel)
        assertEquals(listOf("english", "angol"), form.languages)
        assertEquals(listOf("senior", "raktár"), form.hideTitles)
        assertEquals(listOf("Szeged"), form.places)
    }

    @Test
    fun aBlankOrRepeatedChipSendsNothing() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.addChip(ChipList.PLACES, "   ")
        viewModel.addChip(ChipList.PLACES, "szeged")
        advanceUntilIdle()
        assertTrue(api.savedForms.isEmpty())
    }

    @Test
    fun removingTheLastChipIsAllowed() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.removeChip(ChipList.HIDE_TITLES, "senior")
        assertEquals(emptyList<String>(), form(viewModel).hideTitles)
        viewModel.removeChip(ChipList.HIDE_TITLES, "not there")
        advanceUntilIdle()
        assertEquals(1, api.savedForms.size)
    }

    @Test
    fun remoteToggles() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.setRemoteOk(false) // already off: nothing to send
        advanceUntilIdle()
        assertTrue(api.savedForms.isEmpty())
        viewModel.setRemoteOk(true)
        assertEquals(true, form(viewModel).remoteOk)
    }

    @Test
    fun studentJobsToggleAndKeepTheirWords() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.setHideStudents(false) // already off: nothing to send
        advanceUntilIdle()
        assertTrue(api.savedForms.isEmpty())
        viewModel.setHideStudents(true)
        advanceUntilIdle()
        viewModel.addChip(ChipList.STUDENT_WORDS, "stage")
        advanceUntilIdle()
        viewModel.setHideStudents(false)
        advanceUntilIdle()
        assertEquals(listOf(true, true, false), api.savedForms.map { it.hideStudents })
        assertEquals(listOf("intern", "stage"), form(viewModel).studentWords)
        assertEquals(listOf("senior"), form(viewModel).hideTitles)
    }

    @Test
    fun pickingALevel() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        // Junior is picked: Entry joins it; the years stay.
        viewModel.pickLevel(Level.ENTRY)
        assertEquals(
            FilterForm(level = Level.ENTRY_JUNIOR, maxYears = 3),
            form(viewModel).levelOnly()
        )
        // Junior again: out of the pair, Entry stays.
        viewModel.pickLevel(Level.JUNIOR)
        assertEquals(FilterForm(level = Level.ENTRY, maxYears = 3), form(viewModel).levelOnly())
        // Medior has no years line: the limit goes with it.
        viewModel.pickLevel(Level.MEDIOR)
        assertEquals(FilterForm(level = Level.MEDIOR), form(viewModel).levelOnly())
        // The picked one again: no level at all.
        viewModel.pickLevel(Level.MEDIOR)
        assertEquals(FilterForm(), form(viewModel).levelOnly())
    }

    @Test
    fun changingTheYears() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        viewModel.setMaxYears(3) // as it is
        advanceUntilIdle()
        assertTrue(api.savedForms.isEmpty())
        viewModel.setMaxYears(5)
        assertEquals(5, form(viewModel).maxYears)
        viewModel.setMaxYears(null)
        assertEquals(null, form(viewModel).maxYears)
        assertEquals(listOf(5, null), api.savedForms.map { it.maxYears })
    }

    @Test
    fun aFailedSaveKeepsTheOldFormAndSaysWhere() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.formError = IOException("Tailscale off")
        viewModel.addChip(ChipList.HIDE_TITLES, "raktár")
        assertEquals(
            FiltersUiState.Ready(filters(9), saveFailed = SaveFailed(FormSection.HIDE_TITLES)),
            ready(viewModel)
        )
        assertEquals(1, errors.size)
    }

    @Test
    fun aRefusalShowsTheServersWords() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val words = "Check the filters: unknown place: 'Debrecenn'."
        api.formError = refusal(422, words)
        viewModel.addChip(ChipList.PLACES, "Debrecenn")
        assertEquals(SaveFailed(FormSection.WHERE, words), ready(viewModel).saveFailed)
        assertEquals(listOf("Szeged"), form(viewModel).places)
    }

    @Test
    fun theNextChangeClearsTheFailure() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        api.formError = IOException("Tailscale off")
        viewModel.setRemoteOk(true)
        advanceUntilIdle()
        api.formError = null
        viewModel.setRemoteOk(true)
        assertEquals(null, ready(viewModel).saveFailed)
    }

    @Test
    fun aSecondChangeWaitsForTheFirst() = runTest(rule.dispatcher) {
        val viewModel = loaded()
        val gate = CompletableDeferred<Unit>()
        api.formGate = gate
        viewModel.addChip(ChipList.PLACES, "Makó")
        advanceUntilIdle()
        assertTrue(ready(viewModel).saving)
        viewModel.setRemoteOk(true)
        gate.complete(Unit)
        assertEquals(FilterForm(places = listOf("Szeged", "Makó")), form(viewModel).whereOnly())
        assertEquals(1, api.savedForms.size)
    }

    @Test
    fun aSaveOnAnEmptyFormConfirmsIt() = runTest(rule.dispatcher) {
        api.filters = dto(0, state = "empty")
        val viewModel = loaded()
        viewModel.setRemoteOk(true)
        assertEquals(FilterState.CONFIRMED, ready(viewModel).filters.state)
    }

    @Test
    fun looksRightConfirms() = runTest(rule.dispatcher) {
        api.filters = dto(9, state = "filled")
        val viewModel = loaded()
        viewModel.confirm()
        assertEquals(FiltersUiState.Ready(filters(9)), ready(viewModel))
        assertEquals(1, api.confirms)
    }

    @Test
    fun aFailedLooksRightKeepsTheBanner() = runTest(rule.dispatcher) {
        api.filters = dto(9, state = "filled")
        val viewModel = loaded()
        api.formError = IOException("Tailscale off")
        viewModel.confirm()
        assertEquals(
            FiltersUiState.Ready(
                filters(9, FilterState.FILLED),
                saveFailed = SaveFailed(FormSection.CHECK)
            ),
            ready(viewModel)
        )
    }

    private fun FilterForm.levelOnly() = FilterForm(level = level, maxYears = maxYears)

    private fun FilterForm.whereOnly() = FilterForm(places = places, remoteOk = remoteOk)
}
