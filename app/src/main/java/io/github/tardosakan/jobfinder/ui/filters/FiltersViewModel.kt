package io.github.tardosakan.jobfinder.ui.filters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.problemText
import io.github.tardosakan.jobfinder.model.FilterForm
import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.model.Level
import io.github.tardosakan.jobfinder.model.levelAfterTap
import io.github.tardosakan.jobfinder.ui.feed.Problem
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * Loads the Filters form and holds what the screen shows ([uiState]); the same shape as
 * `SavedViewModel`. Each change (a chip added or removed, Remote, the level, the years)
 * sends the whole form at once, and the server's answer replaces it; there is no Save
 * button. One is made per visit, so each visit loads afresh (starting with the
 * repository's last filters, if any).
 *
 * @param repository `null`: no usable server address; the state stays [Problem.NoServer].
 * @param errorLog told about each failure (the app writes it to Logcat).
 */
@HiltViewModel
class FiltersViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    // A visit after the first starts with the last filters (no spinner) while they load afresh.
    private val state =
        MutableStateFlow(
            when (val last = repository?.lastFilters) {
                null -> if (repository ==
                    null
                ) {
                    FiltersUiState.Error(Problem.NoServer)
                } else {
                    FiltersUiState.Loading
                }

                else -> FiltersUiState.Ready(last)
            }
        )
    val uiState: StateFlow<FiltersUiState> = state.asStateFlow()

    private var loading: Job? = null
    private var saving: Job? = null

    init {
        refresh(quiet = true)
    }

    /**
     * Loads the form again (pull to refresh); does nothing while a load runs or with no server.
     * A [quiet] load (opening the screen with the last filters) shows no spinner.
     */
    fun refresh(quiet: Boolean = false) {
        if (repository == null || loading?.isActive == true) return
        state.update {
            if (it is FiltersUiState.Ready) {
                if (quiet) it else it.copy(refreshing = true, refreshFailed = false)
            } else {
                FiltersUiState.Loading
            }
        }
        loading = viewModelScope.launch {
            try {
                state.value = FiltersUiState.Ready(repository.filters())
            } catch (e: IOException) {
                loadFailed(e)
            } catch (e: HttpException) {
                loadFailed(e)
            } catch (e: SerializationException) {
                loadFailed(e)
            }
        }
    }

    /**
     * Adds [text] (its spaces tidied) at the end of [list]. Does nothing for a blank text or
     * one already in the list (in any case); the server checks the rest (an unknown place…).
     */
    fun addChip(list: ChipList, text: String) {
        val clean = text.trim().replace(Regex("\\s+"), " ")
        val form = form() ?: return
        val chips = form.chips(list)
        if (clean.isEmpty() || chips.any { it.equals(clean, ignoreCase = true) }) return
        saveForm(form.withChips(list, chips + clean), list.section)
    }

    /** Removes [text] from [list]; any chip can go, the last one too. */
    fun removeChip(list: ChipList, text: String) {
        val form = form() ?: return
        val chips = form.chips(list)
        if (text !in chips) return
        saveForm(form.withChips(list, chips - text), list.section)
    }

    /** The "Remote is OK" switch. */
    fun setRemoteOk(on: Boolean) {
        val form = form() ?: return
        if (form.remoteOk != on) saveForm(form.copy(remoteOk = on), FormSection.WHERE)
    }

    /** The "Hide student jobs and internships" switch; its words stay when it goes off. */
    fun setHideStudents(on: Boolean) {
        val form = form() ?: return
        if (form.hideStudents != on) saveForm(form.copy(hideStudents = on), FormSection.STUDENTS)
    }

    /**
     * A tap on the [level] button ([levelAfterTap]: the picked one unpicks, Entry and Junior
     * go together). Medior and Senior drop the years limit (the server would too).
     */
    fun pickLevel(level: Level) {
        val form = form() ?: return
        val picked = levelAfterTap(form.level, level)
        val years = form.maxYears.takeIf { picked?.asksYears == true }
        saveForm(form.copy(level = picked, maxYears = years), FormSection.LEVEL)
    }

    /** "Hide jobs that ask for [years]+ years"; `null`: no limit. The server checks the range. */
    fun setMaxYears(years: Int?) {
        val form = form() ?: return
        if (form.maxYears != years) saveForm(form.copy(maxYears = years), FormSection.LEVEL)
    }

    /** "Looks right": the form filled in from the CV is checked; its banner goes. */
    fun confirm() {
        if (form() == null) return
        save(FormSection.CHECK) { it.confirmFilters() }
    }

    private fun form(): FilterForm? = (state.value as? FiltersUiState.Ready)?.filters?.form

    private fun saveForm(form: FilterForm, section: FormSection) =
        save(section) { it.saveForm(form) }

    /** Runs [call] unless a change is being saved; its answer replaces the filters. */
    private fun save(section: FormSection, call: suspend (FeedRepository) -> Filters) {
        if (repository == null || saving?.isActive == true) return
        loading?.cancel() // a load that started before the save would bring back the old form
        state.update {
            if (it is FiltersUiState.Ready) {
                it.copy(refreshing = false, saving = true, saveFailed = null)
            } else {
                it
            }
        }
        saving = viewModelScope.launch {
            try {
                val saved = call(repository)
                state.update {
                    if (it is FiltersUiState.Ready) {
                        it.copy(filters = saved, refreshing = false, saving = false)
                    } else {
                        FiltersUiState.Ready(saved)
                    }
                }
            } catch (e: IOException) {
                saveFailed(e, SaveFailed(section))
            } catch (e: HttpException) {
                saveFailed(e, SaveFailed(section, problemText(e)))
            } catch (e: SerializationException) {
                saveFailed(e, SaveFailed(section))
            }
        }
    }

    private fun saveFailed(e: Exception, failed: SaveFailed) {
        errorLog.log("Couldn't save the filters", e)
        state.update {
            if (it is FiltersUiState.Ready) it.copy(saving = false, saveFailed = failed) else it
        }
    }

    private fun loadFailed(e: Exception) {
        errorLog.log("Couldn't load Filters", e)
        state.update {
            if (it is FiltersUiState.Ready) {
                it.copy(refreshing = false, refreshFailed = true)
            } else {
                FiltersUiState.Error(Problem.LoadFailed)
            }
        }
    }
}

/** The chips of [list] in this form. */
fun FilterForm.chips(list: ChipList): List<String> = when (list) {
    ChipList.PLACES -> places
    ChipList.LANGUAGES -> languages
    ChipList.HIDE_TITLES -> hideTitles
    ChipList.STUDENT_WORDS -> studentWords
}

private fun FilterForm.withChips(list: ChipList, chips: List<String>): FilterForm = when (list) {
    ChipList.PLACES -> copy(places = chips)
    ChipList.LANGUAGES -> copy(languages = chips)
    ChipList.HIDE_TITLES -> copy(hideTitles = chips)
    ChipList.STUDENT_WORDS -> copy(studentWords = chips)
}
