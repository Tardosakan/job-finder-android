package io.github.tardosakan.jobfinder.ui.apply

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.ApplyRoute
import io.github.tardosakan.jobfinder.model.KitField
import io.github.tardosakan.jobfinder.ui.feed.Problem
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ApplyScreenTest {
    @get:Rule val compose = createComposeRule()

    /** What the screen reported, in order: "route QUICK", "apply", … */
    private val calls = mutableListOf<String>()

    private fun showApply(state: ApplyUiState) {
        compose.setScreen {
            ApplyScreen(
                state = state,
                title = "Rendszergazda",
                onBack = { calls += "back" },
                onRoute = { calls += "route $it" },
                onApply = { calls += "apply" },
                onDownload = { calls += "download" },
                onMarkApplied = { calls += "mark" },
                onNotYet = { calls += "not yet" },
                onNoticeShown = {},
                onRetry = { calls += "retry" }
            )
        }
    }

    @Test
    fun showsTheRouteItsHintAndTheJob() {
        showApply(ApplyUiState(sampleKit))

        compose.onNodeWithText(text(R.string.apply_title)).assertIsDisplayed()
        compose.onNodeWithText("Rendszergazda").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.apply_route_form)).assertIsSelected()
        compose.onNodeWithText(text(R.string.apply_hint_form)).assertIsDisplayed()
    }

    @Test
    fun theSalaryShowsTheNetAndTheKshReference() {
        showApply(ApplyUiState(sampleKit))

        compose.onNodeWithText("≈ 570 000 Ft nettó/hó").assertExists()
        compose.onNodeWithText("KSH átlag: ≈ 580 000 Ft nettó").assertExists()
    }

    @Test
    fun withANetTheGrossIsNotShownButCopied() {
        showApply(ApplyUiState(sampleKit))

        // only the net shows; Copy still copies the gross (the value)
        compose.onNodeWithText("700 000 Ft bruttó/hó").assertDoesNotExist()
    }

    @Test
    fun aRouteTapAsksForIt() {
        showApply(ApplyUiState(sampleKit))

        compose.onNodeWithText(text(R.string.apply_route_quick)).performClick()
        compose.onNodeWithText(text(R.string.apply_route_form)).performClick() // already it

        assertEquals(listOf("route ${ApplyRoute.QUICK}"), calls)
    }

    @Test
    fun letTheAppPickOnlyWhenPickedByHand() {
        showApply(ApplyUiState(sampleKit))
        compose.onNodeWithText(text(R.string.apply_let_app_pick)).performClick()
        assertEquals(listOf("route null"), calls)
    }

    @Test
    fun noLetTheAppPickWhenTheAppPicked() {
        showApply(ApplyUiState(sampleKit.copy(chosen = false)))
        compose.onNodeWithText(text(R.string.apply_let_app_pick)).assertDoesNotExist()
    }

    @Test
    fun formOpensThePageAndDownloadsTheCv() {
        showApply(ApplyUiState(sampleKit))

        compose.onNodeWithText(text(R.string.apply_open_page)).performClick()
        compose.onNodeWithText(text(R.string.apply_download_cv)).performClick()

        assertEquals(listOf("apply", "download"), calls)
    }

    @Test
    fun emailWritesTheEmail() {
        showApply(ApplyUiState(sampleKit.copy(route = ApplyRoute.EMAIL, email = "hr@example.com")))

        compose.onNodeWithText(text(R.string.apply_hint_email)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.apply_write_email)).performClick()
        compose.onNodeWithText(text(R.string.apply_download_cv)).assertDoesNotExist()

        assertEquals(listOf("apply"), calls)
    }

    @Test
    fun emailWithNoAddressWaits() {
        showApply(ApplyUiState(sampleKit.copy(route = ApplyRoute.EMAIL, email = null)))

        compose.onNodeWithText(text(R.string.apply_no_email)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.apply_write_email)).assertIsNotEnabled()
    }

    @Test
    fun noApprovedCvSaysApproveFirstAndWaits() {
        showApply(ApplyUiState(sampleKit.copy(body = "", tailoredId = null, pdfName = null)))

        compose.onNodeWithText(text(R.string.apply_approve_first)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.apply_open_page)).assertIsNotEnabled()
        compose.onNodeWithText(text(R.string.apply_download_cv)).assertIsNotEnabled()
    }

    @Test
    fun theAnswersShowWithTheirLabels() {
        showApply(ApplyUiState(sampleKit))

        compose.onNodeWithText(text(R.string.apply_answers)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Phone").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("+36 30 123 4567").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aFieldsNoteShowsUnderItsValue() {
        showApply(ApplyUiState(sampleKit))

        compose.onNodeWithText("Pályakezdő becslés").performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun startDateIsAnAnswerWithItsOwnCopy() {
        val day = KitField("start_date", "Kezdés dátuma", "2026.12.15.")
        showApply(ApplyUiState(sampleKit.copy(fields = sampleKit.fields + day)))

        compose.onNodeWithText("2026.12.15.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.apply_copy_field, "Kezdés dátuma"))
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun copySaysCopiedForAWhile() {
        showApply(ApplyUiState(sampleKit))
        val copyPhone = text(R.string.apply_copy_field, "Phone")

        // Scrolled while the clock runs by itself: a scroll waits for its animation.
        val copy = compose.onNodeWithContentDescription(copyPhone).performScrollTo()
        compose.mainClock.autoAdvance = false
        copy.performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText(text(R.string.apply_copied)).assertExists()

        compose.mainClock.advanceTimeBy(COPIED_MS + 100)
        compose.onNodeWithText(text(R.string.apply_copied)).assertDoesNotExist()
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun markAppliedAtTheBottom() {
        showApply(ApplyUiState(sampleKit))

        compose.onNodeWithText(text(R.string.saved_mark_applied)).performScrollTo().performClick()

        assertEquals(listOf("mark"), calls)
    }

    @Test
    fun didYouApplyYesMarksIt() {
        showApply(ApplyUiState(sampleKit, askApplied = true))

        compose.onNodeWithText(text(R.string.apply_did_you_apply)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.apply_yes)).performClick()

        assertEquals(listOf("mark"), calls)
    }

    @Test
    fun didYouApplyNotYetDismisses() {
        showApply(ApplyUiState(sampleKit, askApplied = true))

        compose.onNodeWithText(text(R.string.apply_not_yet)).performClick()

        assertEquals(listOf("not yet"), calls)
    }

    @Test
    fun whileBusyTheButtonsWait() {
        showApply(ApplyUiState(sampleKit, busy = true))

        compose.onNodeWithText(text(R.string.apply_open_page)).assertIsNotEnabled()
        compose.onNodeWithText(text(R.string.saved_mark_applied)).performScrollTo()
            .assertIsNotEnabled()
    }

    @Test
    fun aFailedLoadOffersTryAgain() {
        showApply(ApplyUiState(problem = Problem.LoadFailed))

        compose.onNodeWithText(text(R.string.apply_load_failed)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.saved_try_again)).assertIsEnabled().performClick()

        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun backGoesBack() {
        showApply(ApplyUiState(sampleKit))

        compose.onNodeWithContentDescription(text(R.string.detail_back)).performClick()

        assertEquals(listOf("back"), calls)
    }
}
