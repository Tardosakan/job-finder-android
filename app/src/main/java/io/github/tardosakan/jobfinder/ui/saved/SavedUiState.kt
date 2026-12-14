package io.github.tardosakan.jobfinder.ui.saved

import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.ui.feed.Problem

/** What the Saved screen shows: exactly one of these at a time. */
sealed interface SavedUiState {
    /** The first load is running; nothing to show yet. */
    data object Loading : SavedUiState

    /**
     * The saved jobs are here.
     *
     * @property refreshing a refresh is running; the jobs stay on screen meanwhile.
     * @property refreshFailed the last refresh failed; these are the jobs from before.
     * @property marking the decision ids whose Mark applied is being saved (their buttons wait).
     * @property notice what the snackbar says once; the screen reports it shown, then it goes.
     */
    data class Ready(
        val jobs: List<SavedJob>,
        val refreshing: Boolean = false,
        val refreshFailed: Boolean = false,
        val marking: Set<Long> = emptySet(),
        val notice: SavedNotice? = null
    ) : SavedUiState

    /** Nothing to show, and why (the same reasons as the Feed's). */
    data class Error(val problem: Problem) : SavedUiState
}

/** What happened to a Mark applied, a "Make CV" or an added job's action, for the snackbar. */
enum class SavedNotice {
    /** The job is no longer saved (404/409: undone in the Feed meanwhile); its row went. */
    NotSaved,

    /** The save failed (no network, a server error); the button is back. */
    MarkFailed,

    /** "Make CV" was refused or failed (no network, a CV already being made). */
    MakeCvFailed,

    /** An added job's Try again or Edit, or a Remove, failed (no network, a server error). */
    ActionFailed,

    /** Remove was refused (409): an applied job stays. */
    RemoveApplied
}

/**
 * This list with the job of decision [decisionId] marked applied: its stage becomes
 * [Stage.APPLIED] and its [SavedJob.applied] text [applied]. The other jobs stay as they
 * are, in the same order; with no job of that id (a refresh took it away), nothing changes.
 */
fun List<SavedJob>.markedApplied(decisionId: Long, applied: String): List<SavedJob> = map {
    val match = it.decisionId == decisionId
    if (match) it.copy(stage = Stage.APPLIED, applied = applied) else it
}
