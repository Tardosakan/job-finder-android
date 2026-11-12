package io.github.tardosakan.jobfinder.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The email-marked decision ids the watcher has seen, in a real (temporary) DataStore file. */
class AppliedSeenTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.store(): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = backgroundScope,
        produceFile = { File(folder.root, "settings.preferences_pb") }
    )

    @Test
    fun nothingSeenBeforeTheFirstLook() = runTest {
        assertNull(CvSeenStore(store()).appliedSeen())
    }

    @Test
    fun theIdsAreReadBack() = runTest {
        val seen = CvSeenStore(store())
        seen.setAppliedSeen(setOf(3L, 7L))
        assertEquals(setOf(3L, 7L), seen.appliedSeen())
    }

    @Test
    fun anEmptySetIsNotNull() = runTest {
        // "Looked once, nothing marked by email" is not "never looked".
        val seen = CvSeenStore(store())
        seen.setAppliedSeen(emptySet())
        assertEquals(emptySet<Long>(), seen.appliedSeen())
    }

    @Test
    fun garbageReadsAsNull() = runTest {
        val file = store()
        file.edit { it[stringPreferencesKey("applied_seen")] = "not a list" }
        assertNull(CvSeenStore(file).appliedSeen())
    }
}
