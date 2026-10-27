package io.github.tardosakan.jobfinder.ui.status

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.model.Status
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * The latest run, for the Feed, Saved and Me: made in the Activity's store (as the Feed's
 * ViewModel), so all three read the same one. It loads once here, then again on [refresh]
 * (the Feed's pull, opening Saved or Me).
 *
 * A failed load shows no error: the screen's own load says when the Asus can't be reached.
 * It keeps what [status] had, or `null`, so the app never says "No run yet" when it doesn't
 * know.
 *
 * @param repository `null`: no usable server address; [status] stays `null`.
 * @param errorLog told about each failure (the app writes it to Logcat).
 */
@HiltViewModel
class StatusViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    private val state = MutableStateFlow<Status?>(null)

    /** `null` until the server first answers. */
    val status: StateFlow<Status?> = state.asStateFlow()

    private var loading: Job? = null

    init {
        refresh()
    }

    /** Asks the server again; does nothing while a load runs or with no server. */
    fun refresh() {
        if (repository == null || loading?.isActive == true) return
        loading = viewModelScope.launch {
            try {
                state.value = repository.status()
            } catch (e: IOException) {
                errorLog.log("Couldn't load the run status", e)
            } catch (e: HttpException) {
                errorLog.log("Couldn't load the run status", e)
            } catch (e: SerializationException) {
                errorLog.log("Couldn't load the run status", e)
            }
        }
    }
}
