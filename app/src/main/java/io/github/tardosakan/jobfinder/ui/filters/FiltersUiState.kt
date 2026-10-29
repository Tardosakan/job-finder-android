package io.github.tardosakan.jobfinder.ui.filters

import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.ui.feed.Problem

/** What the Filters screen shows: exactly one of these at a time. */
sealed interface FiltersUiState {
    /** The first load is running; nothing to show yet. */
    data object Loading : FiltersUiState

    /**
     * The rules are here.
     *
     * @property refreshing a refresh is running; the rules stay on screen meanwhile.
     * @property refreshFailed the last refresh failed; these are the rules from before.
     * @property saving a change to the job types is being saved; no other change meanwhile.
     * @property saveFailed the last change wasn't saved; the job types are as before.
     */
    data class Ready(
        val filters: Filters,
        val refreshing: Boolean = false,
        val refreshFailed: Boolean = false,
        val saving: Boolean = false,
        val saveFailed: Boolean = false
    ) : FiltersUiState

    /** Nothing to show, and why (the same reasons as the Feed's). */
    data class Error(val problem: Problem) : FiltersUiState
}
