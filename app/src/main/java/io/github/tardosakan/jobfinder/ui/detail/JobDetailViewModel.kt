package io.github.tardosakan.jobfinder.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * Loads one job ([id]) and holds what its detail screen shows ([uiState]). Like the Feed's,
 * it lives as long as its screen is on the back stack, also across a turn of the phone.
 *
 * Hilt makes it through [Factory]: it fills in [repository] and [errorLog], the screen
 * gives the [id] (only known when a row is tapped).
 *
 * @param repository `null`: no usable server address; the state stays [DetailProblem.LoadFailed].
 * @param errorLog told about each failed load, except a job that is gone (that's no fault).
 */
@HiltViewModel(assistedFactory = JobDetailViewModel.Factory::class)
class JobDetailViewModel @AssistedInject constructor(
    @Assisted private val id: Long,
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    // A job seen before shows at once while it loads afresh.
    private val state =
        MutableStateFlow(
            repository?.lastJob(id)?.let {
                JobDetailUiState.Ready(it)
            } ?: initialState(repository)
        )
    val uiState: StateFlow<JobDetailUiState> = state.asStateFlow()

    private var loading: Job? = null

    init {
        retry()
    }

    /** Loads the job (again); does nothing while a load runs or with no server. */
    fun retry() {
        if (repository == null || loading?.isActive == true) return
        val shown = state.value as? JobDetailUiState.Ready
        if (shown == null) state.value = JobDetailUiState.Loading
        loading = viewModelScope.launch {
            // Only these three: a CancellationException (the ViewModel is gone) must go on.
            try {
                state.value = JobDetailUiState.Ready(repository.job(id))
            } catch (e: IOException) {
                failed(e, shown)
            } catch (e: HttpException) {
                failed(e, shown)
            } catch (e: SerializationException) {
                failed(e, shown)
            }
        }
    }

    /** A job already [shown] stays, unless it is gone from the feed (that the screen must say). */
    private fun failed(e: Exception, shown: JobDetailUiState.Ready?) {
        val problem = problemOf(e)
        if (problem != DetailProblem.Gone) errorLog.log("Couldn't load job $id", e)
        if (shown == null || problem == DetailProblem.Gone) {
            state.value = JobDetailUiState.Error(problem)
        }
    }

    /** Makes a [JobDetailViewModel] for job [id]; Hilt writes the code behind it. */
    @AssistedFactory
    interface Factory {
        fun create(id: Long): JobDetailViewModel
    }
}

/** Before the first load: [JobDetailUiState.Loading], or an error with no repository. */
private fun initialState(repository: FeedRepository?): JobDetailUiState = if (repository == null) {
    JobDetailUiState.Error(DetailProblem.LoadFailed)
} else {
    JobDetailUiState.Loading
}
