package io.github.tardosakan.jobfinder.ui.feed

import io.github.tardosakan.jobfinder.model.Job

/** What the Feed screen shows: exactly one of these at a time. */
sealed interface FeedUiState {
    /** The first load is running; nothing to show yet. */
    data object Loading : FeedUiState

    /**
     * The jobs are here.
     *
     * @property refreshing a refresh is running; the jobs stay on screen meanwhile.
     * @property refreshFailed the last refresh failed; these are the jobs from before.
     */
    data class Ready(
        val jobs: List<Job>,
        val refreshing: Boolean = false,
        val refreshFailed: Boolean = false
    ) : FeedUiState

    /** Nothing to show, and why. */
    data class Error(val problem: Problem) : FeedUiState
}

/** Why the Feed has nothing to show. */
enum class Problem {
    /** No usable server address in `local.properties`: refreshing can't help. */
    NoServer,

    /** The load failed (no network, Tailscale off, a server error): pull to try again. */
    LoadFailed
}

/** The state while a load runs: jobs already on screen stay, else [FeedUiState.Loading]. */
fun startedState(previous: FeedUiState): FeedUiState = when (previous) {
    is FeedUiState.Ready -> previous.copy(refreshing = true, refreshFailed = false)
    else -> FeedUiState.Loading
}

/**
 * The state after a load failed, given the state while it ran ([previous]).
 *
 * Jobs already on screen stay, marked `refreshFailed` (and no longer `refreshing`); with
 * nothing on screen it is [FeedUiState.Error] with [Problem.LoadFailed].
 */
fun failedState(previous: FeedUiState): FeedUiState = when (previous) {
    is FeedUiState.Ready -> previous.copy(refreshing = false, refreshFailed = true)
    else -> FeedUiState.Error(Problem.LoadFailed)
}
