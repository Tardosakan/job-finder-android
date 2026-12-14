package io.github.tardosakan.jobfinder.ui.saved

import io.github.tardosakan.jobfinder.model.ApplyRoute
import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.CvState
import io.github.tardosakan.jobfinder.model.Reading
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The apply queue: ready jobs first, the quickest route first, the rest as they came. */
class ApplyQueueTest {
    private fun job(
        id: Long,
        route: ApplyRoute = ApplyRoute.FORM,
        cv: CvStage = CvStage.APPROVED,
        stage: Stage = Stage.OPEN
    ) = SavedJob(
        id,
        100 + id,
        "Job $id",
        "",
        0,
        stage,
        null,
        "https://example.com/$id",
        CvState(cv, tailoredId = id),
        route = route
    )

    @Test
    fun readyJobsComeFirstEmailThenQuickThenForm() {
        val form = job(1, ApplyRoute.FORM)
        val notReady = job(2, ApplyRoute.EMAIL, cv = CvStage.READY)
        val quick = job(3, ApplyRoute.QUICK)
        val email = job(4, ApplyRoute.EMAIL)

        assertEquals(
            listOf(email, quick, form, notReady),
            applyQueue(listOf(form, notReady, quick, email))
        )
    }

    @Test
    fun theOrderStaysWithinARoute() {
        val a = job(1, ApplyRoute.QUICK)
        val b = job(2, ApplyRoute.EMAIL)
        val c = job(3, ApplyRoute.QUICK)
        val d = job(4, ApplyRoute.EMAIL)

        assertEquals(listOf(b, d, a, c), applyQueue(listOf(a, b, c, d)))
    }

    @Test
    fun theOthersKeepTheirOrder() {
        val none = job(1, cv = CvStage.NONE)
        val closed = job(2, ApplyRoute.EMAIL, stage = Stage.CLOSED)
        val making = job(3, cv = CvStage.MAKING)

        assertEquals(listOf(none, closed, making), applyQueue(listOf(none, closed, making)))
    }

    @Test
    fun readyMeansOpenReadAndApproved() {
        assertTrue(job(1).readyToApply())
        assertTrue(job(2, cv = CvStage.SENT).readyToApply())
        assertFalse(job(3, cv = CvStage.READY).readyToApply())
        assertFalse(job(4, stage = Stage.CLOSED).readyToApply())
        assertFalse(job(5).copy(reading = Reading.READING).readyToApply())
    }

    @Test
    fun toApplyIsTheQueue() {
        val form = job(1, ApplyRoute.FORM)
        val email = job(2, ApplyRoute.EMAIL)
        val applied = job(3, ApplyRoute.EMAIL, stage = Stage.APPLIED)

        assertEquals(listOf(email, form), SavedTab.TO_APPLY.jobsOf(listOf(form, email, applied)))
    }
}
