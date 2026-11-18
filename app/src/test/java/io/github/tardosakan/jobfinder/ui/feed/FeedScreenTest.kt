package io.github.tardosakan.jobfinder.ui.feed

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.model.NextRun
import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import io.github.tardosakan.jobfinder.model.Status
import io.github.tardosakan.jobfinder.navigation.IconOrigins
import io.github.tardosakan.jobfinder.navigation.LocalIconOrigins
import io.github.tardosakan.jobfinder.navigation.MeKey
import io.github.tardosakan.jobfinder.navigation.SavedKey
import io.github.tardosakan.jobfinder.ui.SKELETON_TAG
import io.github.tardosakan.jobfinder.ui.plural
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FeedScreenTest {
    @get:Rule val compose = createComposeRule()

    private val status =
        Status(RunStatus(RunLevel.OK, "Today 07:00", 3), NextRun(today = false, time = "07:00"))

    /** What the screen reported, in order: "open 101", "filters", … */
    private val calls = mutableListOf<String>()

    private fun showFeed(
        state: FeedUiState,
        view: FeedView = FeedView.CARDS,
        canUndo: Boolean = false,
        sort: FeedSort = FeedSort.SCORE,
        origins: IconOrigins? = null
    ) {
        compose.setScreen {
            CompositionLocalProvider(LocalIconOrigins provides origins) {
                FeedScreen(
                    state = state,
                    view = view,
                    onView = { calls += "view $it" },
                    onRefresh = { calls += "refresh" },
                    onJobClick = { calls += "open $it" },
                    onDecide = { id, swipe -> calls += "decide $id $swipe" },
                    onUndo = { calls += "undo" },
                    canUndo = canUndo,
                    sort = sort,
                    onSort = { calls += "sort $it" },
                    onNoticeShown = {},
                    onSaved = { calls += "saved" },
                    status = status,
                    onFilters = { calls += "filters" },
                    onMe = { calls += "me" }
                )
            }
        }
    }

    @Test
    fun listShowsTheJobsAndTapOpensOne() {
        val second = sampleJobs[1]
        showFeed(FeedUiState.Ready(sampleJobs), view = FeedView.LIST)

        compose.onNodeWithText(sampleJobs[0].title).assertIsDisplayed()
        compose.onNodeWithText(second.title).performClick()

        assertEquals(listOf("open ${second.id}"), calls)
    }

    @Test
    fun theSwitchAsksForTheList() {
        showFeed(FeedUiState.Ready(sampleJobs))

        compose.onNodeWithText(text(R.string.feed_view_list)).performClick()

        assertEquals(listOf("view ${FeedView.LIST}"), calls)
    }

    @Test
    fun emptyFeedSaysDoneAndOpensFilters() {
        showFeed(FeedUiState.Ready(emptyList(), hidden = 3))

        compose.onNodeWithText(text(R.string.feed_done)).assertIsDisplayed()
        compose.onNodeWithText(plural(R.plurals.feed_done_hidden, 3)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.feed_next_tomorrow, "07:00")).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.feed_check_filters)).performClick()

        assertEquals(listOf("filters"), calls)
    }

    @Test
    fun noDoneTextWhileTheRunIsGoing() {
        showFeed(FeedUiState.Ready(emptyList(), runInProgress = true))

        compose.onNodeWithText(text(R.string.feed_done)).assertDoesNotExist()
    }

    @Test
    fun aLikeInTheListOffersUndo() {
        showFeed(FeedUiState.Ready(sampleJobs.drop(1), notice = Notice.Liked), FeedView.LIST)

        compose.onNodeWithText(text(R.string.notice_liked)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.notice_undo)).performClick()

        assertEquals(listOf("undo"), calls)
    }

    @Test
    fun aLikeOnTheCardsHasOnlyTheUndoButton() {
        showFeed(FeedUiState.Ready(sampleJobs.drop(1), notice = Notice.Liked), canUndo = true)

        compose.onNodeWithText(text(R.string.notice_liked)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.notice_undo)).assertDoesNotExist()
        compose.onNodeWithContentDescription(text(R.string.notice_undo)).performClick()

        assertEquals(listOf("undo"), calls)
    }

    @Test
    fun theSnackbarGoesAfterFourSeconds() {
        compose.mainClock.autoAdvance = false
        showFeed(FeedUiState.Ready(sampleJobs.drop(1), notice = Notice.Liked), FeedView.LIST)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText(text(R.string.notice_liked)).assertIsDisplayed()

        compose.mainClock.advanceTimeBy(SNACKBAR_MS)

        compose.onNodeWithText(text(R.string.notice_liked)).assertDoesNotExist()
    }

    @Test
    fun listOffersTheSortsAndAsksForOne() {
        showFeed(FeedUiState.Ready(sampleJobs), FeedView.LIST, sort = FeedSort.SALARY)

        compose.onNodeWithText(text(R.string.feed_sort_score)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.feed_sort_salary)).assertIsSelected()
        compose.onNodeWithText(text(R.string.feed_sort_newest)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.feed_sort_experience)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.feed_sort_distance)).performScrollTo().performClick()

        assertEquals(listOf("sort ${FeedSort.EXPERIENCE}", "sort ${FeedSort.DISTANCE}"), calls)
    }

    @Test
    fun cardsHaveNoSorts() {
        showFeed(FeedUiState.Ready(sampleJobs))

        compose.onNodeWithText(text(R.string.feed_sort_salary)).assertDoesNotExist()
    }

    @Test
    fun errorShowsItsMessage() {
        showFeed(FeedUiState.Error(Problem.LoadFailed))

        compose.onNodeWithText(text(R.string.feed_error)).assertIsDisplayed()
    }

    @Test
    fun barOpensSavedAndMe() {
        showFeed(FeedUiState.Ready(sampleJobs))

        compose.onNodeWithContentDescription(text(R.string.saved_title)).performClick()
        compose.onNodeWithContentDescription(text(R.string.me_title)).performClick()

        assertEquals(listOf("saved", "me"), calls)
    }

    @Test
    fun barHasNoFilters() {
        // Filters lives on Me (the author, 2026-11-16).
        showFeed(FeedUiState.Ready(sampleJobs))

        compose.onNodeWithContentDescription(text(R.string.filters_title)).assertDoesNotExist()
    }

    @Test
    fun noScoreOnRow() {
        showFeed(FeedUiState.Ready(sampleJobs), view = FeedView.LIST)

        compose.onNodeWithText("+9").assertDoesNotExist()
    }

    @Test
    fun noScoreOnCard() {
        showFeed(FeedUiState.Ready(sampleJobs))

        compose.onNodeWithText("+9").assertDoesNotExist()
    }

    @Test
    fun iconsNoteWhereTheyAre() {
        val origins = IconOrigins()
        showFeed(FeedUiState.Ready(sampleJobs), origins = origins)
        compose.waitForIdle()

        // Saved and Me grow out of these spots (step 21).
        assertTrue(origins.origins[SavedKey]?.isEmpty == false)
        assertTrue(origins.origins[MeKey]?.isEmpty == false)
    }

    @Test
    fun loadingShowsPlaceholderJobsAndStillSaysSo() {
        showFeed(FeedUiState.Loading, view = FeedView.LIST)
        compose.onAllNodesWithTag(SKELETON_TAG).assertCountEquals(3)
        // The shimmer takes the spinner's place: no progress indicator while loading.
        compose.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertCountEquals(0)
        compose.onNodeWithText(text(R.string.feed_loading)).assertIsDisplayed()
    }

    @Test
    fun noPlaceholdersOnceTheJobsAreIn() {
        showFeed(FeedUiState.Ready(sampleJobs), view = FeedView.LIST)
        compose.onAllNodesWithTag(SKELETON_TAG).assertCountEquals(0)
    }
}
