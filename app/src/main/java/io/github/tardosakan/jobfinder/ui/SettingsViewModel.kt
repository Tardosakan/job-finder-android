package io.github.tardosakan.jobfinder.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.data.SettingsRepository
import io.github.tardosakan.jobfinder.model.Settings
import io.github.tardosakan.jobfinder.model.ThemeChoice
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The kept choices for the whole app: made in the Activity's store, so the theme
 * (`MainActivity`) and Me's switch (step 10b, Task 5) read the same one.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(private val repository: SettingsRepository) :
    ViewModel() {
    /** `null` until the file has been read once: the app draws nothing until then (no flash). */
    val settings: StateFlow<Settings?> =
        repository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    /** Saves [theme]; [settings] shows it once it is written. */
    fun setTheme(theme: ThemeChoice) {
        viewModelScope.launch { repository.setTheme(theme) }
    }

    /** Turns the morning notification on or off; [settings] shows it once it is written. */
    fun setMorning(on: Boolean) {
        viewModelScope.launch { repository.setMorning(on) }
    }

    /** Turns the "marked applied" notification on or off. */
    fun setApplied(on: Boolean) {
        viewModelScope.launch { repository.setApplied(on) }
    }
}
