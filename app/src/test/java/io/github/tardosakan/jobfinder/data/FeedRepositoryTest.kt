package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.DecisionInDto
import io.github.tardosakan.jobfinder.data.network.FactDto
import io.github.tardosakan.jobfinder.data.network.FeedDto
import io.github.tardosakan.jobfinder.data.network.FeedRowDto
import io.github.tardosakan.jobfinder.data.network.JobDetailDto
import io.github.tardosakan.jobfinder.data.network.ReasonDto
import io.github.tardosakan.jobfinder.data.network.RequirementDto
import io.github.tardosakan.jobfinder.data.network.SavedDto
import io.github.tardosakan.jobfinder.data.network.SavedRowDto
import io.github.tardosakan.jobfinder.model.Fact
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.model.JobDetail
import io.github.tardosakan.jobfinder.model.Reason
import io.github.tardosakan.jobfinder.model.Requirement
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.model.Swipe
import io.github.tardosakan.jobfinder.ui.feed.ScoreSign
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class FeedRepositoryTest {
    private val rows =
        listOf(
            FeedRowDto(
                12,
                "Rendszergazda",
                "Minta Kft. · Budapest · Hybrid",
                3,
                "650 000 Ft gross"
            ),
            FeedRowDto(7, "Éjszakai operátor", "", -4, null)
        )
    private val api = FakeFeedApi(FeedDto(rows, capped = false, runInProgress = false))

    @Test
    fun mapsEachRowToAJob() = runTest {
        assertEquals(
            listOf(
                Job(12, "Rendszergazda", "Minta Kft. · Budapest · Hybrid", 3, "650 000 Ft gross"),
                Job(7, "Éjszakai operátor", "", -4, null)
            ),
            FeedRepository(api).feed().jobs
        )
    }

    @Test
    fun mapsTheCardFields() = runTest {
        val row =
            FeedRowDto(
                12,
                "Rendszergazda",
                "Minta Kft. · Budapest",
                3,
                null,
                company = "Minta Kft.",
                posted = "Today",
                facts = listOf(FactDto("Budapest", false, "location_on")),
                tasks = listOf("Hibaelhárítás"),
                requirements = listOf(RequirementDto("Experience", "Not stated")),
                salaryLines = listOf("Salary not posted")
            )
        val job = FeedRepository(
            FakeFeedApi(FeedDto(listOf(row), false, false))
        ).feed().jobs.single()
        assertEquals("Minta Kft.", job.company)
        assertEquals("Today", job.posted)
        assertEquals(listOf(Fact("Budapest", false, "location_on")), job.facts)
        assertEquals(listOf("Hibaelhárítás"), job.tasks)
        assertEquals(listOf(Requirement("Experience", "Not stated")), job.requirements)
        assertEquals(listOf("Salary not posted"), job.salaryLines)
    }

    @Test
    fun moreIsWhatTheServerDidNotSend() = runTest {
        api.feed = api.feed!!.copy(capped = true, toDecide = 5)
        assertEquals(3, FeedRepository(api).feed().more)
    }

    @Test
    fun moreIsNeverBelowZero() = runTest {
        // An old server sends no to_decide (0).
        assertEquals(0, FeedRepository(api).feed().more)
    }

    @Test
    fun asksForScoreUnlessToldOtherwise() = runTest {
        val repository = FeedRepository(api)
        repository.feed()
        repository.feed("newest")
        assertEquals(listOf("score", "newest"), api.sorts)
    }

    @Test
    fun anEmptyFeedIsAnEmptyList() = runTest {
        val empty = FakeFeedApi(FeedDto(emptyList(), capped = false, runInProgress = true))
        assertEquals(emptyList<Job>(), FeedRepository(empty).feed().jobs)
    }

    @Test
    fun errorsReachTheCaller() = runTest {
        val down = FakeFeedApi(error = IOException("no route to host"))
        try {
            FeedRepository(down).feed()
            fail("expected an IOException")
        } catch (error: IOException) {
            assertEquals("no route to host", error.message)
        }
    }

    @Test
    fun jobMapsEveryField() = runTest {
        val detail =
            JobDetailDto(
                postingId = 12,
                title = "Rendszergazda",
                company = "Minta Kft.",
                score = -1,
                scoreLabel = "Match score, posted today",
                facts = listOf(FactDto("Budapest", false), FactDto("Remote, from where?", true)),
                salary = listOf("650 000 Ft", "Gross per month"),
                keyTasks = listOf("Szerverek üzemeltetése"),
                requirements = listOf(RequirementDto("Experience", "2 years")),
                reasons =
                    listOf(
                        ReasonDto("Linux in the title", "+2", "up"),
                        ReasonDto("Night shifts", "\u22123", "down")
                    ),
                url = "https://example.com/ad/12",
                site = "example.com"
            )
        val api = FakeFeedApi(detail = detail)
        assertEquals(
            JobDetail(
                id = 12,
                title = "Rendszergazda",
                company = "Minta Kft.",
                score = -1,
                scoreLabel = "Match score, posted today",
                facts = listOf(Fact("Budapest", false), Fact("Remote, from where?", true)),
                salary = listOf("650 000 Ft", "Gross per month"),
                keyTasks = listOf("Szerverek üzemeltetése"),
                requirements = listOf(Requirement("Experience", "2 years")),
                reasons =
                    listOf(
                        Reason("Linux in the title", "+2", ScoreSign.UP),
                        Reason("Night shifts", "\u22123", ScoreSign.DOWN)
                    ),
                url = "https://example.com/ad/12",
                site = "example.com"
            ),
            FeedRepository(api).job(12)
        )
        assertEquals(listOf(12L), api.jobIds)
    }

    @Test
    fun anUnknownSignIsZero() = runTest {
        assertEquals(ScoreSign.ZERO, ReasonDto("x", "0", "sideways").toReason().sign)
    }

    @Test
    fun jobErrorsReachTheCaller() = runTest {
        val down = FakeFeedApi(error = IOException("no route to host"))
        try {
            FeedRepository(down).job(12)
            fail("expected an IOException")
        } catch (error: IOException) {
            assertEquals("no route to host", error.message)
        }
    }

    @Test
    fun decideSendsTheSwipeAndReturnsTheDecisionsId() = runTest {
        val api = FakeFeedApi(decisionId = 31)
        assertEquals(31L, FeedRepository(api).decide(42, Swipe.PASS))
        assertEquals(listOf(DecisionInDto(42, "pass")), api.decided)
        FeedRepository(api).decide(43, Swipe.LIKE)
        assertEquals("like", api.decided.last().swipe)
    }

    @Test
    fun undoReachesTheServer() = runTest {
        val api = FakeFeedApi()
        FeedRepository(api).undo(31)
        assertEquals(listOf(31L), api.undone)
    }

    @Test
    fun saveErrorsReachTheCaller() = runTest {
        val down = FakeFeedApi(saveError = IOException("no route to host"))
        try {
            FeedRepository(down).decide(42, Swipe.LIKE)
            fail("expected an IOException")
        } catch (error: IOException) {
            assertEquals("no route to host", error.message)
        }
        try {
            FeedRepository(down).undo(31)
            fail("expected an IOException")
        } catch (error: IOException) {
            assertEquals("no route to host", error.message)
        }
    }

    private fun savedRow(id: Long, stage: String) = SavedRowDto(
        id,
        id + 100,
        "Job $id",
        "Saved 21 Oct",
        2,
        stage,
        null,
        "https://example.com/$id"
    )

    @Test
    fun mapsSavedRowsAndTheirStages() = runTest {
        val api =
            FakeFeedApi(
                saved =
                    SavedDto(
                        listOf(
                            savedRow(1, "open"),
                            savedRow(2, "closed"),
                            savedRow(3, "applied").copy(applied = "Applied 22 Oct")
                        )
                    )
            )
        val saved = FeedRepository(api).saved()
        assertEquals(listOf(Stage.OPEN, Stage.CLOSED, Stage.APPLIED), saved.map { it.stage })
        assertEquals(
            SavedJob(
                decisionId = 3,
                postingId = 103,
                title = "Job 3",
                meta = "Saved 21 Oct",
                score = 2,
                stage = Stage.APPLIED,
                applied = "Applied 22 Oct",
                url = "https://example.com/3"
            ),
            saved.last()
        )
    }

    @Test
    fun anUnknownStageIsClosed() = runTest {
        // A newer server's stage: no Mark applied button for something the app doesn't know.
        val api = FakeFeedApi(saved = SavedDto(listOf(savedRow(1, "later"))))
        assertEquals(Stage.CLOSED, FeedRepository(api).saved().single().stage)
    }

    @Test
    fun markAppliedReturnsTheServersText() = runTest {
        val api = FakeFeedApi(appliedText = "Applied 26 Oct")
        assertEquals("Applied 26 Oct", FeedRepository(api).markApplied(7))
        assertEquals(listOf(7L), api.marked)
    }
}
