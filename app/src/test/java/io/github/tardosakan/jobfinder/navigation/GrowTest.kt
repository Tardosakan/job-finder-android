package io.github.tardosakan.jobfinder.navigation

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

class GrowTest {
    // A 1000 × 2000 px screen with the icon near its top-right corner.
    private val full = Rect(0f, 0f, 1000f, 2000f)
    private val icon = Rect(900f, 100f, 980f, 180f)

    @Test
    fun startIsTheIcon() {
        assertEquals(icon, growRect(icon, full, 0f))
    }

    @Test
    fun doneIsTheWholeScreen() {
        assertEquals(full, growRect(icon, full, 1f))
    }

    @Test
    fun halfwayIsBetween() {
        assertEquals(Rect(450f, 50f, 990f, 1090f), growRect(icon, full, 0.5f))
    }

    @Test
    fun noOriginGrowsFromTheCorner() {
        assertEquals(Rect(1000f, 0f, 1000f, 0f), growRect(null, full, 0f))
    }

    @Test
    fun cornerStartsRound() {
        assertEquals(40f, growCorner(40f, 28f, 0f), 0.01f)
    }

    @Test
    fun cornerIsCardRoundAt80() {
        assertEquals(28f, growCorner(40f, 28f, 0.8f), 0.01f)
    }

    @Test
    fun cornerIsSquareWhenDone() {
        assertEquals(0f, growCorner(40f, 28f, 1f), 0.01f)
    }
}
