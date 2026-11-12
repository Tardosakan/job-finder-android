package io.github.tardosakan.jobfinder.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.tardosakan.jobfinder.MainDispatcherRule
import io.github.tardosakan.jobfinder.data.SettingsRepository
import io.github.tardosakan.jobfinder.model.Settings
import io.github.tardosakan.jobfinder.model.ThemeChoice
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The Activity's settings: null until read once, then each change as it is saved. */
@OptIn(ExperimentalCoroutinesApi::class) // MainDispatcherRule
class SettingsViewModelTest {
    @get:Rule
    val rule = MainDispatcherRule()

    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.repository() = SettingsRepository(
        PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(folder.root, "settings.preferences_pb") }
        )
    )

    @Test
    fun nullUntilReadThenTheStoredSettings() = runTest(rule.dispatcher) {
        val viewModel = SettingsViewModel(repository())
        assertNull(viewModel.settings.value)
        assertEquals(Settings(), viewModel.settings.filterNotNull().first())
    }

    @Test
    fun aChoiceReachesTheSettings() = runTest(rule.dispatcher) {
        val viewModel = SettingsViewModel(repository())
        viewModel.setTheme(ThemeChoice.LIGHT)
        val chosen = Settings(ThemeChoice.LIGHT)
        assertEquals(chosen, viewModel.settings.filterNotNull().first { it == chosen })
    }

    @Test
    fun switchingTheMorningNotificationOffReachesTheSettings() = runTest(rule.dispatcher) {
        val viewModel = SettingsViewModel(repository())
        viewModel.setMorning(false)
        val off = Settings(morning = false)
        assertEquals(off, viewModel.settings.filterNotNull().first { it == off })
    }

    @Test
    fun switchingTheAppliedNotificationOffReachesTheSettings() = runTest(rule.dispatcher) {
        val viewModel = SettingsViewModel(repository())
        viewModel.setApplied(false)
        val off = Settings(applied = false)
        assertEquals(off, viewModel.settings.filterNotNull().first { it == off })
    }
}
