package io.github.tardosakan.jobfinder.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigation3.runtime.NavKey

/** How long a change of screen takes (Material's shared axis: 300 ms). */
private const val AXIS_MS = 300

/** The leaving screen is gone by then; the new one fades in over the rest. */
private const val AXIS_OUT_MS = 90

/** How far the screens move: a short nudge (about 35 dp on a phone), not a whole width. */
private fun nudge(width: Int): Int = width / 12

/**
 * Opening a screen, as Google's own apps do it (Material's "shared axis X"): the new screen
 * comes in a short way from the right as it fades in, the old one moves a little left as it
 * fades out. One spec for every screen, so they all move the same way. Before 2026-11-19 a
 * screen slid in its whole width (the author asked for motion "like well-known apps").
 */
fun forwardSlide(): ContentTransform = axis(forward = true)

/**
 * Going back (the arrow, the system Back, or the back gesture): the mirror of
 * [forwardSlide], the screen fades out to the right and the one below comes back.
 */
fun backSlide(): ContentTransform = axis(forward = false)

private fun axis(forward: Boolean): ContentTransform {
    val sign = if (forward) 1 else -1
    val enter =
        slideInHorizontally(tween(AXIS_MS, easing = FastOutSlowInEasing)) { sign * nudge(it) } +
            fadeIn(tween(AXIS_MS - AXIS_OUT_MS, AXIS_OUT_MS, LinearOutSlowInEasing))
    val exit =
        slideOutHorizontally(tween(AXIS_MS, easing = FastOutSlowInEasing)) { -sign * nudge(it) } +
            fadeOut(tween(AXIS_OUT_MS, easing = FastOutLinearInEasing))
    return enter togetherWith exit
}

/** How one screen gives way to the next. */
enum class Motion {
    /** Saved or Me grows out of its icon on the Feed (and shrinks back into it). */
    GROW,

    /** The usual sideways slide. */
    SLIDE
}

/**
 * How the screen changes from [from] (the top before) to [to] (the top after): GROW between
 * the Feed and Saved or Me, either way; SLIDE for everything else, and when either is
 * unknown (null).
 */
fun motionFor(from: NavKey?, to: NavKey?): Motion {
    val grown = setOf(SavedKey, MeKey)
    val opening = from == FeedKey && to in grown
    val closing = from in grown && to == FeedKey
    return if (opening || closing) Motion.GROW else Motion.SLIDE
}

/**
 * Opening Saved or Me from its icon: nothing fades or slides, the Feed stays put until the
 * end, and the new screen's own clip (`growsFrom`) does all the moving.
 */
fun growOpen(): ContentTransform = EnterTransition.None togetherWith holdFor(GROW_MS)

/**
 * Back from Saved or Me to the Feed: as [growOpen]. `targetContentZIndex` asks for the Feed
 * below the shrinking screen; the final review of step 21 found Navigation3 ignores it (the
 * shrinking screen stays on top anyway), so it only states the intent.
 */
fun growClose(): ContentTransform = ContentTransform(
    targetContentEnter = EnterTransition.None,
    initialContentExit = holdFor(GROW_MS),
    targetContentZIndex = -1f
)

/**
 * Meant to keep the screen that is leaving on screen, unchanged, for [ms]: a "fade" from
 * full to full (Compose's own KeepUntilTransitionsFinished is internal). The final review
 * of step 21 found it changes nothing: the grow's own clip already keeps the Feed showing.
 * Kept as a guard until a phone check without it.
 */
private fun holdFor(ms: Int): ExitTransition = fadeOut(tween(ms), targetAlpha = 1f)
