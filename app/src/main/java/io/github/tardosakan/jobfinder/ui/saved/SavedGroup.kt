package io.github.tardosakan.jobfinder.ui.saved

import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage

/** One headed part of Saved: the jobs still to apply to, or those applied to. */
sealed interface SavedGroup {
    val jobs: List<SavedJob>

    /** Not applied yet (open, or the ad closed). */
    data class Saved(override val jobs: List<SavedJob>) : SavedGroup

    /** Marked applied (by hand, or by the "you applied" email). */
    data class Applied(override val jobs: List<SavedJob>) : SavedGroup
}

/**
 * [jobs] as Saved, then Applied, each in the server's order (it sends no applied date to
 * sort by); a group with no jobs is left out.
 */
fun savedGroups(jobs: List<SavedJob>): List<SavedGroup> {
    val (applied, saved) = jobs.partition { it.stage == Stage.APPLIED }
    return listOfNotNull(
        SavedGroup.Saved(saved).takeIf { saved.isNotEmpty() },
        SavedGroup.Applied(applied).takeIf { applied.isNotEmpty() }
    )
}
