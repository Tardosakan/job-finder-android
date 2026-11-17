package io.github.tardosakan.jobfinder.ui.me

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale
import javax.inject.Inject

/** The languages the app speaks, as the server names them. */
val APP_LANGUAGES = listOf("hu", "en")

/**
 * The app's own language (Android's per-app language), apart from the phone's: a seam, so
 * [LanguageViewModel] is tested without Android.
 */
interface AppLanguage {
    /** "hu" or "en": the language the app shows now. */
    fun current(): String

    /** Switches the app to [tag]; Android redraws the screens in it. */
    fun apply(tag: String)
}

/**
 * The real one, through AppCompat: on Android 13+ the system keeps the choice (it shows in
 * the phone's App languages too); before that AppCompat keeps it (`autoStoreLocales`).
 */
class AndroidAppLanguage @Inject constructor() : AppLanguage {
    override fun current(): String {
        val chosen = AppCompatDelegate.getApplicationLocales()[0] ?: Locale.getDefault()
        return if (chosen.language == "hu") "hu" else "en"
    }

    override fun apply(tag: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }
}
