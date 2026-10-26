package io.github.tardosakan.jobfinder.data.network

import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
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

    private companion object {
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
