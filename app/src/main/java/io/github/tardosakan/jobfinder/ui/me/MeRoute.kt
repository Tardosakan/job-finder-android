package io.github.tardosakan.jobfinder.ui.me

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tardosakan.jobfinder.greeting
import io.github.tardosakan.jobfinder.model.ThemeChoice
import io.github.tardosakan.jobfinder.ui.SettingsViewModel
import io.github.tardosakan.jobfinder.ui.status.StatusViewModel
import java.time.LocalTime

/**
 * Me with the app's shared ViewModels: the theme from [settingsViewModel] (a tap saves the
 * choice), the run from [statusViewModel] (asked again when Me opens). Back calls [onBack],
 * the Filters item [onFilters], the CV items [onMasterCv] and [onPhoto].
 */
@Composable
fun MeRoute(
    settingsViewModel: SettingsViewModel,
    statusViewModel: StatusViewModel,
    onBack: () -> Unit,
    onFilters: () -> Unit,
    onMasterCv: () -> Unit,
    onPhoto: () -> Unit
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val status by statusViewModel.status.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { statusViewModel.refresh() }
    // Not chosen yet: the switch shows the phone's, the one in effect.
    val phone = if (isSystemInDarkTheme()) ThemeChoice.DARK else ThemeChoice.LIGHT
    // Once per visit: the hour doesn't need watching while Me is open.
    val hello = remember { greeting(null, LocalTime.now().hour) }
    MeScreen(
        greeting = hello,
        run = status?.run,
        theme = settings?.theme ?: phone,
        onTheme = settingsViewModel::setTheme,
        morning = settings?.morning ?: true,
        onMorning = settingsViewModel::setMorning,
        applied = settings?.applied ?: true,
        onApplied = settingsViewModel::setApplied,
        onFilters = onFilters,
        onMasterCv = onMasterCv,
        onPhoto = onPhoto,
        onBack = onBack
    )
}
