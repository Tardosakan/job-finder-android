package io.github.tardosakan.jobfinder.ui.saved

import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Test

class SavedGroupsTest {
    private fun job(id: Long, stage: Stage, applied: String? = null) =
        SavedJob(id, 100 + id, "Job $id", "", 0, stage, applied, "https://example.com/$id")

    @Test
    fun appliedJobsGoUnderApplied() {
        val a = job(1, Stage.OPEN)
        val b = job(2, Stage.APPLIED, "Applied 22 Oct")
        val c = job(3, Stage.CLOSED)
        val d = job(4, Stage.APPLIED, "Applied 20 Oct")

        assertEquals(
            listOf(SavedGroup.Saved(listOf(a, c)), SavedGroup.Applied(listOf(b, d))),
            savedGroups(listOf(a, b, c, d))
        )
    }

    @Test
    fun anEmptyGroupIsLeftOut() {
        val a = job(1, Stage.OPEN)
        val b = job(2, Stage.APPLIED, "Applied 22 Oct")

        assertEquals(listOf(SavedGroup.Saved(listOf(a))), savedGroups(listOf(a)))
        assertEquals(listOf(SavedGroup.Applied(listOf(b))), savedGroups(listOf(b)))
        assertEquals(emptyList<SavedGroup>(), savedGroups(emptyList()))
    }
}
