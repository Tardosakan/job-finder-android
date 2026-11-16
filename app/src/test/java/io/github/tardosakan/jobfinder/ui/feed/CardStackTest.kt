package io.github.tardosakan.jobfinder.ui.feed

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.model.Swipe
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CardStackTest {
    @get:Rule val compose = createComposeRule()

    private val top = sampleJobs.first()

    private fun showCards(
        onJobClick: (Long) -> Unit = { _ -> },
        onDecide: (Long, Swipe) -> Unit = { _, _ -> },
        canUndo: Boolean = false,
        onUndo: () -> Unit = {}
    ) {
        compose.setScreen {
            CardStack(sampleJobs, onJobClick, onDecide, canUndo = canUndo, onUndo = onUndo)
        }
    }

    @Test
    fun showsTheTopJobsTitle() {
        showCards()
        compose.onNodeWithText(top.title).assertIsDisplayed()
    }

    @Test
    fun tapOpensTheTopJob() {
        var opened: Long? = null
        showCards(onJobClick = { opened = it })

        compose.onNodeWithText(top.title).performClick()

        assertEquals(top.id, opened)
    }

    @Test
    fun swipeRightLikesTheTopJob() {
        var decided: Pair<Long, Swipe>? = null
        showCards(onDecide = { id, swipe -> decided = id to swipe })

        compose.onNodeWithText(top.title).performTouchInput { swipeRight() }
        compose.waitForIdle()

        assertEquals(top.id to Swipe.LIKE, decided)
    }

    @Test
    fun swipeLeftPassesTheTopJob() {
        var decided: Pair<Long, Swipe>? = null
        showCards(onDecide = { id, swipe -> decided = id to swipe })

        compose.onNodeWithText(top.title).performTouchInput { swipeLeft() }
        compose.waitForIdle()

        assertEquals(top.id to Swipe.PASS, decided)
    }

    @Test
    fun aShortDragDecidesNothing() {
        var decided: Pair<Long, Swipe>? = null
        showCards(onDecide = { id, swipe -> decided = id to swipe })

        // A fifth of the card's width: under the threshold (SWIPE_THRESHOLD), so it springs back
        compose.onNodeWithText(top.title).performTouchInput {
            swipeRight(startX = centerX, endX = centerX + width / 5f)
        }
        compose.waitForIdle()

        assertNull(decided)
        compose.onNodeWithText(top.title).assertIsDisplayed()
    }

    @Test
    fun undoIsOffWithNothingToUndo() {
        showCards()
        compose.onNodeWithContentDescription(text(R.string.notice_undo)).assertIsNotEnabled()
    }

    @Test
    fun undoTapCallsUndo() {
        var undone = 0
        showCards(canUndo = true, onUndo = { undone++ })

        compose.onNodeWithContentDescription(text(R.string.notice_undo)).performClick()

        assertEquals(1, undone)
    }

    @Test
    fun lastCardSwipesAlone() {
        var decided: Pair<Long, Swipe>? = null
        compose.setScreen {
            CardStack(sampleJobs.take(1), { _ -> }, { id, swipe -> decided = id to swipe })
        }

        compose.onNodeWithText(top.title).performTouchInput { swipeRight() }
        compose.waitForIdle()

        assertEquals(top.id to Swipe.LIKE, decided)
    }

    /** Writes down each tick the cards ask for, instead of buzzing. */
    private class RecordingHaptics : HapticFeedback {
        val types = mutableListOf<HapticFeedbackType>()

        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            types += hapticFeedbackType
        }
    }

    private fun showCardsFelt(haptics: HapticFeedback) {
        compose.setScreen {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                CardStack(sampleJobs, { _ -> }, { _, _ -> })
            }
        }
    }

    @Test
    fun swipeRightTicksOnceThenConfirms() {
        val haptics = RecordingHaptics()
        showCardsFelt(haptics)

        compose.onNodeWithText(top.title).performTouchInput { swipeRight() }
        compose.waitForIdle()

        assertEquals(
            listOf(HapticFeedbackType.GestureThresholdActivate, HapticFeedbackType.Confirm),
            haptics.types
        )
    }

    @Test
    fun buttonFlyOutOnlyConfirms() {
        val haptics = RecordingHaptics()
        showCardsFelt(haptics)

        compose.onNodeWithText(text(R.string.detail_like)).performClick()
        compose.waitForIdle()

        assertEquals(listOf(HapticFeedbackType.Confirm), haptics.types)
    }

    @Test
    fun aShortDragDoesNotTick() {
        val haptics = RecordingHaptics()
        showCardsFelt(haptics)

        compose.onNodeWithText(top.title).performTouchInput {
            swipeRight(startX = centerX, endX = centerX + width / 5f)
        }
        compose.waitForIdle()

        assertEquals(emptyList<HapticFeedbackType>(), haptics.types)
    }

    @Test
    fun movesInOneFrameAllCountAndTickOnce() {
        val haptics = RecordingHaptics()
        var decided: Pair<Long, Swipe>? = null
        compose.setScreen {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                CardStack(sampleJobs, { _ -> }, { id, swipe -> decided = id to swipe })
            }
        }
        // No frame between the moves: each must still add to the last one.
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText(top.title).performTouchInput {
            down(center)
            repeat(12) { moveBy(Offset(width / 20f, 0f)) }
            up()
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()

        assertEquals(top.id to Swipe.LIKE, decided)
        assertEquals(
            listOf(HapticFeedbackType.GestureThresholdActivate, HapticFeedbackType.Confirm),
            haptics.types
        )
    }
}
