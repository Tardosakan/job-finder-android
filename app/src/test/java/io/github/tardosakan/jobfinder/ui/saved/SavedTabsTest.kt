package io.github.tardosakan.jobfinder.ui.saved

import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Test

/** Saved's two tabs (the author's pick, 2026-11-19, as LinkedIn's "My jobs"). */
class SavedTabsTest {
    private fun job(id: Long, stage: Stage, applied: String? = null) =
        SavedJob(id, 100 + id, "Job $id", "", 0, stage, applied, "https://example.com/$id")

    private val a = job(1, Stage.OPEN)
    private val b = job(2, Stage.APPLIED, "Applied 22 Oct")
    private val c = job(3, Stage.CLOSED)
    private val d = job(4, Stage.APPLIED, "Applied 20 Oct")

    @Test
    fun toApplyHoldsTheOpenAndTheClosedInTheServersOrder() {
        assertEquals(listOf(a, c), SavedTab.TO_APPLY.jobsOf(listOf(a, b, c, d)))
    }

    @Test
    fun appliedHoldsTheAppliedInTheServersOrder() {
        assertEquals(listOf(b, d), SavedTab.APPLIED.jobsOf(listOf(a, b, c, d)))
    }

    @Test
    fun toApplyComesFirst() {
        assertEquals(listOf(SavedTab.TO_APPLY, SavedTab.APPLIED), SavedTab.entries)
    }
}
