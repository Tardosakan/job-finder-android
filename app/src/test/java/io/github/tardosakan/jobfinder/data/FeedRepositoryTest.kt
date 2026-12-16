package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.AddedInDto
import io.github.tardosakan.jobfinder.data.network.DecisionInDto
import io.github.tardosakan.jobfinder.data.network.FactDto
import io.github.tardosakan.jobfinder.data.network.FeedDto
import io.github.tardosakan.jobfinder.data.network.FeedRowDto
import io.github.tardosakan.jobfinder.data.network.FiltersDto
import io.github.tardosakan.jobfinder.data.network.FormDto
import io.github.tardosakan.jobfinder.data.network.HeadingInDto
import io.github.tardosakan.jobfinder.data.network.JobDetailDto
import io.github.tardosakan.jobfinder.data.network.NextRunDto
import io.github.tardosakan.jobfinder.data.network.ReasonDto
import io.github.tardosakan.jobfinder.data.network.RequirementDto
import io.github.tardosakan.jobfinder.data.network.RunDto
import io.github.tardosakan.jobfinder.data.network.SavedCvDto
import io.github.tardosakan.jobfinder.data.network.SavedDto
import io.github.tardosakan.jobfinder.data.network.SavedRowDto
import io.github.tardosakan.jobfinder.data.network.StatusDto
import io.github.tardosakan.jobfinder.data.network.apiJson
import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.CvState
import io.github.tardosakan.jobfinder.model.Fact
import io.github.tardosakan.jobfinder.model.FilterForm
import io.github.tardosakan.jobfinder.model.FilterState
import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.model.JobDetail
import io.github.tardosakan.jobfinder.model.Level
import io.github.tardosakan.jobfinder.model.NextRun
import io.github.tardosakan.jobfinder.model.Reading
import io.github.tardosakan.jobfinder.model.Reason
import io.github.tardosakan.jobfinder.model.Requirement
import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.model.Status
import io.github.tardosakan.jobfinder.model.Swipe
import io.github.tardosakan.jobfinder.ui.feed.ScoreSign
import java.io.IOException
import java.time.LocalDateTime
import java.util.TimeZone
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun mapsHiddenAndTheRun() = runTest {
        api.feed = api.feed!!.copy(runInProgress = true, hidden = 4)
        val feed = FeedRepository(api).feed()
        assertEquals(4, feed.hidden)
        assertEquals(true, feed.runInProgress)
    }

    @Test
    fun anOldServersFeedHidesNothing() {
        // A server before step 10b sends no hidden.
        val json = """{"jobs": [], "capped": false, "run_in_progress": false, "to_decide": 0}"""
        assertEquals(0, Json.decodeFromString<FeedDto>(json).hidden)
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

    private fun savedJson(extra: String) = """
        {"jobs": [{"decision_id": 1, "posting_id": 101, "title": "Job 1",
        "meta": "Saved 21 Oct", "score": 2, "stage": "applied",
        "applied": "Applied 22 Oct", "url": "https://example.com/1"$extra}]}
    """

    @Test
    fun savedReadsWhoApplied() = runTest {
        val dto = apiJson.decodeFromString<SavedDto>(
            savedJson(""", "applied_by": "email", "company": "Minta Kft."""")
        )
        val job = FeedRepository(FakeFeedApi(saved = dto)).saved().single()
        assertEquals("email", job.appliedBy)
        assertEquals("Minta Kft.", job.company)
    }

    @Test
    fun savedFromAnOlderServer() = runTest {
        val dto = apiJson.decodeFromString<SavedDto>(savedJson(""))
        val job = FeedRepository(FakeFeedApi(saved = dto)).saved().single()
        assertNull(job.appliedBy)
        assertNull(job.company)
    }

    @Test
    fun savedReadsAddedAndReading() = runTest {
        val reading = apiJson.decodeFromString<SavedDto>(
            savedJson(""", "added": true, "reading": "working"""")
        )
        val job = FeedRepository(FakeFeedApi(saved = reading)).saved().single()
        assertTrue(job.added)
        assertEquals(Reading.READING, job.reading)
        val queued = apiJson.decodeFromString<SavedDto>(savedJson(""", "reading": "queued""""))
        assertEquals(
            Reading.READING,
            FeedRepository(FakeFeedApi(saved = queued)).saved().single().reading
        )
        val failed = apiJson.decodeFromString<SavedDto>(savedJson(""", "reading": "failed""""))
        assertEquals(
            Reading.FAILED,
            FeedRepository(FakeFeedApi(saved = failed)).saved().single().reading
        )
    }

    @Test
    fun savedFromAnOlderServerHasNoAddedJobs() = runTest {
        val dto = apiJson.decodeFromString<SavedDto>(savedJson(""))
        val job = FeedRepository(FakeFeedApi(saved = dto)).saved().single()
        assertFalse(job.added)
        assertNull(job.reading)
    }

    @Test
    fun addJobReturnsTheDecisionId() = runTest {
        val api = FakeFeedApi()
        assertEquals(9L, FeedRepository(api).addJob("Az álláshirdetés", "https://example.com/1"))
        assertEquals(listOf(AddedInDto("Az álláshirdetés", "https://example.com/1")), api.added)
    }

    @Test
    fun blankLinkAndCompanyAreSentAsNull() = runTest {
        val api = FakeFeedApi()
        val repository = FeedRepository(api)
        repository.addJob("Az álláshirdetés", "  ")
        repository.setHeading(9, "Backend developer", " ")
        assertNull(api.added.single().link)
        assertEquals(listOf(9L to HeadingInDto("Backend developer", null)), api.headings)
    }

    @Test
    fun readAgainAndRemovePassThrough() = runTest {
        val api = FakeFeedApi()
        FeedRepository(api).readAgain(4)
        FeedRepository(api).removeSaved(5)
        assertEquals(listOf(4L), api.readAgain)
        assertEquals(listOf(5L), api.removed)
    }

    @Test
    fun markAppliedReturnsTheServersText() = runTest {
        val api = FakeFeedApi(appliedText = "Applied 26 Oct")
        assertEquals("Applied 26 Oct", FeedRepository(api).markApplied(7))
        assertEquals(listOf(7L), api.marked)
    }

    private fun statusWith(level: String) =
        FakeFeedApi(status = StatusDto(RunDto(level, "Today 07:00", 1), NextRunDto(true, "07:00")))

    @Test
    fun statusMapsTheRun() = runTest {
        val api =
            FakeFeedApi(
                status =
                    StatusDto(
                        RunDto("warning", "Today 07:00", 2, listOf("left 9 email(s)")),
                        NextRunDto(false, "07:00")
                    )
            )
        assertEquals(
            Status(
                RunStatus(RunLevel.WARNING, "Today 07:00", 2, listOf("left 9 email(s)")),
                NextRun(today = false, time = "07:00")
            ),
            FeedRepository(api).status()
        )
    }

    @Test
    fun statusMapsEveryLevel() = runTest {
        val levels =
            mapOf(
                "ok" to RunLevel.OK,
                "going" to RunLevel.GOING,
                "stuck" to RunLevel.STUCK,
                "warning" to RunLevel.WARNING,
                "failed" to RunLevel.FAILED
            )
        for ((wire, level) in levels) {
            assertEquals(wire, level, FeedRepository(statusWith(wire)).status().run?.level)
        }
    }

    @Test
    fun anUnknownLevelCountsAsFailed() = runTest {
        // A newer server's level: better a problem shown than a failed run looking quiet.
        assertEquals(RunLevel.FAILED, FeedRepository(statusWith("later")).status().run?.level)
    }

    private fun startedAt(started: String?) = FakeFeedApi(
        status = StatusDto(
            RunDto("ok", "Today 07:00", 1, started = started),
            NextRunDto(true, "07:00")
        )
    )

    /** Runs [block] with the JVM's default zone set to [zone], then puts the old one back. */
    private fun <T> inZone(zone: String, block: () -> T): T {
        val before = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
        try {
            return block()
        } finally {
            TimeZone.setDefault(before)
        }
    }

    @Test
    fun statusReadsTheStartInThePhonesZone() = runTest {
        val api = startedAt("2026-11-13T07:00:12+01:00")
        assertEquals(
            LocalDateTime.of(2026, 11, 13, 7, 0, 12),
            inZone("Europe/Budapest") { api.status!!.toStatus() }.run?.started
        )
        assertEquals(
            LocalDateTime.of(2026, 11, 13, 6, 0, 12),
            inZone("UTC") { api.status!!.toStatus() }.run?.started
        )
    }

    @Test
    fun statusWithoutStartIsNull() = runTest {
        // An older server sends no start: the run still reads, its start is unknown.
        assertNull(FeedRepository(startedAt(null)).status().run?.started)
    }

    @Test
    fun statusWithBadStartIsNull() = runTest {
        assertNull(FeedRepository(startedAt("Today 07:00")).status().run?.started)
    }

    @Test
    fun noRunYetIsNull() = runTest {
        val api = FakeFeedApi(status = StatusDto(null, NextRunDto(true, "07:00")))
        assertEquals(Status(null, NextRun(true, "07:00")), FeedRepository(api).status())
    }

    private val formDto = FormDto(
        places = listOf("Szeged", "Pest megye"),
        remoteOk = true,
        level = "junior",
        maxYears = 3,
        languages = listOf("english"),
        hideTitles = listOf("senior"),
        hideStudents = true,
        studentWords = listOf("intern")
    )

    private val form = FilterForm(
        places = listOf("Szeged", "Pest megye"),
        remoteOk = true,
        level = Level.JUNIOR,
        maxYears = 3,
        languages = listOf("english"),
        hideTitles = listOf("senior"),
        hideStudents = true,
        studentWords = listOf("intern")
    )

    @Test
    fun filtersMapsEveryField() = runTest {
        val api = FakeFeedApi(filters = FiltersDto(9, "filled", formDto))
        assertEquals(Filters(9, FilterState.FILLED, form), FeedRepository(api).filters())
    }

    @Test
    fun filterStatesAndLevels() {
        assertEquals(FilterState.EMPTY, FilterState.of("empty"))
        assertEquals(FilterState.CONFIRMED, FilterState.of("confirmed"))
        // A newer server's state: no banner rather than a banner that can't go.
        assertEquals(FilterState.CONFIRMED, FilterState.of("later"))
        assertEquals(Level.SENIOR, Level.of("senior"))
        assertEquals(null, Level.of(null))
        assertEquals(null, Level.of("lead"))
    }

    @Test
    fun entryAndJuniorTogetherBothWays() = runTest {
        val both = formDto.copy(level = "entry_junior")
        val api = FakeFeedApi(filters = FiltersDto(0, "confirmed", both))
        val repository = FeedRepository(api)
        val filters = repository.filters()
        assertEquals(Level.ENTRY_JUNIOR, filters.form.level)
        repository.saveForm(filters.form)
        assertEquals(listOf(both), api.savedForms)
    }

    @Test
    fun saveFormSendsTheFormAndKeepsTheAnswer() = runTest {
        val api = FakeFeedApi(filters = FiltersDto(0, "empty", formDto))
        val repository = FeedRepository(api)
        val saved = repository.saveForm(form.copy(level = null, maxYears = null))
        assertEquals(listOf(formDto.copy(level = null, maxYears = null)), api.savedForms)
        assertEquals(FilterState.CONFIRMED, saved.state)
        assertEquals(saved, repository.lastFilters)
    }

    @Test
    fun confirmKeepsTheAnswer() = runTest {
        val api = FakeFeedApi(filters = FiltersDto(0, "filled", formDto))
        val repository = FeedRepository(api)
        assertEquals(FilterState.CONFIRMED, repository.confirmFilters().state)
        assertEquals(1, api.confirms)
        assertEquals(FilterState.CONFIRMED, repository.lastFilters?.state)
    }

    @Test
    fun savedRowCvStages() {
        val wire = mapOf(
            "none" to CvStage.NONE,
            "queued" to CvStage.MAKING,
            "working" to CvStage.MAKING,
            "draft" to CvStage.READY,
            "rendering" to CvStage.RENDERING,
            "approved" to CvStage.APPROVED,
            "failed" to CvStage.FAILED,
            "refused" to CvStage.FAILED,
            "sent" to CvStage.SENT,
            "something new" to CvStage.NONE
        )
        for ((stage, expected) in wire) {
            val cv = SavedCvDto(stage, "why", 4, "CV - A - B.pdf").toCvState()
            assertEquals(stage, expected, cv.stage)
        }
        val approved = SavedCvDto("approved", null, 4, "CV - A - B.pdf").toCvState()
        assertEquals(CvState(CvStage.APPROVED, null, 4, "CV - A - B.pdf"), approved)
    }
}
