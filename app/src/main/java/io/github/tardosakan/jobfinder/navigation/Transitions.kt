package io.github.tardosakan.jobfinder.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith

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
