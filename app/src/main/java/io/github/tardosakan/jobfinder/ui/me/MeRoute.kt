package io.github.tardosakan.jobfinder.ui.me

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tardosakan.jobfinder.DayPart
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.dayPart
import io.github.tardosakan.jobfinder.model.ThemeChoice
import io.github.tardosakan.jobfinder.ui.SettingsViewModel
import io.github.tardosakan.jobfinder.ui.status.StatusViewModel
import java.time.LocalTime

/**
 * Me with the app's shared ViewModels: the theme from [settingsViewModel] (a tap saves the
 * choice), the run from [statusViewModel] (asked again when Me opens). Back calls [onBack],
 * the Filters item [onFilters], My searches [onSearches], the CV items [onMasterCv] and [onPhoto], the Settings
 * item [onSettings].
 */
@Composable
fun MeRoute(
    settingsViewModel: SettingsViewModel,
    statusViewModel: StatusViewModel,
    onBack: () -> Unit,
    onFilters: () -> Unit,
    onSearches: () -> Unit,
    onMasterCv: () -> Unit,
    onPhoto: () -> Unit,
    onSettings: () -> Unit
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val status by statusViewModel.status.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { statusViewModel.refresh() }
    // Not chosen yet: the switch shows the phone's, the one in effect.
    val phone = if (isSystemInDarkTheme()) ThemeChoice.DARK else ThemeChoice.LIGHT
    // Once per visit: the hour doesn't need watching while Me is open.
    val part = remember { dayPart(LocalTime.now().hour) }
    val hello = stringResource(
        when (part) {
            DayPart.MORNING -> R.string.greeting_morning
            DayPart.AFTERNOON -> R.string.greeting_afternoon
            DayPart.EVENING -> R.string.greeting_evening
        }
    )
    MeScreen(
        greeting = hello,
        run = status?.run,
        theme = settings?.theme ?: phone,
        onTheme = settingsViewModel::setTheme,
        onFilters = onFilters,
        onSearches = onSearches,
        onMasterCv = onMasterCv,
        onPhoto = onPhoto,
        onSettings = onSettings,
        onBack = onBack
    )
}
