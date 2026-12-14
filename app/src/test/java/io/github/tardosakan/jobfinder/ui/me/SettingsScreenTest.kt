package io.github.tardosakan.jobfinder.ui.me

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.ApplyDetails
import io.github.tardosakan.jobfinder.model.PayPeriod
import io.github.tardosakan.jobfinder.model.StartMode
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenTest {
    @get:Rule val compose = createComposeRule()

    /** What the screen reported, in order: "morning false", "back", … */
    private val calls = mutableListOf<String>()

    private fun showSettings(
        pay: PayUiState = PayUiState(PayPeriod.MONTH),
        language: LanguageUiState = LanguageUiState("hu"),
        cvAuto: CvAutoUiState = CvAutoUiState(true),
        autoApprove: CvAutoUiState = CvAutoUiState(true),
        applyDetails: ApplyDetailsUiState =
            ApplyDetailsUiState(ApplyDetails(salary = "650 000 Ft"), loaded = true)
    ) {
        compose.setScreen {
            SettingsScreen(
                morning = true,
                onMorning = { calls += "morning $it" },
                applied = true,
                onApplied = { calls += "applied $it" },
                cvAuto = cvAuto,
                onCvAuto = { calls += "cvAuto $it" },
                autoApprove = autoApprove,
                onAutoApprove = { calls += "autoApprove $it" },
                pay = pay,
                onPay = { calls += "pay $it" },
                language = language,
                onLanguage = { calls += "language $it" },
                onBack = { calls += "back" },
                applyDetails = applyDetails,
                onApplyDetail = { detail, value -> calls += "detail $detail $value" },
                onSalaryMode = { calls += "salary $it" },
                onStartMode = { calls += "start $it" },
                onStartDate = { calls += "date $it" },
                onSaveApplyDetails = { calls += "save details" }
            )
        }
    }

    @Test
    fun showsItsTitleAndBothSwitches() {
        showSettings()

        compose.onNodeWithText(text(R.string.me_settings)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.me_notifications)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.me_morning)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.me_applied)).assertIsDisplayed()
    }

    @Test
    fun theMorningSwitchSwitchesItOff() {
        showSettings()

        // Two switches show On | Off: the morning one is the first.
        compose.onAllNodesWithText(text(R.string.me_off))[0].performClick()

        assertEquals(listOf("morning false"), calls)
    }

    @Test
    fun theAppliedSwitchSwitchesItOff() {
        showSettings()

        compose.onAllNodesWithText(text(R.string.me_off))[1].performClick()

        assertEquals(listOf("applied false"), calls)
    }

    @Test
    fun backGoesBack() {
        showSettings()

        compose.onNodeWithContentDescription(text(R.string.detail_back)).performClick()

        assertEquals(listOf("back"), calls)
    }

    @Test
    fun payShowsTheFourChoices() {
        showSettings()

        compose.onNodeWithText(text(R.string.pay_label)).performScrollTo().assertIsDisplayed()
        for (choice in listOf(R.string.pay_hour, R.string.pay_week, R.string.pay_month)) {
            compose.onNodeWithText(text(choice)).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithText(text(R.string.pay_year)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun yearAsksForYear() {
        showSettings()

        compose.onNodeWithText(text(R.string.pay_year)).performScrollTo().performClick()

        assertEquals(listOf("pay ${PayPeriod.YEAR}"), calls)
    }

    @Test
    fun aFailedSaveSaysSo() {
        showSettings(PayUiState(PayPeriod.MONTH, notSaved = true))

        compose.onNodeWithText(text(R.string.pay_not_saved)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun noAnswerShowsNoChoices() {
        showSettings(PayUiState(unreachable = true))

        compose.onNodeWithText(text(R.string.pay_unreachable)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(text(R.string.pay_year)).assertDoesNotExist()
    }

    @Test
    fun languageSwitchShowsTheChoiceAndAsksForTheOther() {
        showSettings()

        compose.onNodeWithText(text(R.string.me_language)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Magyar").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("English").performScrollTo().performClick()

        assertEquals(listOf("language en"), calls)
    }

    @Test
    fun aFailedLanguageSaveSaysSo() {
        showSettings(language = LanguageUiState("en", notSaved = true))

        compose.onAllNodesWithText(text(R.string.pay_not_saved))[0].performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun theCvSwitchShowsYesNoAndItsMeaning() {
        showSettings()

        compose.onNodeWithText(text(R.string.me_cv_auto)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(text(R.string.me_cv_auto_sub)).performScrollTo().assertIsDisplayed()
        // The first No is the automatic CV's, the second the automatic approval's.
        compose.onAllNodesWithText(text(R.string.me_no))[0].performScrollTo().performClick()

        assertEquals(listOf("cvAuto false"), calls)
    }

    @Test
    fun theApproveSwitchShowsYesNoAndItsMeaning() {
        showSettings(autoApprove = CvAutoUiState(false))

        compose.onNodeWithText(text(R.string.me_auto_approve)).performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText(text(R.string.me_auto_approve_sub)).performScrollTo()
            .assertIsDisplayed()
        compose.onAllNodesWithText(text(R.string.me_yes))[1].performScrollTo().performClick()

        assertEquals(listOf("autoApprove true"), calls)
    }

    @Test
    fun aFailedApproveSaveSaysSo() {
        showSettings(autoApprove = CvAutoUiState(true, notSaved = true))

        compose.onAllNodesWithText(text(R.string.pay_not_saved))[0].performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun theCvSwitchesWithNoAnswerShowNoChoices() {
        showSettings(
            cvAuto = CvAutoUiState(unreachable = true),
            autoApprove = CvAutoUiState(unreachable = true)
        )

        compose.onNodeWithText(text(R.string.me_yes)).assertDoesNotExist()
    }

    @Test
    fun applyDetailsShowTheirBoxesAndSave() {
        showSettings()

        compose.onNodeWithText(text(R.string.apply_details)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("650 000 Ft").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(text(R.string.apply_sign_off)).performScrollTo()
            .performTextInput("Minta Péter")
        compose.onNodeWithText(text(R.string.apply_save)).performScrollTo().performClick()

        assertEquals(listOf("detail SIGN_OFF Minta Péter", "save details"), calls)
    }

    @Test
    fun aModeTapSaysWhich() {
        showSettings()

        compose.onNodeWithText(text(R.string.apply_salary_fixed)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.apply_start_notice)).performScrollTo().performClick()

        assertEquals(listOf("salary FIXED", "start NOTICE"), calls)
    }

    @Test
    fun eachStartModeShowsOnlyItsBox() {
        var mode by mutableStateOf(StartMode.TEXT)
        compose.setScreen {
            SettingsScreen(
                morning = true,
                onMorning = {},
                applied = true,
                onApplied = {},
                cvAuto = CvAutoUiState(true),
                onCvAuto = {},
                autoApprove = CvAutoUiState(false),
                onAutoApprove = {},
                pay = PayUiState(PayPeriod.MONTH),
                onPay = {},
                language = LanguageUiState("en"),
                onLanguage = {},
                onBack = {},
                applyDetails = ApplyDetailsUiState(
                    ApplyDetails(startMode = mode, startDate = LocalDate.of(2027, 1, 4)),
                    loaded = true
                )
            )
        }
        val words = text(R.string.apply_start_text)
        val weeks = text(R.string.apply_start_weeks)
        val firstDay = text(R.string.apply_start_first_day)
        // The words box's label, besides the choice's own "My own words".
        compose.onAllNodesWithText(words).assertCountEquals(2)
        compose.onNodeWithText(weeks).assertDoesNotExist()

        mode = StartMode.NOTICE
        compose.onNodeWithText(weeks).performScrollTo().assertIsDisplayed()
        compose.onAllNodesWithText(words).assertCountEquals(1)
        compose.onNodeWithText(firstDay).assertDoesNotExist()

        mode = StartMode.DATE
        compose.onNodeWithText(firstDay).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(weeks).assertDoesNotExist()
        // The picked day shows on the button that opens the calendar.
        compose.onNodeWithText(text(R.string.apply_start_pick_day)).assertDoesNotExist()

        mode = StartMode.NOW
        compose.onNodeWithText(firstDay).assertDoesNotExist()
        compose.onNodeWithText(weeks).assertDoesNotExist()
        compose.onAllNodesWithText(words).assertCountEquals(1)
    }

    @Test
    fun noDayYetOffersToPickOneAndOpensTheCalendar() {
        showSettings(
            applyDetails = ApplyDetailsUiState(
                ApplyDetails(startMode = StartMode.DATE),
                loaded = true
            )
        )

        compose.onNodeWithText(text(R.string.apply_start_pick_day)).performScrollTo()
            .performClick()

        compose.onNodeWithText(text(R.string.apply_date_ok)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.apply_date_cancel)).performClick()
        compose.onNodeWithText(text(R.string.apply_date_ok)).assertDoesNotExist()
    }

    @Test
    fun badWeeksSaySo() {
        showSettings(
            applyDetails = ApplyDetailsUiState(
                ApplyDetails(startMode = StartMode.NOTICE),
                weeks = "30",
                badWeeks = true,
                loaded = true
            )
        )

        compose.onNodeWithText(text(R.string.apply_start_weeks_bad)).performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun savedApplyDetailsSaySo() {
        showSettings(
            applyDetails = ApplyDetailsUiState(ApplyDetails(), loaded = true, saved = true)
        )

        compose.onNodeWithText(text(R.string.apply_saved)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun applyDetailsWithNoAnswerShowNoBoxes() {
        showSettings(applyDetails = ApplyDetailsUiState(unreachable = true))

        compose.onNodeWithText(text(R.string.apply_save)).assertDoesNotExist()
    }
}
