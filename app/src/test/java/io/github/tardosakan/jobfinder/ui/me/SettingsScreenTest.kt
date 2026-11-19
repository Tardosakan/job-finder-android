package io.github.tardosakan.jobfinder.ui.me

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.PayPeriod
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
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
        cvAuto: CvAutoUiState = CvAutoUiState(true)
    ) {
        compose.setScreen {
            SettingsScreen(
                morning = true,
                onMorning = { calls += "morning $it" },
                applied = true,
                onApplied = { calls += "applied $it" },
                cvAuto = cvAuto,
                onCvAuto = { calls += "cvAuto $it" },
                pay = pay,
                onPay = { calls += "pay $it" },
                language = language,
                onLanguage = { calls += "language $it" },
                onBack = { calls += "back" }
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
        compose.onNodeWithText(text(R.string.me_no)).performScrollTo().performClick()

        assertEquals(listOf("cvAuto false"), calls)
    }

    @Test
    fun theCvSwitchWithNoAnswerShowsNoChoices() {
        showSettings(cvAuto = CvAutoUiState(unreachable = true))

        compose.onNodeWithText(text(R.string.me_yes)).assertDoesNotExist()
    }
}
