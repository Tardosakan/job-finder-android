package io.github.tardosakan.jobfinder.files

import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.CvState
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which saved jobs' CVs the file picker lists, and under which names. */
class PickerFilesTest {
    private fun job(
        id: Long,
        stage: Stage,
        cv: CvStage,
        name: String? = "Junior SOC Analyst - Minta Kft.pdf"
    ) = SavedJob(
        decisionId = id,
        postingId = id + 100,
        title = "Junior SOC Analyst",
        meta = "",
        score = 0,
        stage = stage,
        applied = null,
        url = "https://example.com/ad/$id",
        cv = CvState(
            cv,
            tailoredId = id + 10,
            pdfName = if (cv ==
                CvStage.APPROVED
            ) {
                name
            } else {
                null
            },
            pdfSize = if (cv == CvStage.APPROVED) 2345L else null,
            approvedAt = if (cv == CvStage.APPROVED) "2025-10-28T09:00:00+00:00" else null
        )
    )

    @Test
    fun onlyApprovedAndOpen() {
        val saved = listOf(
            job(1, Stage.OPEN, CvStage.APPROVED),
            job(2, Stage.APPLIED, CvStage.APPROVED),
            job(3, Stage.CLOSED, CvStage.APPROVED),
            job(4, Stage.OPEN, CvStage.READY),
            job(5, Stage.OPEN, CvStage.RENDERING)
        )

        assertEquals(listOf(11L), pickerFiles(saved).map { it.tailoredId })
    }

    @Test
    fun nameAsTheServerSendsIt() {
        val file = pickerFiles(listOf(job(1, Stage.OPEN, CvStage.APPROVED))).single()
        assertEquals("Junior SOC Analyst - Minta Kft.pdf", file.name)
    }

    @Test
    fun jobTitleAsSummary() {
        val file = pickerFiles(listOf(job(1, Stage.OPEN, CvStage.APPROVED))).single()
        assertEquals("Junior SOC Analyst", file.summary)
    }

    @Test
    fun sizeAsTheServerSendsIt() {
        val file = pickerFiles(listOf(job(1, Stage.OPEN, CvStage.APPROVED))).single()
        assertEquals(2345L, file.size)
    }

    @Test
    fun approvalTimeAsModified() {
        val file = pickerFiles(listOf(job(1, Stage.OPEN, CvStage.APPROVED))).single()
        assertEquals(1_761_642_000_000L, file.modified)
    }

    @Test
    fun epochMillisToleratesBadInput() {
        assertEquals(null, epochMillis(null))
        assertEquals(null, epochMillis("yesterday"))
        assertEquals(0L, epochMillis("1970-01-01T01:00:00+01:00"))
    }
}
