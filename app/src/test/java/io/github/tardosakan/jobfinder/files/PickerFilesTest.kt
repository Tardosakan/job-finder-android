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
        name: String? = "CV - Minta Kft - Junior SOC Analyst.pdf"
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
            }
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
    fun nameDropsCvPrefix() {
        val file = pickerFiles(listOf(job(1, Stage.OPEN, CvStage.APPROVED))).single()
        assertEquals("Minta Kft – Junior SOC Analyst.pdf", file.name)
    }

    @Test
    fun noCompanyNoDash() {
        val file = pickerFiles(
            listOf(job(1, Stage.OPEN, CvStage.APPROVED, "CV - - - Rendszergazda.pdf"))
        ).single()
        assertEquals("Rendszergazda.pdf", file.name)
    }
}
