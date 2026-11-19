package io.github.tardosakan.jobfinder.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** The grow's specs in a small NavDisplay of their own (no Hilt), as `AppNav` wires them. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GrowNavTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var backStack: MutableList<NavKey>
    private var feedTaps = 0

    private fun showNav() {
        compose.setContent {
            val stack = rememberNavBackStack(FeedKey)
            backStack = stack
            val origins = remember { IconOrigins() }
            CompositionLocalProvider(LocalIconOrigins provides origins) {
                Box {
                    NavDisplay(
                        backStack = stack,
                        onBack = { stack.removeLastOrNull() },
                        transitionSpec = {
                            origins.motion = motionFor(initialState.topKey(), targetState.topKey())
                            if (origins.motion == Motion.GROW) growOpen() else forwardSlide()
                        },
                        popTransitionSpec = {
                            origins.motion = motionFor(initialState.topKey(), targetState.topKey())
                            if (origins.motion == Motion.GROW) growClose() else backSlide()
                        },
                        entryProvider =
                            entryProvider {
                                entry<FeedKey>(metadata = mapOf(TOP_KEY to FeedKey)) {
                                    Text("the feed", Modifier.clickable { feedTaps++ })
                                }
                                entry<SavedKey>(metadata = mapOf(TOP_KEY to SavedKey)) {
                                    Box(Modifier.fillMaxSize().growsFrom(SavedKey)) {
                                        Text("saved")
                                    }
                                }
                            }
                    )
                    TapGuard()
                }
            }
        }
    }

    /** Moves the clock [ms] ahead one frame at a time, as a phone draws. */
    private fun frames(ms: Long) {
        repeat((ms / 16).toInt()) { compose.mainClock.advanceTimeByFrame() }
    }

    @Test
    fun theFeedStaysWhileSavedGrows() {
        showNav()
        compose.mainClock.autoAdvance = false

        compose.runOnIdle { backStack.add(SavedKey) }
        compose.waitForIdle() // hands the change to Compose (the clock stays put)
        frames(GROW_MS * 2L / 3)

        compose.onNodeWithText("saved").assertExists()
        compose.onNodeWithText("the feed").assertExists()
    }

    @Test
    fun theFeedIsThereWhileSavedShrinks() {
        showNav()
        compose.runOnIdle { backStack.add(SavedKey) }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false

        compose.runOnIdle { backStack.removeLastOrNull() }
        compose.waitForIdle() // hands the change to Compose (the clock stays put)
        frames(GROW_MS * 2L / 3)

        compose.onNodeWithText("saved").assertExists()
        compose.onNodeWithText("the feed").assertExists()
    }

    @Test
    fun aTapDuringTheGrowDoesNotReachTheFeed() {
        // The author, 2026-11-19 log: taps beside the growing shape reached the Feed.
        showNav()
        compose.mainClock.autoAdvance = false

        compose.runOnIdle { backStack.add(SavedKey) }
        compose.waitForIdle()
        frames(GROW_MS / 3L)
        compose.onNodeWithText("the feed").performClick()

        assertEquals(0, feedTaps)
    }

    @Test
    fun aTapOnTheFeedAfterTheShrinkWorks() {
        showNav()
        compose.runOnIdle { backStack.add(SavedKey) }
        compose.waitForIdle()
        compose.runOnIdle { backStack.removeLastOrNull() }
        compose.waitForIdle()

        compose.onNodeWithText("the feed").performClick()

        assertEquals(1, feedTaps)
    }
}
