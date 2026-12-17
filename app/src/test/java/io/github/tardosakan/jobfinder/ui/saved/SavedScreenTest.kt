package io.github.tardosakan.jobfinder.ui.saved

import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.CvState
import io.github.tardosakan.jobfinder.model.Reading
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.ui.SKELETON_TAG
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
                onOpen = { calls += "open ${it.url}" },
                onMarkApplied = { calls += "applied $it" },
                onMakeCv = { calls += "make cv $it" },
                onCheckCv = { calls += "check cv $it" },
                onNoticeShown = {},
                onBack = { calls += "back" },
                status = null,
                onAdd = { calls += "add" },
                onReadAgain = { calls += "read $it" },
                onEditHeading = { id, title, company -> calls += "edit $id $title|$company" },
                onRemove = { calls += "remove $it" },
                onApply = { calls += "apply ${it.decisionId}" }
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
        showSaved(SavedUiState.Ready(listOf(open)))

        // Under the open job's ⋮ (no CV yet: Make CV is its main button).
        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()
        compose.onNodeWithText(text(R.string.saved_mark_applied)).performClick()

        assertEquals(listOf("applied ${open.decisionId}"), calls)
    }

    @Test
    fun twoTabsWithTheirCountsToApplyFirst() {
        // The author, 2026-11-19: scrolling to the bottom to find what was applied felt
        // wrong; two tabs, as LinkedIn's "My jobs".
        val applied = open.copy(decisionId = 13, stage = Stage.APPLIED, applied = "Applied 22 Oct")
        showSaved(SavedUiState.Ready(listOf(open, closed, applied)))

        compose.onNodeWithText(text(R.string.saved_tab_to_apply, 2)).assertIsSelected()
        compose.onNodeWithText(text(R.string.saved_group_applied, 1)).assertIsNotSelected()
        compose.onNodeWithText(open.title).assertIsDisplayed()
        compose.onNodeWithText(applied.applied!!).assertDoesNotExist()
    }

    @Test
    fun theAppliedTabShowsOnlyTheApplied() {
        val applied =
            open.copy(
                decisionId = 13,
                title = "Cloud support engineer",
                stage = Stage.APPLIED,
                applied = "Applied 22 Oct"
            )
        showSaved(SavedUiState.Ready(listOf(open, closed, applied)))

        compose.onNodeWithText(text(R.string.saved_group_applied, 1)).performClick()

        compose.onNodeWithText(applied.title).assertIsDisplayed()
        compose.onNodeWithText(open.title).assertDoesNotExist()
        compose.onNodeWithText(closed.title).assertDoesNotExist()
    }

    @Test
    fun anEmptyTabSaysWhatGoesThere() {
        showSaved(SavedUiState.Ready(listOf(open, closed)))

        compose.onNodeWithText(text(R.string.saved_group_applied, 0)).performClick()

        compose.onNodeWithText(text(R.string.saved_tab_applied_empty)).assertIsDisplayed()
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
    fun oneStatusLinePerStage() {
        // The tidier row (2026-11-19): the CV's stage in words, in one label under the meta.
        val labels = mapOf(
            CvStage.NONE to R.string.saved_cv_none,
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
                onAdd = {}
            )
        }
        for ((each, label) in labels) {
            stage = each
            compose.onNodeWithText(text(label), substring = true).assertIsDisplayed()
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
    fun anApprovedCvMakesApplyTheMainButton() {
        // One-tap apply (2026-12-14): the next step once the CV is approved is the Apply
        // screen; Mark applied stays under ⋮.
        showSaved(SavedUiState.Ready(listOf(withCv(CvStage.APPROVED))))

        compose.onNodeWithText(text(R.string.apply_title)).performClick()
        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()
        compose.onNodeWithText(text(R.string.saved_mark_applied)).performClick()

        assertEquals(listOf("apply ${open.decisionId}", "applied ${open.decisionId}"), calls)
    }

    @Test
    fun noApplyBeforeTheCvIsApproved() {
        showSaved(SavedUiState.Ready(listOf(withCv(CvStage.READY))))

        compose.onNodeWithText(text(R.string.apply_title)).assertDoesNotExist()
    }

    @Test
    fun toApplyShowsTheReadyJobsFirst() {
        val ready = withCv(CvStage.APPROVED).copy(decisionId = 14, title = "Cloud support")
        showSaved(SavedUiState.Ready(listOf(open, ready)))

        // The ready one is drawn above the other.
        val readyTop = compose.onNodeWithText(ready.title).fetchSemanticsNode().boundsInRoot.top
        val openTop = compose.onNodeWithText(open.title).fetchSemanticsNode().boundsInRoot.top
        assertTrue(readyTop < openTop)
    }

    @Test
    fun viewCvIsUnderTheMenuWhenApproved() {
        showSaved(SavedUiState.Ready(listOf(withCv(CvStage.APPROVED))))

        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()
        compose.onNodeWithText(text(R.string.saved_view_cv)).performClick()

        assertEquals(listOf("check cv 5"), calls)
    }

    @Test
    fun aJobBeingMarkedWaits() {
        val approved = withCv(CvStage.APPROVED)
        showSaved(SavedUiState.Ready(listOf(approved), marking = setOf(approved.decisionId)))

        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()
        compose.onNodeWithText(text(R.string.saved_mark_applied)).assertIsNotEnabled()
    }

    @Test
    fun noCvButtonsWhenApplied() {
        val applied = withCv(CvStage.NONE, tailoredId = null)
            .copy(stage = Stage.APPLIED, applied = "Applied 22 Oct")
        showSaved(SavedUiState.Ready(listOf(applied)))
        compose.onNodeWithText(text(R.string.saved_group_applied, 1)).performClick()

        compose.onNodeWithText("Applied 22 Oct").assertIsDisplayed() // the row is there
        compose.onNodeWithText(text(R.string.saved_make_cv)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.saved_mark_applied)).assertDoesNotExist()
    }

    // ---- Jobs added by hand ----------------------------------------------------------

    private val added = open.copy(decisionId = 21, title = "", meta = "Saved 13 Nov", added = true)

    @Test
    fun tapOnAddedRowGivesTheJob() {
        var opened: SavedJob? = null
        compose.setScreen {
            SavedScreen(
                state = SavedUiState.Ready(listOf(added)),
                onRefresh = {},
                onOpen = { opened = it },
                onMarkApplied = {},
                onMakeCv = {},
                onCheckCv = {},
                onNoticeShown = {},
                onBack = {},
                status = null,
                onAdd = {}
            )
        }

        compose.onNodeWithText(text(R.string.saved_added_job)).performClick()

        assertEquals(added, opened)
    }

    @Test
    fun addedRowShowsTagAndFallbackTitle() {
        showSaved(SavedUiState.Ready(listOf(added)))

        compose.onNodeWithText(text(R.string.saved_added_job)).assertExists()
        compose.onNodeWithText(text(R.string.saved_added)).assertExists()
    }

    @Test
    fun readingRowHasNoCvButton() {
        showSaved(SavedUiState.Ready(listOf(added.copy(reading = Reading.READING))))

        compose.onNodeWithText(text(R.string.saved_reading)).assertExists()
        compose.onNodeWithText(text(R.string.saved_make_cv)).assertDoesNotExist()
    }

    @Test
    fun failedReadOffersTryAgain() {
        showSaved(SavedUiState.Ready(listOf(added.copy(reading = Reading.FAILED))))

        compose.onNodeWithText(text(R.string.saved_unread)).assertExists()
        compose.onNodeWithText(text(R.string.saved_read_again)).performClick()

        assertEquals(listOf("read 21"), calls)
    }

    @Test
    fun noMenuWhenThereIsNothingMoreToDo() {
        // An applied found job with no CV has nothing under ⋮ (no Remove once applied).
        val applied = closed.copy(stage = Stage.APPLIED, applied = "Applied 22 Oct")
        showSaved(SavedUiState.Ready(listOf(applied)))
        compose.onNodeWithText(text(R.string.saved_group_applied, 1)).performClick()

        compose.onAllNodesWithContentDescription(text(R.string.saved_more)).assertCountEquals(0)
    }

    @Test
    fun foundJobNotAppliedOffersRemove() {
        // Its ad closed: Remove is all its ⋮ holds; it asks in a found job's words.
        showSaved(SavedUiState.Ready(listOf(closed)))

        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()
        compose.onNodeWithText(text(R.string.saved_edit)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.saved_mark_applied)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.saved_remove)).performClick()
        compose.onNodeWithText(text(R.string.saved_remove_found_confirm)).assertExists()
        compose.onNodeWithText(text(R.string.saved_remove_confirm)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.saved_remove)).performClick() // the dialog's button

        assertEquals(listOf("remove 12"), calls)
    }

    @Test
    fun noRemoveForAnAppliedFoundJob() {
        // Its approved CV keeps the ⋮ (View CV), but there is no Remove in it.
        val applied = withCv(
            CvStage.APPROVED
        ).copy(stage = Stage.APPLIED, applied = "Applied 22 Oct")
        showSaved(SavedUiState.Ready(listOf(applied)))
        compose.onNodeWithText(text(R.string.saved_group_applied, 1)).performClick()

        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()

        compose.onNodeWithText(text(R.string.saved_view_cv)).assertExists()
        compose.onNodeWithText(text(R.string.saved_remove)).assertDoesNotExist()
    }

    @Test
    fun noRemoveForAnAppliedJob() {
        val applied = added.copy(stage = Stage.APPLIED, applied = "Applied 13 Nov")
        showSaved(SavedUiState.Ready(listOf(applied)))
        compose.onNodeWithText(text(R.string.saved_group_applied, 1)).performClick()

        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()

        compose.onNodeWithText(text(R.string.saved_edit)).assertExists()
        compose.onNodeWithText(text(R.string.saved_remove)).assertDoesNotExist()
    }

    @Test
    fun removeAsksFirst() {
        showSaved(SavedUiState.Ready(listOf(added)))

        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()
        compose.onNodeWithText(text(R.string.saved_remove)).performClick()
        compose.onNodeWithText(text(R.string.saved_remove_confirm)).assertExists()
        compose.onNodeWithText(text(R.string.saved_remove_found_confirm)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.saved_cancel)).performClick()
        assertEquals(emptyList<String>(), calls)

        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()
        compose.onNodeWithText(text(R.string.saved_remove)).performClick()
        compose.onNodeWithText(text(R.string.saved_remove)).performClick() // the dialog's button
        assertEquals(listOf("remove 21"), calls)
    }

    /** Saved under a [StateRestorationTester]: it can act out turning the phone. */
    private fun restorable(state: SavedUiState): StateRestorationTester {
        val tester = StateRestorationTester(compose)
        tester.setContent {
            JobFinderTheme(darkTheme = false) {
                Surface {
                    SavedScreen(
                        state = state,
                        onRefresh = {},
                        onOpen = {},
                        onMarkApplied = {},
                        onMakeCv = {},
                        onCheckCv = {},
                        onNoticeShown = {},
                        onBack = {},
                        status = null,
                        onAdd = {}
                    )
                }
            }
        }
        return tester
    }

    @Test
    fun editDialogSurvivesTurning() {
        val tester = restorable(SavedUiState.Ready(listOf(added)))
        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()
        compose.onNodeWithText(text(R.string.saved_edit)).performClick()

        tester.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(text(R.string.added_title_label)).assertExists()
    }

    @Test
    fun removeConfirmSurvivesTurning() {
        val tester = restorable(SavedUiState.Ready(listOf(added)))
        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()
        compose.onNodeWithText(text(R.string.saved_remove)).performClick()

        tester.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(text(R.string.saved_remove_confirm)).assertExists()
    }

    @Test
    fun editSendsTheTypedHeading() {
        showSaved(SavedUiState.Ready(listOf(added)))

        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()
        compose.onNodeWithText(text(R.string.saved_edit)).performClick()
        compose.onNodeWithText(
            text(R.string.added_title_label)
        ).performTextInput("Backend developer")
        compose.onNodeWithText(text(R.string.added_company_label)).performTextInput("Példa Kft.")
        compose.onNodeWithText(text(R.string.add_save)).performClick()

        assertEquals(listOf("edit 21 Backend developer|Példa Kft."), calls)
    }

    @Test
    fun editSaveDisabledForBlankTitle() {
        showSaved(SavedUiState.Ready(listOf(added)))

        compose.onNodeWithContentDescription(text(R.string.saved_more)).performClick()
        compose.onNodeWithText(text(R.string.saved_edit)).performClick()
        compose.onNodeWithText(text(R.string.added_title_label)).performTextInput("   ")

        compose.onNodeWithText(text(R.string.add_save)).assertIsNotEnabled()
    }

    @Test
    fun addJobButtonCallsOnAdd() {
        showSaved(SavedUiState.Ready(listOf(open)))

        compose.onNodeWithText(text(R.string.saved_add)).performClick()

        assertEquals(listOf("add"), calls)
    }

    @Test
    fun noMeButtonOnSaved() {
        showSaved(SavedUiState.Ready(listOf(open)))

        compose.onNodeWithContentDescription(text(R.string.me_title)).assertDoesNotExist()
    }

    @Test
    fun loadingShowsPlaceholderRows() {
        showSaved(SavedUiState.Loading)
        compose.onAllNodesWithTag(SKELETON_TAG).assertCountEquals(3)
        // The shimmer takes the spinner's place: no progress indicator while loading.
        compose.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertCountEquals(0)
    }

    @Test
    fun appliedCanBeSearched() {
        val first = open.copy(stage = Stage.APPLIED, applied = "Applied 22 Oct")
        val second = closed.copy(stage = Stage.APPLIED, applied = "Applied 21 Oct")
        showSaved(SavedUiState.Ready(listOf(first, second)))
        // To apply has no search box.
        compose.onNodeWithText(text(R.string.saved_search)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.saved_group_applied, 2)).performClick()

        compose.onNodeWithText(text(R.string.saved_search)).performTextInput("backend")

        compose.onNodeWithText(second.title).assertIsDisplayed()
        compose.onNodeWithText(first.title).assertDoesNotExist()

        compose.onNodeWithContentDescription(text(R.string.saved_search_clear)).performClick()
        compose.onNodeWithText(first.title).assertIsDisplayed()

        compose.onNodeWithText(text(R.string.saved_search)).performTextInput("zzzz")
        compose.onNodeWithText(text(R.string.saved_search_none)).assertIsDisplayed()
    }
}
