package io.github.tardosakan.jobfinder.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.tardosakan.jobfinder.model.Settings
import io.github.tardosakan.jobfinder.model.ThemeChoice
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The settings in a real DataStore file (a temporary one): read, written, kept. */
class SettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "settings.preferences_pb") }

    // Lives as long as the test's backgroundScope: one DataStore per file at a time.
    private fun TestScope.store(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })

    @Test
    fun anEmptyStoreGivesTheDefaults() = runTest {
        assertEquals(Settings(theme = null), SettingsRepository(store()).settings.first())
    }

    @Test
    fun aThemeIsReadBack() = runTest {
        val repository = SettingsRepository(store())
        repository.setTheme(ThemeChoice.LIGHT)
        assertEquals(ThemeChoice.LIGHT, repository.settings.first().theme)
        repository.setTheme(ThemeChoice.DARK)
        assertEquals(ThemeChoice.DARK, repository.settings.first().theme)
    }

    @Test
    fun theMorningNotificationIsOnUntilSwitchedOff() = runTest {
        val repository = SettingsRepository(store())
        assertEquals(true, repository.settings.first().morning)
        repository.setMorning(false)
        assertEquals(false, repository.settings.first().morning)
        repository.setMorning(true)
        assertEquals(true, repository.settings.first().morning)
    }

    @Test
    fun theAppliedNotificationIsOnUntilSwitchedOff() = runTest {
        val repository = SettingsRepository(store())
        assertEquals(true, repository.settings.first().applied)
        repository.setApplied(false)
        assertEquals(false, repository.settings.first().applied)
    }

    @Test
    fun theChoiceIsKeptForTheNextStart() {
        // Each runTest ends its backgroundScope, and with it the first DataStore: as the
        // app closing. A new one on the same file is the next start.
        runTest { SettingsRepository(store()).setTheme(ThemeChoice.LIGHT) }
        runTest {
            assertEquals(ThemeChoice.LIGHT, SettingsRepository(store()).settings.first().theme)
        }
    }

    @Test
    fun anUnknownStoredTextReadsAsTheDefault() = runTest {
        // A newer app's choice, or a typo: never a crash.
        val store = store()
        store.edit { it[stringPreferencesKey("theme")] = "sepia" }
        assertEquals(Settings(), SettingsRepository(store).settings.first())
    }
}
