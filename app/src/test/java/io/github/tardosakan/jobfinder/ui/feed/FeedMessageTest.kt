package io.github.tardosakan.jobfinder.ui.feed

import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.Job
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FeedMessageTest {
    private val jobs = listOf(Job(12, "Rendszergazda", "Minta Kft.", 3, null))

    @Test
    fun loading() {
        assertEquals(R.string.feed_loading, messageRes(FeedUiState.Loading))
    }

    @Test
    fun noServer() {
        assertEquals(R.string.feed_no_server, messageRes(FeedUiState.Error(Problem.NoServer)))
    }

    @Test
    fun loadFailed() {
        assertEquals(R.string.feed_error, messageRes(FeedUiState.Error(Problem.LoadFailed)))
    }

    @Test
    fun refreshFailedKeepsTheJobsWithANote() {
        assertEquals(
            R.string.feed_refresh_error,
            messageRes(FeedUiState.Ready(jobs, refreshFailed = true))
        )
    }

    @Test
    fun noJobsNeedNoMessage() {
        // The empty Feed's block says it (or, while the run goes, the status banner).
        assertNull(messageRes(FeedUiState.Ready(emptyList())))
    }

    @Test
    fun jobsNeedNoMessage() {
        assertNull(messageRes(FeedUiState.Ready(jobs)))
        assertNull(messageRes(FeedUiState.Ready(jobs, refreshing = true)))
    }

    @Test
    fun eachNoticeHasItsOwnText() {
        val texts = Notice.entries.map { noticeRes(it) }
        assertEquals(texts.size, texts.toSet().size)
    }

    @Test
    fun onlyASavedDecisionOffersUndo() {
        assertEquals(
            setOf(Notice.Liked, Notice.Passed),
            Notice.entries.filter {
                offersUndo(it)
            }.toSet()
        )
    }
}
