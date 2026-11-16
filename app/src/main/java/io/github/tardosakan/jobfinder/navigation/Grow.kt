package io.github.tardosakan.jobfinder.navigation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp

/** How long Saved or Me takes to grow out of its icon (and to shrink back into it). */
const val GROW_MS = 450

/** Material 3's emphasized curve: quick at first, a long soft landing. */
val GrowEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Up to this share of the grow the corners stay card-round; after it they square off. */
private const val ROUND_UNTIL = 0.8f

/**
 * Where the growing screen's edge is at [progress] (0 = the icon, 1 = the whole screen):
 * each side moves in a straight line from [origin] to [full]. With no [origin] (the icon
 * was never drawn) it grows from [full]'s top-right corner, where the icons are.
 */
fun growRect(origin: Rect?, full: Rect, progress: Float): Rect {
    val start = origin ?: Rect(Offset(full.right, full.top), Offset(full.right, full.top))
    return lerp(start, full, progress)
}

/**
 * The growing screen's corner radius at [progress]: from [originRadius] (round like the
 * icon) to [cardRadius] by 80 % of the way, then down to 0, so the screen ends square.
 */
fun growCorner(originRadius: Float, cardRadius: Float, progress: Float): Float =
    if (progress <= ROUND_UNTIL) {
        lerp(originRadius, cardRadius, progress / ROUND_UNTIL)
    } else {
        lerp(cardRadius, 0f, (progress - ROUND_UNTIL) / (1f - ROUND_UNTIL))
    }
