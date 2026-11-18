package io.github.tardosakan.jobfinder.ui.me

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.core.os.LocaleListCompat
import dagger.hilt.android.qualifiers.ApplicationContext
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
class AndroidAppLanguage @Inject constructor(
    @param:ApplicationContext private val context: Context
) : AppLanguage {
    override fun current(): String {
        val chosen = AppCompatDelegate.getApplicationLocales()[0] ?: Locale.getDefault()
        return if (chosen.language == "hu") "hu" else "en"
    }

    override fun apply(tag: String) {
        rememberAppLanguage(context, tag)
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }
}

private const val LANGUAGE_PREFS = "app_language"
private const val LANGUAGE_KEY = "tag"

/** Keeps [tag] where a notification built with no screen open can read it. */
fun rememberAppLanguage(context: Context, tag: String) {
    context.getSharedPreferences(LANGUAGE_PREFS, Context.MODE_PRIVATE).edit {
        putString(LANGUAGE_KEY, tag)
    }
}

/**
 * This context in the app's own language. Android 13+ does that for every context; on
 * Android 8–12 a notification built in the background (no activity, so AppCompat hasn't
 * set the language yet) would come in the phone's language instead.
 */
fun Context.inAppLanguage(): Context {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return this
    val tag =
        getSharedPreferences(LANGUAGE_PREFS, Context.MODE_PRIVATE).getString(LANGUAGE_KEY, null)
            ?: AppCompatDelegate.getApplicationLocales()[0]?.toLanguageTag()
            ?: return this
    val config = Configuration(resources.configuration)
    config.setLocale(Locale.forLanguageTag(tag))
    return createConfigurationContext(config)
}
