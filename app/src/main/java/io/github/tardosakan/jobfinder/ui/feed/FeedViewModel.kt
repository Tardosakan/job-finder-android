package io.github.tardosakan.jobfinder.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.tardosakan.jobfinder.data.FeedRepository
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * Loads the Feed and holds what the screen shows ([uiState]). Android keeps one per screen,
 * also across a turn of the phone, so the jobs are loaded once, here in `init`, not by the
 * screen.
 *
 * @param repository `null`: no usable server address; the state stays [Problem.NoServer].
 * @param logError told about each failed load (the app writes it to Logcat; tests collect it).
 */
class FeedViewModel(
    private val repository: FeedRepository?,
    private val logError: (Exception) -> Unit = {}
) : ViewModel() {
    // Changed only in here; the screen gets the read-only view below.
    private val state = MutableStateFlow(initialState(repository))
    val uiState: StateFlow<FeedUiState> = state.asStateFlow()

    private var loading: Job? = null

    init {
        refresh()
    }

    /** Loads the feed again (pull to refresh); does nothing while a load runs or with no server. */
    fun refresh() {
        if (repository == null || loading?.isActive == true) return
        state.update { startedState(it) }
        loading = viewModelScope.launch {
            // Only these three: a CancellationException (the ViewModel is gone) must go on.
            try {
                state.value = FeedUiState.Ready(repository.feed())
            } catch (e: IOException) {
                failed(e) // no network, Tailscale off, the Asus down
            } catch (e: HttpException) {
                failed(e) // the server answered with an error (403, 500…)
            } catch (e: SerializationException) {
                failed(e) // the JSON isn't what the app expects
            }
        }
    }

    private fun failed(e: Exception) {
        logError(e)
        state.update { failedState(it) }
    }

    companion object {
        /** Tells Android how to build a [FeedViewModel] (it has constructor arguments). */
        fun factory(
            repository: FeedRepository?,
            logError: (Exception) -> Unit
        ): ViewModelProvider.Factory =
            viewModelFactory { initializer { FeedViewModel(repository, logError) } }
    }
}

/** Before the first load: [FeedUiState.Loading], or [Problem.NoServer] with no repository. */
private fun initialState(repository: FeedRepository?): FeedUiState =
    if (repository == null) FeedUiState.Error(Problem.NoServer) else FeedUiState.Loading
