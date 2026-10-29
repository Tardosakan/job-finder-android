package io.github.tardosakan.jobfinder.ui.saved

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.CvState
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SavedScreenTest {
    @get:Rule val compose = createComposeRule()

    // Made-up jobs: one still open (it offers Mark applied), one whose ad has closed.
    private val open =
        SavedJob(
            decisionId = 11,
            postingId = 101,
            title = "Junior Python fejlesztő",
            meta = "Minta Kft. · Saved 21 Oct",
            score = 9,
            stage = Stage.OPEN,
            applied = null,
            url = "https://example.com/ad/101"
        )
    private val closed =
        SavedJob(
            decisionId = 12,
            postingId = 102,
            title = "Backend developer",
            meta = "Példa Zrt. · Saved 20 Oct",
            score = 7,
            stage = Stage.CLOSED,
            applied = null,
            url = "https://example.com/ad/102"
        )

    /** What the screen reported, in order: "open https://…", "applied 11", … */
    private val calls = mutableListOf<String>()

    private fun showSaved(state: SavedUiState) {
        compose.setScreen {
            SavedScreen(
                state = state,
                onRefresh = {},
                onOpen = { calls += "open $it" },
                onMarkApplied = { calls += "applied $it" },
                onMakeCv = { calls += "make cv $it" },
                onCheckCv = { calls += "check cv $it" },
                onNoticeShown = {},
                onBack = { calls += "back" },
                status = null,
                onMe = { calls += "me" }
            )
        }
    }

    @Test
    fun showsTheSavedJobs() {
        showSaved(SavedUiState.Ready(listOf(open, closed)))

        compose.onNodeWithText(open.title).assertIsDisplayed()
        compose.onNodeWithText(closed.title).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.saved_closed)).assertIsDisplayed()
    }

    @Test
    fun tapOpensTheAd() {
        showSaved(SavedUiState.Ready(listOf(open, closed)))

        compose.onNodeWithText(closed.title).performClick()

        assertEquals(listOf("open ${closed.url}"), calls)
    }

    @Test
    fun markAppliedSendsTheDecisionId() {
        showSaved(SavedUiState.Ready(listOf(open, closed)))

        // Only the open job has the button: the closed one can't be applied to.
        compose.onNodeWithText(text(R.string.saved_mark_applied)).performClick()

        assertEquals(listOf("applied ${open.decisionId}"), calls)
    }

    @Test
    fun appliedJobsHaveTheirOwnHeading() {
        val applied = open.copy(decisionId = 13, stage = Stage.APPLIED, applied = "Applied 22 Oct")
        showSaved(SavedUiState.Ready(listOf(open, closed, applied)))

        compose.onNodeWithText(text(R.string.saved_group_saved, 2)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.saved_group_applied, 1)).assertIsDisplayed()
    }

    @Test
    fun noAppliedHeadingWithoutAppliedJobs() {
        showSaved(SavedUiState.Ready(listOf(open, closed)))

        compose.onNodeWithText(text(R.string.saved_group_saved, 2)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.saved_group_applied, 0)).assertDoesNotExist()
    }

    @Test
    fun emptySavedSaysSo() {
        showSaved(SavedUiState.Ready(emptyList()))

        compose.onNodeWithText(text(R.string.saved_empty_title)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.saved_empty)).assertIsDisplayed()
    }

    @Test
    fun noScoreOnSavedRow() {
        showSaved(SavedUiState.Ready(listOf(open, closed)))

        compose.onNodeWithText("+9").assertDoesNotExist()
        compose.onNodeWithText("+7").assertDoesNotExist()
    }

    private fun withCv(stage: CvStage, tailoredId: Long? = 5) =
        open.copy(cv = CvState(stage, text = "Out of money", tailoredId = tailoredId))

    @Test
    fun cvCornerIconPerStage() {
        val icons = mapOf(
            CvStage.MAKING to R.string.saved_cv_making,
            CvStage.RENDERING to R.string.saved_cv_making,
            CvStage.READY to R.string.saved_cv_ready,
            CvStage.APPROVED to R.string.saved_cv_approved,
            CvStage.FAILED to R.string.saved_cv_failed
        )
        var stage by mutableStateOf(CvStage.NONE)
        compose.setScreen {
            SavedScreen(
                state = SavedUiState.Ready(listOf(withCv(stage))),
                onRefresh = {},
                onOpen = {},
                onMarkApplied = {},
                onMakeCv = {},
                onCheckCv = {},
                onNoticeShown = {},
                onBack = {},
                status = null,
                onMe = {}
            )
        }
        icons.values.toSet().forEach {
            compose.onNodeWithContentDescription(text(it), substring = true).assertDoesNotExist()
        }
        for ((each, description) in icons) {
            stage = each
            compose.onNodeWithContentDescription(text(description), substring = true)
                .assertExists()
        }
    }

    @Test
    fun makeCvButtonForNoneAndFailed() {
        showSaved(SavedUiState.Ready(listOf(withCv(CvStage.NONE, tailoredId = null))))

        compose.onNodeWithText(text(R.string.saved_make_cv)).performClick()

        assertEquals(listOf("make cv ${open.decisionId}"), calls)
    }

    @Test
    fun tryAgainAfterAFailure() {
        showSaved(SavedUiState.Ready(listOf(withCv(CvStage.FAILED, tailoredId = null))))

        compose.onNodeWithText(text(R.string.saved_try_again)).performClick()

        assertEquals(listOf("make cv ${open.decisionId}"), calls)
    }

    @Test
    fun checkCvButtonWhenReady() {
        showSaved(SavedUiState.Ready(listOf(withCv(CvStage.READY))))

        compose.onNodeWithText(text(R.string.saved_check_cv)).performClick()

        assertEquals(listOf("check cv 5"), calls)
    }

    @Test
    fun viewCvButtonWhenApproved() {
        showSaved(SavedUiState.Ready(listOf(withCv(CvStage.APPROVED))))

        compose.onNodeWithText(text(R.string.saved_view_cv)).performClick()

        assertEquals(listOf("check cv 5"), calls)
    }

    @Test
    fun noCvButtonsWhenApplied() {
        val applied = withCv(CvStage.NONE, tailoredId = null)
            .copy(stage = Stage.APPLIED, applied = "Applied 22 Oct")
        showSaved(SavedUiState.Ready(listOf(applied)))

        compose.onNodeWithText(text(R.string.saved_make_cv)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.saved_mark_applied)).assertDoesNotExist()
    }
}
