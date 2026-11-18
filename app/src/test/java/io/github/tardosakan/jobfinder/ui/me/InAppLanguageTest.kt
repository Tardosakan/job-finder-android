package io.github.tardosakan.jobfinder.ui.me

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Notifications built in the background speak the app's language on Android 8–12 too. */
@RunWith(AndroidJUnit4::class)
class InAppLanguageTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    @Config(sdk = [31], qualifiers = "en")
    fun androidTwelveTakesTheAppsLanguageNotThePhones() {
        rememberAppLanguage(context, "hu")
        assertEquals("Önéletrajzok", context.inAppLanguage().getString(R.string.notify_channel))
    }

    @Test
    @Config(sdk = [31], qualifiers = "hu")
    fun englishChosenOnAHungarianPhone() {
        rememberAppLanguage(context, "en")
        assertEquals("CVs", context.inAppLanguage().getString(R.string.notify_channel))
    }
}
