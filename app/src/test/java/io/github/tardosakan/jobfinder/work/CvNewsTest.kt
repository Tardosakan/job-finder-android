package io.github.tardosakan.jobfinder.work

import io.github.tardosakan.jobfinder.model.CvRequest
import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.CvState
import io.github.tardosakan.jobfinder.model.MasterCvState
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.navigation.CheckCvKey
import io.github.tardosakan.jobfinder.navigation.FeedKey
import io.github.tardosakan.jobfinder.navigation.MasterCvKey
import io.github.tardosakan.jobfinder.navigation.SavedKey
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which CV changes become a notification: each change once, never on the first look. */
class CvNewsTest {
    private fun job(stage: CvStage, text: String? = null) = SavedJob(
        decisionId = 7,
        postingId = 70,
        title = "Junior SOC Analyst",
        meta = "Minta Kft. · Saved 28 Oct",
        score = 3,
        stage = Stage.OPEN,
        applied = null,
        url = "https://example.com/ad/70",
        cv = CvState(stage, text, tailoredId = if (stage == CvStage.READY) 9 else null)
    )

    private val noMaster = MasterCvState(emptyList(), emptyList())

    private fun master(status: String, kind: String = "cv_import", message: String = "Done") =
        MasterCvState(
            emptyList(),
            listOf(
                CvRequest(
                    4,
                    kind,
                    status,
                    status in setOf("queued", "running"),
                    message
                )
            )
        )

    /** What a first look at [saved] remembers. */
    private fun seen(vararg saved: SavedJob, master: MasterCvState = noMaster) =
        cvNews(emptyMap(), saved.toList(), master).second

    @Test
    fun firstRunSaysNothing() {
        val (news, now) = cvNews(emptyMap(), listOf(job(CvStage.READY)), noMaster)

        assertEquals(emptyList<CvNews>(), news)
        assertEquals("READY", now["t:7"])
    }

    @Test
    fun readyWhenMakingBecomesReady() {
        val (news, _) = cvNews(seen(job(CvStage.MAKING)), listOf(job(CvStage.READY)), noMaster)

        assertEquals(listOf(CvNews.Ready(9, "Junior SOC Analyst")), news)
    }

    @Test
    fun readyForAJobLikedSinceTheLastLook() {
        val (news, _) = cvNews(seen(), listOf(job(CvStage.READY)), noMaster)

        assertEquals(listOf(CvNews.Ready(9, "Junior SOC Analyst")), news)
    }

    @Test
    fun failedWhenMakingBecomesFailed() {
        val refused = job(CvStage.FAILED, text = "This month's AI budget is used up.")
        val (news, _) = cvNews(seen(job(CvStage.MAKING)), listOf(refused), noMaster)

        assertEquals(
            listOf(CvNews.Failed(7, "Junior SOC Analyst", "This month's AI budget is used up.")),
            news
        )
    }

    @Test
    fun saysEachChangeOnce() {
        val before = seen(job(CvStage.MAKING))
        val (first, after) = cvNews(before, listOf(job(CvStage.READY)), noMaster)
        val (second, _) = cvNews(after, listOf(job(CvStage.READY)), noMaster)

        assertEquals(1, first.size)
        assertEquals(emptyList<CvNews>(), second)
    }

    @Test
    fun renderingToApprovedSaysNothing() {
        val (news, _) = cvNews(
            seen(job(CvStage.RENDERING)),
            listOf(job(CvStage.APPROVED)),
            noMaster
        )

        assertEquals(emptyList<CvNews>(), news)
    }

    @Test
    fun masterImportDone() {
        val (news, _) = cvNews(seen(master = master("running")), emptyList(), master("done"))

        assertEquals(listOf(CvNews.MasterRead), news)
    }

    @Test
    fun masterImportFailed() {
        val (news, _) = cvNews(
            seen(master = master("running")),
            emptyList(),
            master("failed", message = "This PDF has no text (a scan?).")
        )

        assertEquals(listOf(CvNews.MasterFailed("This PDF has no text (a scan?).")), news)
    }

    @Test
    fun tapOpensTheRightScreen() {
        assertEquals(CheckCvKey(9), openKey(OPEN_CHECK_CV, 9))
        assertEquals(MasterCvKey, openKey(OPEN_MASTER_CV, -1))
        assertEquals(SavedKey, openKey(OPEN_SAVED, -1))
        assertEquals(FeedKey, openKey(OPEN_FEED, -1))
        assertEquals(null, openKey(null, -1))
        assertEquals(null, openKey(OPEN_CHECK_CV, -1)) // no id: nothing to open
    }
}
