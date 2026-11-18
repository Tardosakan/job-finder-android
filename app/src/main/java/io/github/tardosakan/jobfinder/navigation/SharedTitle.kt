package io.github.tardosakan.jobfinder.navigation

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigation3.ui.LocalNavAnimatedContentScope

/**
 * The app's shared-transition scope (`AppNav`'s `SharedTransitionLayout`); `null` outside
 * it (a screen shown alone, as in its tests), where nothing flies.
 */
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The key a job's title shares between the Feed and its detail. */
fun sharedTitleKey(postingId: Long): String = "job-title-$postingId"

/**
 * A job's title that flies from the Feed (a card or a row) into its detail and back:
 * the same key on both screens, its bounds scaled between the two text sizes. A plain
 * modifier outside `AppNav`.
 */
@Composable
fun Modifier.sharedTitle(postingId: Long): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val entry = LocalNavAnimatedContentScope.current
    return with(shared) {
        this@sharedTitle.sharedBounds(
            rememberSharedContentState(sharedTitleKey(postingId)),
            animatedVisibilityScope = entry,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds()
        )
    }
}
