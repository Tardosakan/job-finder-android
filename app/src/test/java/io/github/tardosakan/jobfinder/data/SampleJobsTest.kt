package io.github.tardosakan.jobfinder.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleJobsTest {
    @Test
    fun idsAreUnique() {
        // LazyColumn uses the id as each row's key: a duplicate crashes the app.
        assertEquals(sampleJobs.size, sampleJobs.map { it.id }.toSet().size)
    }

    @Test
    fun enoughJobsToScroll() {
        assertTrue(sampleJobs.size >= 8)
    }

    @Test
    fun coversTheEdgeCases() {
        assertTrue("a positive score", sampleJobs.any { it.score > 0 })
        assertTrue("a zero score", sampleJobs.any { it.score == 0 })
        assertTrue("a negative score", sampleJobs.any { it.score < 0 })
        assertTrue("no salary", sampleJobs.any { it.salary == null })
        assertTrue("no company or place", sampleJobs.any { it.meta == "" })
        assertTrue("a long title", sampleJobs.any { it.title.length > 60 })
    }

    @Test
    fun dataClassComparesByValue() {
        val job = sampleJobs[0]
        assertEquals(job, job.copy())
        assertNotEquals(job, job.copy(score = job.score + 1))
    }
}
