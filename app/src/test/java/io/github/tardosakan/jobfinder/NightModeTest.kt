package io.github.tardosakan.jobfinder

import androidx.appcompat.app.AppCompatDelegate
import io.github.tardosakan.jobfinder.model.ThemeChoice
import org.junit.Assert.assertEquals
import org.junit.Test

/** The platform's own views (the paste toolbar) follow the app's theme, not the phone's. */
class NightModeTest {
    @Test
    fun eachChoiceHasItsNightMode() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, nightModeOf(ThemeChoice.DARK))
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, nightModeOf(ThemeChoice.LIGHT))
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, nightModeOf(null))
    }
}
