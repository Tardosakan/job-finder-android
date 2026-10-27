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
     * @property notice what the snackbar says once; the screen reports it shown, then it goes.
     * @property more jobs to decide that the server did not send (past its cap); see [toDecide].
     * @property hidden today's jobs the filters hide (the empty Feed says how many).
     * @property runInProgress today's run is still going: no "That's all for today" yet.
     */
    data class Ready(
        val jobs: List<Job>,
        val refreshing: Boolean = false,
        val refreshFailed: Boolean = false,
        val notice: Notice? = null,
        val more: Int = 0,
        val hidden: Int = 0,
        val runInProgress: Boolean = false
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

/** What happened to a decision or an Undo, for the snackbar. */
enum class Notice {
    /** Saved as Interested; the snackbar offers Undo. */
    Liked,

    /** Saved as Not for me; the snackbar offers Undo. */
    Passed,

    /** The job left the feed before the save (404); its row stays gone. */
    Gone,

    /** The server refused the save (409: already decided, or today's run reads it). */
    Refused,

    /** The save failed (no network, a server error); the row is back. */
    SaveFailed,

    /** Undo refused (409): only the latest decision can be undone. */
    UndoRefused,

    /** Undo failed (no network, a server error); the row stays gone. */
    UndoFailed
}

/**
 * This list with [job] back at [index] (where its row was before a decision removed it).
 *
 * The list may have changed since: when a job with [job]'s id is already in it (a refresh
 * brought it back), the list stays as it is; when [index] is past the end (the list got
 * shorter), [job] goes last.
 */
fun List<Job>.putBack(job: Job, index: Int): List<Job> {
    if (any { it.id == job.id }) return this
    return toMutableList().apply { add(index.coerceAtMost(size), job) }
}

/** All the jobs to decide, also those not sent: a decision lowers it, its Undo raises it. */
fun FeedUiState.Ready.toDecide(): Int = jobs.size + more

/**
 * Whether the Feed shows "That's all for today": nothing left to decide, and the run is done.
 * While it is still going, the status banner says so instead (the web does the same).
 */
fun FeedUiState.Ready.showsDone(): Boolean = jobs.isEmpty() && more == 0 && !runInProgress

/**
 * Whether a job may be decided now: only with the Feed's rows on screen. After Android
 * restarts the app on a job's detail, the Feed may still be loading (or have failed).
 */
fun FeedUiState.canDecide(): Boolean = this is FeedUiState.Ready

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
