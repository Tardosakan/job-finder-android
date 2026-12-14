package io.github.tardosakan.jobfinder.ui.saved

import androidx.annotation.StringRes
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage

/**
 * Saved's two tabs, as LinkedIn's "My jobs" (the author's pick, 2026-11-19): what is still
 * to apply to, and what was applied to, one tap apart instead of one long list.
 *
 * @property label the tab's words with its count ("To apply · 3").
 * @property empty what the tab says when it has no jobs.
 */
enum class SavedTab(@StringRes val label: Int, @StringRes val empty: Int) {
    /** Not applied yet: open, or the ad closed; the apply queue's order ([applyQueue]). */
    TO_APPLY(R.string.saved_tab_to_apply, R.string.saved_tab_to_apply_empty),

    /** Marked applied (by hand, or by the "you applied" email). */
    APPLIED(R.string.saved_group_applied, R.string.saved_tab_applied_empty);

    /**
     * This tab's jobs from [jobs]: To apply as the apply queue, Applied in the server's order
     * (it sends no applied date).
     */
    fun jobsOf(jobs: List<SavedJob>): List<SavedJob> {
        val mine = jobs.filter { (it.stage == Stage.APPLIED) == (this == APPLIED) }
        return if (this == TO_APPLY) applyQueue(mine) else mine
    }
}
