package io.github.tardosakan.jobfinder.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigation3.runtime.NavKey

/** How long a screen takes to slide in or out. */
private const val SLIDE_MS = 300

/**
 * Opening a screen: it slides in from the right, over the one below, which moves a little
 * left. One spec for every screen, so they all move the same way.
 */
fun forwardSlide(): ContentTransform = slideInHorizontally(tween(SLIDE_MS)) { it } togetherWith
    slideOutHorizontally(tween(SLIDE_MS)) { -it / 4 }

/**
 * Going back (the arrow, the system Back, or the back gesture): the screen slides out to the
 * right and the one below slides back in. The mirror of [forwardSlide].
 */
fun backSlide(): ContentTransform = slideInHorizontally(tween(SLIDE_MS)) { -it / 4 } togetherWith
    slideOutHorizontally(tween(SLIDE_MS)) { it }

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
