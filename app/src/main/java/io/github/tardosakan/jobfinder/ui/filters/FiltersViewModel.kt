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
 * `SavedViewModel`, without anything to change (the rules are read-only). One is made per
 * visit, so each visit loads afresh.
 *
 * @param repository `null`: no usable server address; the state stays [Problem.NoServer].
 * @param errorLog told about each failure (the app writes it to Logcat).
 */
@HiltViewModel
class FiltersViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    private val state =
        MutableStateFlow<FiltersUiState>(
            if (repository ==
                null
            ) {
                FiltersUiState.Error(Problem.NoServer)
            } else {
                FiltersUiState.Loading
            }
        )
    val uiState: StateFlow<FiltersUiState> = state.asStateFlow()

    private var loading: Job? = null

    init {
        refresh()
    }

    /** Loads the rules again (pull to refresh); does nothing while a load runs or with no server. */
    fun refresh() {
        if (repository == null || loading?.isActive == true) return
        state.update {
            if (it is FiltersUiState.Ready) {
                it.copy(refreshing = true, refreshFailed = false)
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
