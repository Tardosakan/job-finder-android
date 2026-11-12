package io.github.tardosakan.jobfinder.work

import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Test

class AppliedNewsTest {
    /** Saved job [id], applied by [appliedBy] ("email", "hand", or `null`: unknown). */
    private fun job(id: Long, appliedBy: String? = "email") = SavedJob(
        decisionId = id,
        postingId = id + 100,
        title = "Job $id",
        meta = "Minta Kft. · Saved 21 Oct",
        score = 2,
        stage = Stage.APPLIED,
        applied = "Applied 12 Nov",
        url = "https://example.com/$id",
        appliedBy = appliedBy,
        company = "Minta Kft."
    )

    @Test
    fun aNewEmailMarkIsNews() =
        assertEquals(listOf(job(1)) to setOf(1L), appliedNews(true, emptySet(), listOf(job(1))))

    @Test
    fun alreadySeenIsQuiet() = assertEquals(
        emptyList<SavedJob>() to setOf(1L),
        appliedNews(true, setOf(1L), listOf(job(1)))
    )

    @Test
    fun firstLookOnlyRemembers() =
        assertEquals(emptyList<SavedJob>() to setOf(1L), appliedNews(true, null, listOf(job(1))))

    @Test
    fun handMarkIsQuiet() = assertEquals(
        emptyList<SavedJob>() to emptySet<Long>(),
        appliedNews(true, emptySet(), listOf(job(1, "hand")))
    )

    @Test
    fun oldMarkIsQuiet() = assertEquals(
        emptyList<SavedJob>() to emptySet<Long>(),
        appliedNews(true, emptySet(), listOf(job(1, null)))
    )

    @Test
    fun switchedOffRemembers() {
        val (news, remember) = appliedNews(false, emptySet(), listOf(job(1)))
        assertEquals(emptyList<SavedJob>(), news)
        assertEquals(setOf(1L), remember)
        // Switched on again: the job seen while off stays quiet.
        assertEquals(emptyList<SavedJob>(), appliedNews(true, remember, listOf(job(1))).first)
    }

    @Test
    fun twoAtOnce() = assertEquals(
        listOf(job(3), job(2)) to setOf(1L, 2L, 3L),
        appliedNews(true, setOf(1L), listOf(job(3), job(2), job(1)))
    )

    @Test
    fun aForgottenJobLeavesTheSet() =
        assertEquals(setOf(2L), appliedNews(true, setOf(1L, 2L), listOf(job(2))).second)
}
