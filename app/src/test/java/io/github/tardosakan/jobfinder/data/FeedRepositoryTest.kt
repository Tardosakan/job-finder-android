package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.FeedDto
import io.github.tardosakan.jobfinder.data.network.FeedRowDto
import io.github.tardosakan.jobfinder.model.Job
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
            FeedRepository(api).feed()
        )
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
        assertEquals(emptyList<Job>(), FeedRepository(empty).feed())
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
}
