package io.github.tardosakan.jobfinder.ui.detail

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
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * Loads one job ([id]) and holds what its detail screen shows ([uiState]). Like the Feed's,
 * it lives as long as its screen is on the back stack, also across a turn of the phone.
 *
 * @param repository `null`: no usable server address; the state stays [DetailProblem.LoadFailed].
 * @param logError told about each failed load, except a job that is gone (that's no fault).
 */
class JobDetailViewModel(
    private val id: Long,
    private val repository: FeedRepository?,
    private val logError: (Exception) -> Unit = {}
) : ViewModel() {
    private val state = MutableStateFlow(initialState(repository))
    val uiState: StateFlow<JobDetailUiState> = state.asStateFlow()

    private var loading: Job? = null

    init {
        retry()
    }

    /** Loads the job (again); does nothing while a load runs or with no server. */
    fun retry() {
        if (repository == null || loading?.isActive == true) return
        state.value = JobDetailUiState.Loading
        loading = viewModelScope.launch {
            // Only these three: a CancellationException (the ViewModel is gone) must go on.
            try {
                state.value = JobDetailUiState.Ready(repository.job(id))
            } catch (e: IOException) {
                failed(e)
            } catch (e: HttpException) {
                failed(e)
            } catch (e: SerializationException) {
                failed(e)
            }
        }
    }

    private fun failed(e: Exception) {
        val problem = problemOf(e)
        if (problem != DetailProblem.Gone) logError(e)
        state.value = JobDetailUiState.Error(problem)
    }

    companion object {
        /** Tells Android how to build a [JobDetailViewModel] for the job [id]. */
        fun factory(
            id: Long,
            repository: FeedRepository?,
            logError: (Exception) -> Unit
        ): ViewModelProvider.Factory =
            viewModelFactory { initializer { JobDetailViewModel(id, repository, logError) } }
    }
}

/** Before the first load: [JobDetailUiState.Loading], or an error with no repository. */
private fun initialState(repository: FeedRepository?): JobDetailUiState = if (repository == null) {
    JobDetailUiState.Error(DetailProblem.LoadFailed)
} else {
    JobDetailUiState.Loading
}
