package io.github.tardosakan.jobfinder.ui.feed

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.network.FeedRowDto
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.data.toJob
import io.github.tardosakan.jobfinder.model.DistanceBand
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** The km circle in front of a List row (the server's display.distance_band). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KmCircleTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun bandNamesFromTheServer() {
        assertEquals(DistanceBand.NEAR, DistanceBand.fromApi("near"))
        assertEquals(DistanceBand.MID, DistanceBand.fromApi("mid"))
        assertEquals(DistanceBand.FAR, DistanceBand.fromApi("far"))
        assertEquals(DistanceBand.REMOTE, DistanceBand.fromApi("remote"))
        assertNull(DistanceBand.fromApi(null))
        assertNull(DistanceBand.fromApi("lunar")) // a newer server's band: no circle
    }

    @Test
    fun theRowGetsTheServersKmAndBand() {
        val dto = FeedRowDto(
            postingId = 1,
            title = "T",
            meta = "",
            score = 0,
            salary = null,
            distanceKm = 23,
            distanceBand = "mid"
        )
        val job = dto.toJob()
        assertEquals(23, job.distanceKm)
        assertEquals(DistanceBand.MID, job.distanceBand)
    }

    @Test
    fun aRowShowsItsKmInFront() {
        val job = sampleJobs.first().copy(distanceKm = 7, distanceBand = DistanceBand.NEAR)
        compose.setScreen { JobRow(job, onClick = {}) }
        compose.onNodeWithContentDescription(text(R.string.feed_km, 7)).assertIsDisplayed()
    }

    @Test
    fun aRemoteRowShowsAHouse() {
        val job = sampleJobs.first().copy(distanceKm = null, distanceBand = DistanceBand.REMOTE)
        compose.setScreen { JobRow(job, onClick = {}) }
        compose.onNodeWithContentDescription(text(R.string.feed_remote)).assertIsDisplayed()
    }

    @Test
    fun noKmLeavesAnEmptySpot() {
        val job = sampleJobs.first().copy(distanceKm = null, distanceBand = null)
        compose.setScreen { JobRow(job, onClick = {}) }
        compose.onNodeWithText(job.title).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.feed_remote)).assertDoesNotExist()
    }
}
