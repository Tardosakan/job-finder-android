package io.github.tardosakan.jobfinder.ui.me

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
                onFilters = { calls += "filters" },
                onSearches = { calls += "searches" },
                onMasterCv = { calls += "master cv" },
                onPhoto = { calls += "photo" },
                onSettings = { calls += "settings" },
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

        // Below the fold on a small screen, under the Settings item.
        compose.onNodeWithText(text(R.string.me_light)).performScrollTo().performClick()

        assertEquals(listOf("theme ${ThemeChoice.LIGHT}"), calls)
    }

    @Test
    fun settingsItemOpensSettings() {
        showMe()

        compose.onNodeWithText(text(R.string.me_settings)).performScrollTo().performClick()

        assertEquals(listOf("settings"), calls)
    }

    @Test
    fun meHasNoSwitchesForNotifications() {
        showMe()

        // They live on the Settings screen now.
        compose.onNodeWithText(text(R.string.me_morning)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.me_applied)).assertDoesNotExist()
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

    @Test
    fun meOpensMySearches() {
        showMe()

        compose.onNodeWithText(text(R.string.searches_title)).performScrollTo().performClick()

        assertEquals(listOf("searches"), calls)
    }
}
