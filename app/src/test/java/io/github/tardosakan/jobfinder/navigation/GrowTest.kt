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

    @Test
    fun theContentFadesInOverTheFirstPart() {
        // As Google's container transform: the screen's content shows early, not at the end.
        assertEquals(0f, growAlpha(0f), 0.01f)
        assertEquals(0.5f, growAlpha(0.15f), 0.01f)
        assertEquals(1f, growAlpha(0.3f), 0.01f)
        assertEquals(1f, growAlpha(1f), 0.01f)
    }

    @Test
    fun theStartIsTheIconNotItsTouchTarget() {
        // A 48 dp button (here 120 px) around a 24 dp icon (60 px): the grow starts at the icon.
        val button = Rect(860f, 80f, 980f, 200f)
        assertEquals(Rect(890f, 110f, 950f, 170f), iconRect(button, 60f))
    }

    @Test
    fun anIconBiggerThanItsButtonKeepsTheButton() {
        val button = Rect(0f, 0f, 100f, 100f)
        assertEquals(button, iconRect(button, 140f))
    }
}
