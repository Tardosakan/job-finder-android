package io.github.tardosakan.jobfinder.ui.detail

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.sampleJobDetail
import io.github.tardosakan.jobfinder.model.AppliedDetail
import io.github.tardosakan.jobfinder.ui.SKELETON_TAG
import io.github.tardosakan.jobfinder.ui.isHeading
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JobDetailScreenTest {
    @get:Rule val compose = createComposeRule()

    private val job = sampleJobDetail

    /** What the screen reported, in order: "back", "decide LIKE", … */
    private val calls = mutableListOf<String>()

    private fun showDetail(
        state: JobDetailUiState = JobDetailUiState.Ready(job),
        canDecide: Boolean = true,
        known: KnownTitle? = null
    ) {
        compose.setScreen {
            JobDetailScreen(
                state = state,
                onBack = { calls += "back" },
                onRetry = { calls += "retry" },
                onDecide = { calls += "decide $it" },
                canDecide = canDecide,
                onViewCv = { calls += "cv $it" },
                known = known
            )
        }
    }

    @Test
    fun showsTheJob() {
        showDetail()

        compose.onNodeWithText(job.title).assertIsDisplayed()
        compose.onNodeWithText(job.company!!).assertIsDisplayed()
        // The "Why this score" lines are further down: scroll to the first, as a user would.
        val reason = job.reasons.first().text
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(reason))
        compose.onNodeWithText(reason).assertIsDisplayed()
        // "Why this score" and the other section titles are headings for TalkBack.
        compose.onNodeWithText(text(R.string.detail_why)).assert(isHeading)
    }

    @Test
    fun buttonsDecide() {
        showDetail()

        compose.onNodeWithText(text(R.string.detail_like)).performClick()
        compose.onNodeWithText(text(R.string.detail_pass)).performClick()

        assertEquals(listOf("decide LIKE", "decide PASS"), calls)
    }

    @Test
    fun errorOffersRetry() {
        showDetail(JobDetailUiState.Error(DetailProblem.LoadFailed))

        compose.onNodeWithText(text(R.string.detail_error)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.detail_retry)).performClick()

        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun goneOffersNoRetry() {
        showDetail(JobDetailUiState.Error(DetailProblem.Gone))

        compose.onNodeWithText(text(R.string.detail_gone)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.detail_retry)).assertDoesNotExist()
    }

    @Test
    fun backGoesBack() {
        showDetail()

        compose.onNodeWithContentDescription(text(R.string.detail_back)).performClick()

        assertEquals(listOf("back"), calls)
    }

    @Test
    fun noScoreOnDetail() {
        showDetail()

        compose.onNodeWithText("+9").assertDoesNotExist()
        // The reasons keep their words, not their weights.
        val reason = job.reasons.first()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(reason.text))
        compose.onNodeWithText(reason.weight).assertDoesNotExist()
    }

    // ---- A job added by hand, opened from Saved ---------------------------------------

    @Test
    fun openAdWithALink() {
        showDetail()

        compose.onNode(hasScrollAction())
            .performScrollToNode(hasText(text(R.string.detail_open_ad, job.site)))
    }

    @Test
    fun noOpenAdWithoutALink() {
        showDetail(JobDetailUiState.Ready(job.copy(url = "")))

        assertThrows(AssertionError::class.java) {
            compose.onNode(hasScrollAction())
                .performScrollToNode(hasText(text(R.string.detail_open_ad, job.site)))
        }
    }

    @Test
    fun noDecisionBarFromSaved() {
        showDetail(canDecide = false)

        compose.onNodeWithText(text(R.string.detail_like)).assertDoesNotExist()
    }

    @Test
    fun anUnreadAddedJobShowsAddedJob() {
        showDetail(JobDetailUiState.Ready(job.copy(title = "")))

        compose.onNodeWithText(text(R.string.saved_added_job)).assertIsDisplayed()
    }

    @Test
    fun loadingShowsAPlaceholderAndStillSaysSo() {
        showDetail(JobDetailUiState.Loading)
        compose.onAllNodesWithTag(SKELETON_TAG).assertCountEquals(1)
        compose.onNodeWithText(text(R.string.detail_loading)).assertExists()
    }

    @Test
    fun loadingShowsTheTitleTheFeedAlreadyKnows() {
        // So the title has somewhere to fly to on a job's first open.
        showDetail(JobDetailUiState.Loading, known = KnownTitle(101, "Rendszergazda"))
        compose.onNodeWithText("Rendszergazda").assertIsDisplayed()
        compose.onAllNodesWithTag(SKELETON_TAG).assertCountEquals(1)
    }

    @Test
    fun anAppliedJobShowsWhatToKnowForTheCall() {
        val applied = AppliedDetail("Applied 21 Oct", "A made-up agency.", "Helping users.", 7)
        showDetail(JobDetailUiState.Ready(job.copy(applied = applied)), canDecide = false)

        compose.onNodeWithText("Applied 21 Oct").assertIsDisplayed()
        val list = compose.onNode(hasScrollAction())
        list.performScrollToNode(hasText("A made-up agency."))
        list.performScrollToNode(hasText("Helping users."))
        val sent = text(R.string.detail_sent_cv)
        list.performScrollToNode(hasText(sent))
        compose.onNodeWithText(sent).performClick()

        assertEquals(listOf("cv 7"), calls)
        assertThrows(AssertionError::class.java) {
            list.performScrollToNode(hasText(text(R.string.detail_why)))
        }
    }

    @Test
    fun anAppliedJobWithoutItsTextHasNoInShort() {
        val applied = AppliedDetail("Applied 21 Oct", null, null, null)
        showDetail(JobDetailUiState.Ready(job.copy(applied = applied)), canDecide = false)

        compose.onNodeWithText(text(R.string.detail_in_short)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.detail_sent_cv)).assertDoesNotExist()
    }
}
