package io.github.tardosakan.jobfinder.ui.cv

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

/** The crop's sums: which part of a 4000 × 3000 photo is inside a 300 px round frame. */
class CropTest {
    @Test
    fun centredAtCoverScale() {
        assertEquals(Rect(500f, 0f, 3500f, 3000f), cropRect(4000, 3000, 300f, 1f, Offset.Zero))
    }

    @Test
    fun zoomTwiceHalvesRect() {
        assertEquals(Rect(1250f, 750f, 2750f, 2250f), cropRect(4000, 3000, 300f, 2f, Offset.Zero))
    }

    @Test
    fun offsetClampsAtEdge() {
        // Dragged far right: the photo's left edge stops at the frame's.
        assertEquals(Rect(0f, 0f, 3000f, 3000f), cropRect(4000, 3000, 300f, 1f, Offset(1000f, 0f)))
    }

    @Test
    fun dragMovesTheRect() {
        // 30 px right in a 300 px frame showing 3000 px: the rect moves 300 px left.
        assertEquals(Rect(200f, 0f, 3200f, 3000f), cropRect(4000, 3000, 300f, 1f, Offset(30f, 0f)))
    }

    @Test
    fun scaleNeverBelowCover() {
        assertEquals(
            cropRect(4000, 3000, 300f, 1f, Offset.Zero),
            cropRect(4000, 3000, 300f, 0.5f, Offset.Zero)
        )
    }

    @Test
    fun clampOffsetKeepsTheFrameCovered() {
        // At scale 1 the 4000 × 3000 photo is drawn 400 × 300: it can move 50 px each way.
        assertEquals(Offset(50f, 0f), clampOffset(4000, 3000, 300f, 1f, Offset(80f, 20f)))
    }
}
