package io.github.tardosakan.jobfinder.ui.saved

import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Test

class MarkedAppliedTest {
    private fun saved(decisionId: Long) = SavedJob(
        decisionId = decisionId,
        postingId = decisionId + 100,
        title = "Job $decisionId",
        meta = "Saved 21 Oct",
        score = 2,
        stage = Stage.OPEN,
        applied = null,
        url = "https://example.com/$decisionId"
    )

    private val a = saved(1)
    private val b = saved(2)
    private val c = saved(3)

    @Test
    fun marksTheOneRow() {
        val marked = listOf(a, b, c).markedApplied(2, "Applied 26 Oct")
        assertEquals(
            listOf(a, b.copy(stage = Stage.APPLIED, applied = "Applied 26 Oct"), c),
            marked
        )
    }

    @Test
    fun anUnknownIdChangesNothing() {
        assertEquals(listOf(a, b), listOf(a, b).markedApplied(9, "Applied 26 Oct"))
    }

    @Test
    fun anEmptyListStaysEmpty() {
        assertEquals(
            emptyList<SavedJob>(),
            emptyList<SavedJob>().markedApplied(1, "Applied 26 Oct")
        )
    }
}
