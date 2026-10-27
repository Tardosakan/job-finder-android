package io.github.tardosakan.jobfinder.ui.me

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import io.github.tardosakan.jobfinder.model.ThemeChoice
import io.github.tardosakan.jobfinder.ui.setScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MeScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun showMe(run: RunStatus? = RunStatus(RunLevel.OK, "Today 07:00", 3)) {
        compose.setScreen {
            MeScreen(
                greeting = "Good evening",
                run = run,
                theme = ThemeChoice.DARK,
                onTheme = {},
                onFilters = {},
                onBack = {}
            )
        }
    }

    @Test
    fun showsTheGreeting() {
        showMe()
        compose.onNodeWithText("Good evening").assertIsDisplayed()
    }
}
