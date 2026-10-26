package io.github.tardosakan.jobfinder.ui.detail

import io.github.tardosakan.jobfinder.model.JobDetail
import retrofit2.HttpException

/** What the job's detail screen shows: exactly one of these at a time. */
sealed interface JobDetailUiState {
    /** The job is loading; nothing to show yet. */
    data object Loading : JobDetailUiState

    /** The job is here. */
    data class Ready(val job: JobDetail) : JobDetailUiState

    /** Nothing to show, and why. */
    data class Error(val problem: DetailProblem) : JobDetailUiState
}

/** Why the detail has nothing to show. */
enum class DetailProblem {
    /** The job is no longer in the feed (the server said 404): trying again can't help. */
    Gone,

    /** The load failed (no network, Tailscale off, a server error): try again. */
    LoadFailed
}

/**
 * Why loading the job failed, from the exception the load threw ([e]).
 *
 * An `HttpException` with code 404 means the server no longer has the job in its feed:
 * [DetailProblem.Gone]. Everything else is [DetailProblem.LoadFailed].
 */
fun problemOf(e: Exception): DetailProblem = when {
    e is HttpException && e.code() == 404 -> DetailProblem.Gone
    else -> DetailProblem.LoadFailed
}
