package io.github.tardosakan.jobfinder.ui.feed

import io.github.tardosakan.jobfinder.model.Swipe
import kotlin.math.abs

/** Share of the card's width a drag must pass for a release to decide (as on the web). */
const val SWIPE_THRESHOLD = 0.3f

/** From this far (dp) the dragged card says what a release would do (the web's 40 px). */
const val INTENT_DP = 40f

/** How big the card behind the top one is while the top card stands still. */
const val NEXT_CARD_SCALE = 0.95f

/** The most the card tilts while dragged, in degrees either way. */
const val MAX_TILT = 3f

/**
 * What releasing the card at [offsetX] (pixels, + = right) decides, on a card [width]
 * pixels wide: LIKE past the threshold to the right, PASS past it to the left, `null`
 * (spring back) otherwise. Exactly at the threshold is not past it.
 */
fun swipeOnRelease(offsetX: Float, width: Float): Swipe? {
    val limit = width * SWIPE_THRESHOLD
    return when {
        offsetX > limit -> Swipe.LIKE
        offsetX < -limit -> Swipe.PASS
        else -> null
    }
}

/** The card's tilt in degrees for [offsetX] dp: offset / 20, at most [MAX_TILT] either way. */
fun tiltFor(offsetX: Float): Float = (offsetX / 20f).coerceIn(-MAX_TILT, MAX_TILT)

/** The intent the card shows while dragged [offsetX] dp: from [INTENT_DP] on, else `null`. */
fun intentFor(offsetX: Float): Swipe? = when {
    offsetX >= INTENT_DP -> Swipe.LIKE
    offsetX <= -INTENT_DP -> Swipe.PASS
    else -> null
}

/**
 * How far the card behind has grown while the top card is dragged [offsetX] pixels on a card
 * [width] pixels wide: 0 in place, 1 (full size) from the deciding line on, either way. A
 * card not measured yet (width 0) gives 0.
 */
fun nextCardProgress(offsetX: Float, width: Float): Float {
    if (width <= 0f) return 0f
    return (abs(offsetX) / (width * SWIPE_THRESHOLD)).coerceIn(0f, 1f)
}

/**
 * True when the card that was on top ([previousTop]) is now the next one ([nextId]): Undo
 * put a card back on top of it. That card starts full size and shrinks to its resting
 * size, instead of dropping to it in one frame.
 */
fun oldTopWentBehind(previousTop: Long?, nextId: Long?): Boolean =
    previousTop != null && nextId == previousTop

/**
 * True when a drag from [before] to [after] (pixels, + = right) on a card [width] pixels
 * wide has just gone past the line: [after] is past it on one side and [before] was not
 * past it on that same side. Exactly at the line is not past it.
 */
fun crossedThreshold(before: Float, after: Float, width: Float): Boolean {
    val now = swipeOnRelease(after, width)
    return now != null && now != swipeOnRelease(before, width)
}
