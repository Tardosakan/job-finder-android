package io.github.tardosakan.jobfinder.ui.saved

import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.ui.feed.Problem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SavedMessageTest {
    private val jobs =
        listOf(
            SavedJob(
                1,
                12,
                "Rendszergazda",
                "Saved 21 Oct",
                3,
                Stage.OPEN,
                null,
                "https://example.com"
            )
        )

    @Test
    fun loading() {
        assertEquals(R.string.saved_loading, savedMessageRes(SavedUiState.Loading))
    }

    @Test
    fun errorsAreTheFeeds() {
        assertEquals(R.string.feed_no_server, savedMessageRes(SavedUiState.Error(Problem.NoServer)))
        assertEquals(R.string.feed_error, savedMessageRes(SavedUiState.Error(Problem.LoadFailed)))
    }

    @Test
    fun refreshFailedKeepsTheJobsWithANote() {
        assertEquals(
            R.string.feed_refresh_error,
            savedMessageRes(SavedUiState.Ready(jobs, refreshFailed = true))
        )
    }

    @Test
    fun noLineWithJobsOrWhenEmpty() {
        // Empty has its own block (a title and a line), not this message line.
        assertNull(savedMessageRes(SavedUiState.Ready(jobs)))
        assertNull(savedMessageRes(SavedUiState.Ready(emptyList())))
    }

    @Test
    fun eachNoticeHasItsText() {
        assertEquals(R.string.notice_not_saved, savedNoticeRes(SavedNotice.NotSaved))
        assertEquals(R.string.notice_save_failed, savedNoticeRes(SavedNotice.MarkFailed))
    }
}
