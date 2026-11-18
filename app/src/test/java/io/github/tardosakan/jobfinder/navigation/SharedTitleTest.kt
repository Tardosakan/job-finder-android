package io.github.tardosakan.jobfinder.navigation

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.ui.detail.JobDetailScreen
import io.github.tardosakan.jobfinder.ui.detail.JobDetailUiState
import io.github.tardosakan.jobfinder.ui.detail.KnownTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** A job's title flies from the Feed into its detail: a small NavDisplay as AppNav's. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SharedTitleTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var backStack: MutableList<NavKey>
    private lateinit var shared: SharedTransitionScope

    private fun showNav() {
        compose.setContent {
            val stack = rememberNavBackStack(FeedKey)
            backStack = stack
            SharedTransitionLayout {
                shared = this
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    NavDisplay(
                        backStack = stack,
                        onBack = { stack.removeLastOrNull() },
                        sharedTransitionScope = this,
                        entryProvider =
                            entryProvider {
                                entry<FeedKey> {
                                    Text("Rendszergazda", Modifier.sharedTitle(101))
                                }
                                entry<JobKey> { key ->
                                    // As on a first open: still loading, the Feed's title known.
                                    JobDetailScreen(
                                        state = JobDetailUiState.Loading,
                                        onBack = {},
                                        onRetry = {},
                                        onDecide = {},
                                        known = KnownTitle(key.id, "Rendszergazda")
                                    )
                                }
                            }
                    )
                }
            }
        }
    }

    @Test
    fun theTitleIsSharedWhileTheDetailOpensAndNotAfter() {
        showNav()
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { backStack.add(JobKey(101)) }
        compose.waitForIdle() // hands the change to Compose (the clock stays put)
        // Frame by frame through the screen change: the title is shared on the way.
        var flew = false
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            flew = flew || shared.isTransitionActive
        }
        assertTrue(flew)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertFalse(shared.isTransitionActive)
        compose.onAllNodesWithText("Rendszergazda").assertCountEquals(1)
    }

    @Test
    fun theKeyIsThePosting() {
        assertEquals("job-title-101", sharedTitleKey(101))
    }
}
