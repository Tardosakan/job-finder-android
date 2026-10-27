package io.github.tardosakan.jobfinder.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.tardosakan.jobfinder.model.Settings
import io.github.tardosakan.jobfinder.model.ThemeChoice
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

// The key in the settings file. The value is stored as text ("dark"), not as the enum's
// position, so reordering the enum never changes a stored choice.
private val THEME = stringPreferencesKey("theme")

/**
 * The choices the app keeps after it closes (Me's Dark | Light), in a DataStore file. Reads
 * are a [Flow]: a new value arrives after each change. Hilt makes one for the whole app
 * (`@Singleton`), from the store `AppModule` provides.
 */
@Singleton
class SettingsRepository @Inject constructor(private val store: DataStore<Preferences>) {
    /** The settings now and after each change; a stored text the app doesn't know reads as the default. */
    val settings: Flow<Settings> =
        store.data
            // An unreadable file must not stop the app: it starts with the defaults.
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { stored ->
                Settings(theme = ThemeChoice.entries.find { it.stored == stored[THEME] })
            }

    suspend fun setTheme(theme: ThemeChoice) {
        store.edit { it[THEME] = theme.stored }
    }
}

private val ThemeChoice.stored: String
    get() = when (this) {
        ThemeChoice.DARK -> "dark"
        ThemeChoice.LIGHT -> "light"
    }
