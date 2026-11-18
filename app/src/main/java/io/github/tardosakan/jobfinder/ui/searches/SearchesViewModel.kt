package io.github.tardosakan.jobfinder.ui.searches

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.network.JobDto
import io.github.tardosakan.jobfinder.data.network.JobListItemDto
import io.github.tardosakan.jobfinder.data.network.MyJobsDto
import io.github.tardosakan.jobfinder.data.problemText
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * My searches.
 *
 * @property jobs the account's jobs, as the server keeps them (names in its language).
 * @property typed what is typed in the box.
 * @property suggestions the list's jobs [typed] may mean (not those already picked).
 * @property saving a pick or remove is on its way (taps are off meanwhile).
 * @property problem the server's own words for a refusal (in the account's language).
 * @property failed the last change didn't reach the server.
 * @property added a job was picked: its first ads come after the next morning run.
 * @property unreachable the jobs or the list couldn't be loaded.
 */
data class SearchesUiState(
    val loading: Boolean = true,
    val jobs: List<JobDto> = emptyList(),
    val typed: String = "",
    val suggestions: List<JobListItemDto> = emptyList(),
    val saving: Boolean = false,
    val problem: String? = null,
    val failed: Boolean = false,
    val added: Boolean = false,
    val unreachable: Boolean = false
) {
    /** Something is typed and no job of the list starts like it. */
    val noMatch: Boolean get() = !loading && plainWords(typed).isNotEmpty() && suggestions.isEmpty()
}

/** The account's jobs, picked from the built-in list: list, pick, remove (the server checks each). */
@HiltViewModel
class SearchesViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    private val state =
        MutableStateFlow(
            SearchesUiState(
                loading = repository != null,
                unreachable =
                    repository == null
            )
        )
    val uiState: StateFlow<SearchesUiState> = state.asStateFlow()
    private var list: List<JobListItemDto> = emptyList()

    init {
        load()
    }

    private fun load() {
        if (repository == null) return
        viewModelScope.launch {
            try {
                val mine = repository.searches()
                list = repository.jobList()
                show(mine)
            } catch (e: IOException) {
                loadFailed(e)
            } catch (e: HttpException) {
                loadFailed(e)
            } catch (e: SerializationException) {
                loadFailed(e)
            }
        }
    }

    private fun loadFailed(e: Exception) {
        errorLog.log("Couldn't load the searches", e)
        state.update { it.copy(loading = false, unreachable = true) }
    }

    /** What is typed: the suggestions follow it. */
    fun setTyped(text: String) = state.update {
        it.copy(typed = text, suggestions = suggestionsFor(text, it.jobs), problem = null)
    }

    /** Picks job [id] of the list; nothing while another change is on its way. */
    fun pick(id: String) {
        if (repository == null || state.value.saving) return
        change(adding = true) { repository.pickJob(id) }
    }

    /** The keyboard's Done: picks the first suggestion; with none, nothing is sent. */
    fun pickFirst() {
        state.value.suggestions.firstOrNull()?.let { pick(it.id) }
    }

    /** Removes job [id]. */
    fun remove(id: String) {
        if (repository == null || state.value.saving) return
        change(adding = false) { repository.removeJob(id) }
    }

    private fun change(adding: Boolean, call: suspend () -> MyJobsDto) {
        state.update { it.copy(saving = true, problem = null, failed = false) }
        viewModelScope.launch {
            try {
                show(call())
                if (adding) {
                    state.update {
                        it.copy(typed = "", suggestions = emptyList(), added = true)
                    }
                }
            } catch (e: HttpException) {
                if (!adding && e.code() == 404 && reloaded()) return@launch
                errorLog.log("The server refused a job change", e)
                val words = problemText(e)
                state.update {
                    it.copy(saving = false, problem = words, failed = words == null, added = false)
                }
            } catch (e: IOException) {
                errorLog.log("Couldn't save a job change", e)
                state.update { it.copy(saving = false, failed = true, added = false) }
            } catch (e: SerializationException) {
                errorLog.log("Couldn't read the jobs", e)
                state.update { it.copy(saving = false, failed = true) }
            }
        }
    }

    /**
     * A remove's 404: the job was already removed (on another phone). Shows the list as
     * it is now; false when that can't be read either (the refusal shows then).
     */
    private suspend fun reloaded(): Boolean {
        val repository = repository ?: return false
        return try {
            show(repository.searches())
            true
        } catch (e: IOException) {
            false
        } catch (e: HttpException) {
            false
        } catch (e: SerializationException) {
            false
        }
    }

    private fun suggestionsFor(text: String, mine: List<JobDto>) =
        suggest(list, text, skip = mine.map { it.id }.toSet())

    private fun show(answer: MyJobsDto) = state.update {
        it.copy(
            loading = false,
            saving = false,
            jobs = answer.jobs,
            suggestions = suggestionsFor(it.typed, answer.jobs)
        )
    }
}
