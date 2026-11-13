package io.github.tardosakan.jobfinder.ui.me

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationsScreenTest {
    @get:Rule val compose = createComposeRule()

    /** What the screen reported, in order: "morning false", "back", … */
    private val calls = mutableListOf<String>()

    private fun showNotifications() {
        compose.setScreen {
            NotificationsScreen(
                morning = true,
                onMorning = { calls += "morning $it" },
                applied = true,
                onApplied = { calls += "applied $it" },
                onBack = { calls += "back" }
            )
        }
    }

    @Test
    fun showsItsTitleAndBothSwitches() {
        showNotifications()

        compose.onNodeWithText(text(R.string.me_notifications)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.me_morning)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.me_applied)).assertIsDisplayed()
    }

    @Test
    fun theMorningSwitchSwitchesItOff() {
        showNotifications()

        // Two switches show On | Off: the morning one is the first.
        compose.onAllNodesWithText(text(R.string.me_off))[0].performClick()

        assertEquals(listOf("morning false"), calls)
    }

    @Test
    fun theAppliedSwitchSwitchesItOff() {
        showNotifications()

        compose.onAllNodesWithText(text(R.string.me_off))[1].performClick()

        assertEquals(listOf("applied false"), calls)
    }

    @Test
    fun backGoesBack() {
        showNotifications()

        compose.onNodeWithContentDescription(text(R.string.detail_back)).performClick()

        assertEquals(listOf("back"), calls)
    }
}
