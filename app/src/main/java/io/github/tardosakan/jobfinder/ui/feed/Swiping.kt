package io.github.tardosakan.jobfinder.ui.feed

import io.github.tardosakan.jobfinder.model.Swipe

/** Share of the card's width a drag must pass for a release to decide (as on the web). */
const val SWIPE_THRESHOLD = 0.3f

/** From this far (dp) the dragged card says what a release would do (the web's 40 px). */
const val INTENT_DP = 40f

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
