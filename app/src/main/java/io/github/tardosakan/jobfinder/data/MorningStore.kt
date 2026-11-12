package io.github.tardosakan.jobfinder.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

private val ANNOUNCED = stringPreferencesKey("morning_announced")

/**
 * The day the morning notification last spoke, so it speaks at most once a day. In the same
 * settings file as [SettingsRepository], as ISO text ("2026-11-13").
 */
@Singleton
class MorningStore @Inject constructor(private val store: DataStore<Preferences>) {
    /** `null`: never, or a stored text that isn't a day. */
    suspend fun lastAnnounced(): LocalDate? = store.data.first()[ANNOUNCED]?.let {
        try {
            LocalDate.parse(it)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    suspend fun setLastAnnounced(day: LocalDate) {
        store.edit { it[ANNOUNCED] = day.toString() }
    }
}
