package io.github.tardosakan.jobfinder.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.tardosakan.jobfinder.data.network.apiJson
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

private val SEEN = stringPreferencesKey("cv_seen")
private val ASKED = booleanPreferencesKey("asked_notifications")
private val CV_LANGUAGE = stringPreferencesKey("cv_language")
private val APPLIED_SEEN = stringPreferencesKey("applied_seen")
private val BLOCKED_SINCE = stringPreferencesKey("notices_blocked_since")

/** Which language the Master CV showed last, so the next visit opens on it. */
interface CvLanguageMemory {
    suspend fun last(): String?

    suspend fun remember(language: String)

    /** Remembers nothing (tests, previews). */
    data object None : CvLanguageMemory {
        override suspend fun last(): String? = null

        override suspend fun remember(language: String) = Unit
    }
}

/**
 * What the CV watcher remembers between its runs (`cvNews`'s map, `appliedNews`'s ids and
 * since when the permission is off), whether the app has
 * asked for the notification permission, and the Master CV's last language. In the same
 * settings file as [SettingsRepository].
 */
@Singleton
class CvSeenStore @Inject constructor(private val store: DataStore<Preferences>) :
    CvLanguageMemory {
    override suspend fun last(): String? = store.data.first()[CV_LANGUAGE]

    override suspend fun remember(language: String) {
        store.edit { it[CV_LANGUAGE] = language }
    }

    suspend fun seen(): Map<String, String> = store.data.first()[SEEN]
        ?.let { runCatching { apiJson.decodeFromString<Map<String, String>>(it) }.getOrNull() }
        .orEmpty()

    suspend fun setSeen(seen: Map<String, String>) {
        store.edit { it[SEEN] = apiJson.encodeToString(seen) }
    }

    /** The email-marked decision ids seen last time; `null` before the first look. */
    suspend fun appliedSeen(): Set<Long>? = store.data.first()[APPLIED_SEEN]
        ?.let { runCatching { apiJson.decodeFromString<Set<Long>>(it) }.getOrNull() }

    suspend fun setAppliedSeen(ids: Set<Long>) {
        store.edit { it[APPLIED_SEEN] = apiJson.encodeToString(ids) }
    }

    /** When a look first found the notification permission off; `null`: it wasn't off. */
    suspend fun blockedSince(): LocalDateTime? = store.data.first()[BLOCKED_SINCE]
        ?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }

    /** Sets [blockedSince]; `null` forgets it. */
    suspend fun setBlockedSince(at: LocalDateTime?) {
        store.edit {
            if (at ==
                null
            ) {
                it.remove(BLOCKED_SINCE)
            } else {
                it[BLOCKED_SINCE] = at.toString()
            }
        }
    }

    suspend fun askedNotifications(): Boolean = store.data.first()[ASKED] == true

    suspend fun setAskedNotifications() {
        store.edit { it[ASKED] = true }
    }
}
