package io.github.tardosakan.jobfinder.ui.feed

/**
 * How many of [heights] (pixels, in order) fit one under the other in [available] pixels,
 * with [gap] pixels between two neighbours (not before the first, not after the last). Only
 * whole items count: the first one that doesn't fit ends the count.
 *
 * The card's key tasks ask this, so a task shows whole or not at all (never cut in half).
 */
fun wholeItemsThatFit(heights: List<Int>, gap: Int, available: Int): Int {
    var used = 0
    for ((index, height) in heights.withIndex()) {
        val needed = if (index == 0) height else gap + height
        if (used + needed > available) return index
        used += needed
    }
    return heights.size
}
