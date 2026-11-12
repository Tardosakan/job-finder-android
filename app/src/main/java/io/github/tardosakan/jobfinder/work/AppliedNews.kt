package io.github.tardosakan.jobfinder.work

import io.github.tardosakan.jobfinder.model.SavedJob

/**
 * The email-marked jobs to announce now, and the ids to remember for the next look.
 *
 * - [seen]: the decision ids remembered last time; `null` before the first look.
 * - The ids to remember: every job in [saved] whose `appliedBy` is "email" (seen or not,
 *   announced or not), so a job stays quiet once it was seen.
 * - The news: those jobs whose id is not in [seen]; none when [seen] is `null` (the first
 *   look only remembers) or when [on] is false.
 */
fun appliedNews(
    on: Boolean,
    seen: Set<Long>?,
    saved: List<SavedJob>
): Pair<List<SavedJob>, Set<Long>> {
    val byEmail = saved.filter { it.appliedBy == "email" }
    val ids = byEmail.map { it.decisionId }.toSet()
    if (!on || seen == null) return emptyList<SavedJob>() to ids
    return byEmail.filter { it.decisionId !in seen } to ids
}
