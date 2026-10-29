package io.github.tardosakan.jobfinder.ui.filters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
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
 * Loads the Filters screen's rules and holds what it shows ([uiState]); the same shape as
 * `SavedViewModel`. The job types can be changed ([addFamily], [removeFamily]): each change
 * sends the whole list, and the server's answer replaces the rules. One is made per visit,
 * so each visit loads afresh (starting with the repository's last rules, if any).
 *
 * @param repository `null`: no usable server address; the state stays [Problem.NoServer].
 * @param errorLog told about each failure (the app writes it to Logcat).
 */
@HiltViewModel
class FiltersViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    // A visit after the first starts with the last rules (no spinner) while they load afresh.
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
     * Loads the rules again (pull to refresh); does nothing while a load runs or with no server.
     * A [quiet] load (opening the screen with the last rules) shows no spinner.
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
     * Adds the job type [name] (its spaces trimmed) at the end. Does nothing for a blank
     * name, one already in the list (in any case), or while a change is being saved.
     */
    fun addFamily(name: String) {
        val clean = name.trim().replace(Regex("\\s+"), " ")
        val families = (state.value as? FiltersUiState.Ready)?.filters?.families ?: return
        if (clean.isEmpty() || families.any { it.equals(clean, ignoreCase = true) }) return
        save(families + clean)
    }

    /** Removes the job type [name]; never the last one (the server needs at least one). */
    fun removeFamily(name: String) {
        val families = (state.value as? FiltersUiState.Ready)?.filters?.families ?: return
        if (name !in families || families.size < 2) return
        save(families - name)
    }

    private fun save(families: List<String>) {
        if (repository == null || saving?.isActive == true) return
        loading?.cancel() // a load that started before the save would bring back the old list
        state.update {
            if (it is FiltersUiState.Ready) {
                it.copy(refreshing = false, saving = true, saveFailed = false)
            } else {
                it
            }
        }
        saving = viewModelScope.launch {
            try {
                val saved = repository.saveFamilies(families)
                state.update {
                    if (it is FiltersUiState.Ready) {
                        it.copy(filters = saved, refreshing = false, saving = false)
                    } else {
                        FiltersUiState.Ready(saved)
                    }
                }
            } catch (e: IOException) {
                saveFailed(e)
            } catch (e: HttpException) {
                saveFailed(e)
            } catch (e: SerializationException) {
                saveFailed(e)
            }
        }
    }

    private fun saveFailed(e: Exception) {
        errorLog.log("Couldn't save the job types", e)
        state.update {
            if (it is FiltersUiState.Ready) it.copy(saving = false, saveFailed = true) else it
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
