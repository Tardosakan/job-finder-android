package io.github.tardosakan.jobfinder.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The morning notification's remembered day, in a real (temporary) DataStore file. */
class MorningStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.store(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = backgroundScope,
        produceFile = { File(folder.root, "settings.preferences_pb") }
    )

    @Test
    fun nothingAnnouncedYet() = runTest {
        assertNull(MorningStore(store()).lastAnnounced())
    }

    @Test
    fun theDayIsReadBack() = runTest {
        val morning = MorningStore(store())
        morning.setLastAnnounced(LocalDate.of(2026, 11, 13))
        assertEquals(LocalDate.of(2026, 11, 13), morning.lastAnnounced())
    }

    @Test
    fun anUnreadableDayReadsAsNone() = runTest {
        val store = store()
        store.edit { it[stringPreferencesKey("morning_announced")] = "Friday" }
        assertNull(MorningStore(store).lastAnnounced())
    }
}
