package io.github.tardosakan.jobfinder.ui.filters

import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.ui.feed.Problem

/** What the Filters screen shows: exactly one of these at a time. */
sealed interface FiltersUiState {
    /** The first load is running; nothing to show yet. */
    data object Loading : FiltersUiState

    /**
     * The form is here.
     *
     * @property refreshing a refresh is running; the form stays on screen meanwhile.
     * @property refreshFailed the last refresh failed; this is the form from before.
     * @property saving a change is being saved; no other change meanwhile.
     * @property saveFailed the last change wasn't saved, and where; the form is as before.
     */
    data class Ready(
        val filters: Filters,
        val refreshing: Boolean = false,
        val refreshFailed: Boolean = false,
        val saving: Boolean = false,
        val saveFailed: SaveFailed? = null
    ) : FiltersUiState

    /** Nothing to show, and why (the same reasons as the Feed's). */
    data class Error(val problem: Problem) : FiltersUiState
}

/** The parts of the Filters screen, in their order; a failed save is shown under its part. */
enum class FormSection {
    /** The "Filled in from your CV" banner and its "Looks right" button. */
    CHECK,
    WHERE,
    LEVEL,
    LANGUAGES,
    HIDE_TITLES,
    STUDENTS
}

/** The form's four chip lists, each in its [section]. */
enum class ChipList(val section: FormSection) {
    PLACES(FormSection.WHERE),
    LANGUAGES(FormSection.LANGUAGES),
    HIDE_TITLES(FormSection.HIDE_TITLES),
    STUDENT_WORDS(FormSection.STUDENTS)
}

/**
 * A change that wasn't saved: in which [section], and the server's words for why
 * ([problem], e.g. an unknown place); `null` when the server wasn't reached.
 */
data class SaveFailed(val section: FormSection, val problem: String? = null)
