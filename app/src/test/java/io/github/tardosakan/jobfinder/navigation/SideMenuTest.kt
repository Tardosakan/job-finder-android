package io.github.tardosakan.jobfinder.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** Me as a side menu from the right, over the Feed (the author's pick, 2026-11-19). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SideMenuTest {
    @get:Rule val compose = createComposeRule()

    private var open by mutableStateOf(false)
    private var closes = 0

    private fun show() {
        compose.setContent {
            Box(Modifier.fillMaxSize().testTag("screen")) {
                Text("the feed")
                SideMenu(open = open, onClose = {
                    closes++
                    open = false
                }, closeLabel = "Close") {
                    Text("me", Modifier.testTag("menu"))
                }
            }
        }
    }

    @Test
    fun closedShowsNothing() {
        show()
        compose.onNodeWithText("me").assertDoesNotExist()
    }

    @Test
    fun openShowsTheMenuAtTheRightWithTheFeedVisibleAtTheLeft() {
        show()
        open = true
        compose.waitForIdle()

        compose.onNodeWithText("me").assertExists()
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val menu = compose.onNodeWithTag("menu").getBoundsInRoot()
        // The menu starts at 18 % of the width: the Feed shows at the left edge.
        val left = (menu.left - screen.left) / (screen.right - screen.left)
        assertTrue("menu starts at $left of the width", left in 0.17f..0.19f)
    }

    @Test
    fun aTapOnTheFeedStripCloses() {
        show()
        open = true
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()

        assertEquals(1, closes)
        compose.onNodeWithText("me").assertDoesNotExist()
    }
}
