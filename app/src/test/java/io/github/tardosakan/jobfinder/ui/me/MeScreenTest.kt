package io.github.tardosakan.jobfinder.ui.me

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import io.github.tardosakan.jobfinder.model.ThemeChoice
import io.github.tardosakan.jobfinder.ui.plural
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MeScreenTest {
    @get:Rule val compose = createComposeRule()

    /** What the screen reported, in order: "theme LIGHT", "filters", … */
    private val calls = mutableListOf<String>()

    private fun showMe(run: RunStatus? = RunStatus(RunLevel.OK, "Today 07:00", 3)) {
        compose.setScreen {
            MeScreen(
                greeting = "Good evening",
                run = run,
                theme = ThemeChoice.DARK,
                onTheme = { calls += "theme $it" },
                morning = true,
                onMorning = { calls += "morning $it" },
                applied = true,
                onApplied = { calls += "applied $it" },
                onFilters = { calls += "filters" },
                onMasterCv = { calls += "master cv" },
                onPhoto = { calls += "photo" },
                onBack = { calls += "back" }
            )
        }
    }

    @Test
    fun showsTheGreeting() {
        showMe()
        compose.onNodeWithText("Good evening").assertIsDisplayed()
    }

    @Test
    fun lightAsksForTheLightTheme() {
        showMe()

        compose.onNodeWithText(text(R.string.me_light)).performClick()

        assertEquals(listOf("theme ${ThemeChoice.LIGHT}"), calls)
    }

    @Test
    fun theMorningSwitchShowsOnAndOffSwitchesItOff() {
        showMe()
        // The last card: below the fold on a small screen.
        compose.onNodeWithText(text(R.string.me_morning)).performScrollTo().assertIsDisplayed()

        // Two switches show On | Off: the morning one is the first.
        compose.onAllNodesWithText(text(R.string.me_off))[0].performScrollTo().performClick()

        assertEquals(listOf("morning false"), calls)
    }

    @Test
    fun theAppliedSwitchShowsOnAndOffSwitchesItOff() {
        showMe()
        compose.onNodeWithText(text(R.string.me_applied)).performScrollTo().assertIsDisplayed()

        compose.onAllNodesWithText(text(R.string.me_off))[1].performScrollTo().performClick()

        assertEquals(listOf("applied false"), calls)
    }

    @Test
    fun filtersItemOpensFilters() {
        showMe()

        compose.onNodeWithText(text(R.string.filters_title)).performClick()

        assertEquals(listOf("filters"), calls)
    }

    @Test
    fun aWarningRunShowsItsProblems() {
        val problem = "inbox: left 7 emails in the inbox"
        showMe(RunStatus(RunLevel.WARNING, "Yesterday 07:01", 9, listOf(problem)))

        compose.onNodeWithText(
            plural(R.plurals.status_warning, 9, "Yesterday 07:01", 9)
        ).assertIsDisplayed()
        compose.onNodeWithText(problem).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.status_details)).assertIsDisplayed()
    }

    @Test
    fun aGoodRunShowsNoBanner() {
        showMe()

        compose.onNodeWithText(text(R.string.status_details)).assertDoesNotExist()
    }

    @Test
    fun cvItemsOpenTheirScreens() {
        showMe()

        compose.onNodeWithText(text(R.string.me_master_cv)).performClick()
        compose.onNodeWithText(text(R.string.me_photo)).performClick()

        assertEquals(listOf("master cv", "photo"), calls)
    }
}
