package io.github.tardosakan.jobfinder.data.network

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException

/** FeedApi against a real local HTTP server (MockWebServer): made-up JSON, never the Asus. */
class FeedApiTest {
    private val server = MockWebServer()
    private lateinit var api: FeedApi

    @Before
    fun setUp() {
        server.start()
        api = createFeedApi(server.url("/").toString())
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun answer(body: String, code: Int = 200) {
        server.enqueue(
            MockResponse
                .Builder()
                .code(code)
                .addHeader("Content-Type", "application/json")
                .body(body)
                .build()
        )
    }

    @Test
    fun parsesTheFeed() = runTest {
        answer(FEED_JSON)
        val feed = api.feed()
        assertEquals(
            FeedDto(
                jobs =
                    listOf(
                        FeedRowDto(
                            12,
                            "Rendszergazda",
                            "Minta Kft. · Budapest · Hybrid",
                            3,
                            "650 000 Ft gross"
                        ),
                        FeedRowDto(7, "Éjszakai operátor", "", -4, null)
                    ),
                capped = false,
                runInProgress = true
            ),
            feed
        )
    }

    @Test
    fun parsesTheCardFields() = runTest {
        answer(CARD_JSON)
        val row = api.feed().jobs.single()
        assertEquals("Minta Kft.", row.company)
        assertEquals("2 days ago", row.posted)
        assertEquals(
            listOf(FactDto("Budapest", false, "location_on"), FactDto("Remote", true, "public")),
            row.facts
        )
        assertEquals(listOf("Szerverek üzemeltetése", "Hibaelhárítás"), row.tasks)
        assertEquals(listOf(RequirementDto("Experience", "2+ years")), row.requirements)
        assertEquals(listOf("650 000 Ft", "Gross per month"), row.salaryLines)
    }

    @Test
    fun anOldServerWithoutToDecideIsZero() = runTest {
        answer(FEED_JSON) // has no "to_decide"
        assertEquals(0, api.feed().toDecide)
    }

    @Test
    fun parsesToDecide() = runTest {
        answer("""{"jobs": [], "capped": true, "run_in_progress": false, "to_decide": 140}""")
        assertEquals(140, api.feed().toDecide)
    }

    @Test
    fun asksForTheFeedSortedByScore() = runTest {
        answer(FEED_JSON)
        api.feed()
        assertEquals("/api/feed?sort=score", server.takeRequest().target)
    }

    @Test
    fun passesTheSortOn() = runTest {
        answer(FEED_JSON)
        api.feed("salary")
        assertEquals("/api/feed?sort=salary", server.takeRequest().target)
    }

    @Test
    fun aServerErrorThrows() = runTest {
        answer("""{"detail": "boom"}""", code = 500)
        try {
            api.feed()
            fail("expected an HttpException")
        } catch (error: HttpException) {
            assertEquals(500, error.code())
        }
    }

    @Test
    fun parsesTheStatus() = runTest {
        answer(
            """
            {"run": {"level": "warning", "time": "Today 07:00", "new": 2,
                     "problems": ["left 9 email(s) in the inbox"]},
             "next_run": {"today": false, "time": "07:00"}}
            """.trimIndent()
        )
        assertEquals(
            StatusDto(
                RunDto("warning", "Today 07:00", 2, listOf("left 9 email(s) in the inbox")),
                NextRunDto(today = false, time = "07:00")
            ),
            api.status()
        )
        assertEquals("/api/status", server.takeRequest().target)
    }

    @Test
    fun parsesNoRunYet() = runTest {
        answer("""{"run": null, "next_run": {"today": true, "time": "07:00"}}""")
        assertEquals(StatusDto(null, NextRunDto(true, "07:00")), api.status())
    }

    @Test
    fun parsesTheFilters() = runTest {
        answer(FILTERS_JSON)
        assertEquals(
            FiltersDto(
                hiddenNow = 9,
                state = "filled",
                form =
                    FormDto(
                        places = listOf("Szeged", "Pest megye"),
                        remoteOk = true,
                        level = "junior",
                        maxYears = 3,
                        languages = listOf("english"),
                        hideTitles = listOf("senior"),
                        hideStudents = true,
                        studentWords = listOf("intern")
                    )
            ),
            api.filters()
        )
        assertEquals("/api/filters", server.takeRequest().target)
    }

    @Test
    fun parsesEntryAndJuniorTogether() = runTest {
        answer(FILTERS_JSON.replace("\"level\": \"junior\"", "\"level\": \"entry_junior\""))
        assertEquals("entry_junior", api.filters().form.level)
    }

    @Test
    fun pickJobSendsTheIdAndJobListReadsTheList() = runTest {
        answer(
            """{"jobs": [{"id": "helpdesk", "name": "helpdesk", "field": "it"}], "max_jobs": 15}"""
        )
        assertEquals(
            MyJobsDto(listOf(JobDto("helpdesk", "helpdesk", "it")), 15),
            api.pickJob(JobPickInDto("helpdesk"))
        )
        val pick = server.takeRequest()
        assertEquals("/api/searches", pick.target)
        assertEquals("""{"job":"helpdesk"}""", pick.body!!.utf8())
        answer(
            """{"jobs": [{"id": "helpdesk", "hu": "helpdesk", "en": "helpdesk",""" +
                """ "also": ["service desk"], "field": "it"}]}"""
        )
        assertEquals(listOf("service desk"), api.jobList().jobs.single().also)
        assertEquals("/api/jobs/list", server.takeRequest().target)
    }

    @Test
    fun saveFormSendsTheWholeForm() = runTest {
        answer(FILTERS_JSON)
        val form = FormDto(
            places = listOf("Szeged"),
            remoteOk = false,
            level = null,
            maxYears = null,
            languages = listOf("english"),
            hideTitles = emptyList(),
            hideStudents = false,
            studentWords = emptyList()
        )
        api.saveForm(form)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/filters/form", request.target)
        assertTrue(request.headers["Content-Type"].orEmpty().startsWith("application/json"))
        // Every field, the empty ones and the nulls too: the server needs each one.
        assertEquals(
            """{"places":["Szeged"],"remote_ok":false,"level":null,""" +
                """"max_years":null,"languages":["english"],"hide_titles":[],""" +
                """"hide_students":false,"student_words":[]}""",
            request.body!!.utf8()
        )
    }

    @Test
    fun confirmSendsAnEmptyObject() = runTest {
        answer(FILTERS_JSON)
        api.confirmFilters(JsonObject(emptyMap()))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/filters/confirm", request.target)
        assertTrue(request.headers["Content-Type"].orEmpty().startsWith("application/json"))
        assertEquals("{}", request.body!!.utf8())
    }

    @Test
    fun parsesAJob() = runTest {
        answer(JOB_JSON)
        val job = api.job(42)
        assertEquals("/api/jobs/42", server.takeRequest().target)
        assertEquals(
            JobDetailDto(
                postingId = 42,
                title = "Rendszergazda",
                company = null,
                score = 2,
                scoreLabel = "Match score",
                facts = listOf(FactDto("Budapest", false)),
                salary = listOf("Salary not posted"),
                keyTasks = emptyList(),
                requirements = listOf(RequirementDto("Experience", "Not stated")),
                reasons = listOf(ReasonDto("Linux in the title", "+2", "up")),
                url = "https://example.com/ad/42",
                site = "example.com"
            ),
            job
        )
    }

    @Test
    fun decideSendsJson() = runTest {
        answer("""{"decision_id": 7}""")
        val answer = api.decide(DecisionInDto(postingId = 42, swipe = "like"))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/decisions", request.target)
        assertTrue(request.headers["Content-Type"].orEmpty().startsWith("application/json"))
        val sent = Json.parseToJsonElement(request.body!!.utf8()).jsonObject
        assertEquals(42L, sent["posting_id"]!!.jsonPrimitive.long)
        assertEquals("like", sent["swipe"]!!.jsonPrimitive.content)
        assertEquals(DecisionDto(decisionId = 7), answer)
    }

    @Test
    fun undoSendsJsonWithNoBody() = runTest {
        // The server refuses a POST that isn't JSON (415), also one with no body.
        answer("""{"undone": 7}""")
        api.undo(7)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/decisions/7/undo", request.target)
        assertTrue(request.headers["Content-Type"].orEmpty().startsWith("application/json"))
        assertEquals(0L, request.bodySize)
    }

    @Test
    fun parsesSaved() = runTest {
        answer(SAVED_JSON)
        val saved = api.saved()
        assertEquals("/api/saved", server.takeRequest().target)
        assertEquals(
            listOf(
                SavedRowDto(
                    decisionId = 31,
                    postingId = 12,
                    title = "Rendszergazda",
                    meta = "Minta Kft. · Saved 21 Oct",
                    score = 3,
                    stage = "applied",
                    applied = "Applied 22 Oct",
                    url = "https://example.com/ads/12"
                ),
                SavedRowDto(
                    30,
                    7,
                    "Operátor",
                    "Saved 20 Oct",
                    -4,
                    "open",
                    null,
                    "https://example.com/ads/7"
                )
            ),
            saved.jobs
        )
    }

    @Test
    fun addSendsTheTextAndLink() = runTest {
        answer("""{"decision_id": 9, "posting_id": 40, "short": true}""")
        val added = api.add(AddedInDto("Python fejlesztő", null))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/added", request.target)
        assertTrue(request.headers["Content-Type"].orEmpty().startsWith("application/json"))
        assertEquals("""{"text":"Python fejlesztő","link":null}""", request.body!!.utf8())
        assertEquals(AddedOutDto(decisionId = 9, postingId = 40, short = true), added)
    }

    @Test
    fun headingPostsJson() = runTest {
        answer("", code = 204)
        api.heading(9, HeadingInDto("Backend developer", "Példa Kft."))
        val request = server.takeRequest()
        assertEquals("/api/added/9/heading", request.target)
        assertTrue(request.headers["Content-Type"].orEmpty().startsWith("application/json"))
        assertEquals(
            """{"title":"Backend developer","company":"Példa Kft."}""",
            request.body!!.utf8()
        )
    }

    @Test
    fun readAgainAndRemoveSendJsonHeader() = runTest {
        answer("", code = 204)
        answer("", code = 204)
        api.readAgain(9)
        api.removeSaved(9)
        for (path in listOf("/api/added/9/read", "/api/decisions/9/remove")) {
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals(path, request.target)
            assertTrue(request.headers["Content-Type"].orEmpty().startsWith("application/json"))
        }
    }

    @Test
    fun markAppliedSendsJsonWithNoBody() = runTest {
        // Like Undo: no body, so the header must be set by hand (else the server says 415).
        answer(
            """{"decision_id": 7, "applied_at": "2026-10-26T10:00:00+02:00", "applied": "Applied 26 Oct"}"""
        )
        val answer = api.applied(7)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/decisions/7/applied", request.target)
        assertTrue(request.headers["Content-Type"].orEmpty().startsWith("application/json"))
        assertEquals(0L, request.bodySize)
        assertEquals("Applied 26 Oct", answer.applied)
    }

    private companion object {
        val SAVED_JSON =
            """
            {"jobs": [
              {"decision_id": 31, "posting_id": 12, "title": "Rendszergazda",
               "meta": "Minta Kft. · Saved 21 Oct", "score": 3, "stage": "applied",
               "applied": "Applied 22 Oct", "url": "https://example.com/ads/12"},
              {"decision_id": 30, "posting_id": 7, "title": "Operátor", "meta": "Saved 20 Oct",
               "score": -4, "stage": "open", "applied": null, "url": "https://example.com/ads/7"}
            ]}
            """.trimIndent()

        // The server's shape (job-finder: web/api.py), with a field the app doesn't know yet:
        // a new server field must not break the app.
        val FEED_JSON =
            """
            {"jobs": [
              {"posting_id": 12, "title": "Rendszergazda", "meta": "Minta Kft. · Budapest · Hybrid",
               "score": 3, "salary": "650 000 Ft gross", "new_field": "ignored"},
              {"posting_id": 7, "title": "Éjszakai operátor", "meta": "", "score": -4, "salary": null}
             ],
             "capped": false, "run_in_progress": true}
            """.trimIndent()

        val CARD_JSON =
            """
            {"jobs": [
              {"posting_id": 12, "title": "Rendszergazda", "meta": "Minta Kft. · Budapest",
               "score": 3, "salary": "650 000 Ft gross", "company": "Minta Kft.",
               "posted": "2 days ago",
               "facts": [{"icon": "location_on", "text": "Budapest", "warn": false},
                         {"icon": "public", "text": "Remote", "warn": true}],
               "tasks": ["Szerverek üzemeltetése", "Hibaelhárítás"],
               "requirements": [{"label": "Experience", "text": "2+ years"}],
               "salary_lines": ["650 000 Ft", "Gross per month"]}
             ],
             "capped": false, "run_in_progress": false, "to_decide": 1}
            """.trimIndent()

        // As the server sends it: the rules as lines too, which the app doesn't read.
        val FILTERS_JSON =
            """
            {"hidden_now": 9, "rules": [], "off": [], "state": "filled",
             "form": {"places": ["Szeged", "Pest megye"], "remote_ok": true,
                      "level": "junior", "max_years": 3,
                      "languages": ["english"], "hide_titles": ["senior"],
                      "hide_students": true, "student_words": ["intern"]}}
            """.trimIndent()

        val JOB_JSON =
            """
            {"posting_id": 42, "title": "Rendszergazda", "company": null, "score": 2,
             "score_label": "Match score", "facts": [{"text": "Budapest", "warn": false}],
             "salary": ["Salary not posted"], "key_tasks": [],
             "requirements": [{"label": "Experience", "text": "Not stated"}],
             "reasons": [{"text": "Linux in the title", "weight": "+2", "sign": "up"}],
             "url": "https://example.com/ad/42", "site": "example.com", "new_field": 1}
            """.trimIndent()
    }
}
