package io.github.tardosakan.jobfinder.ui.saved

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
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
    fun emptySavedSaysSo() {
        showSaved(SavedUiState.Ready(emptyList()))

        compose.onNodeWithText(text(R.string.saved_empty_title)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.saved_empty)).assertIsDisplayed()
    }
}
