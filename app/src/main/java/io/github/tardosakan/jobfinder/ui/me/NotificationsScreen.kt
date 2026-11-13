package io.github.tardosakan.jobfinder.ui.me

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.ui.ChoiceSwitch
import io.github.tardosakan.jobfinder.ui.SettingsViewModel
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * Notifications with the app's shared [settingsViewModel]: each switch shows the kept choice
 * (On until one is made) and a tap saves it. Back calls [onBack].
 */
@Composable
fun NotificationsRoute(settingsViewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    NotificationsScreen(
        morning = settings?.morning ?: true,
        onMorning = settingsViewModel::setMorning,
        applied = settings?.applied ?: true,
        onApplied = settingsViewModel::setApplied,
        onBack = onBack
    )
}

/**
 * Notifications, opened from Me: the top bar (Back for [onBack], "Notifications") and one
 * card with the Morning notification's On | Off ([morning]; a tap calls [onMorning]) and the
 * Applied notification's ([applied], [onApplied]).
 */
@Composable
fun NotificationsScreen(
    morning: Boolean,
    onMorning: (Boolean) -> Unit,
    applied: Boolean,
    onApplied: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(R.string.me_notifications), onBack = onBack) }
    ) { contentPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(contentPadding)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerLow,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OnOff(R.string.me_morning, morning, onMorning)
                OnOff(R.string.me_applied, applied, onApplied)
            }
        }
    }
}

/** One notification's name and its On | Off. */
@Composable
private fun OnOff(@StringRes name: Int, on: Boolean, onSelect: (Boolean) -> Unit) {
    Text(stringResource(name), style = MaterialTheme.typography.bodyMedium)
    ChoiceSwitch(
        choices = listOf(true, false),
        selected = on,
        icon = { if (it) R.drawable.ic_check else R.drawable.ic_close },
        label = {
            if (it) stringResource(R.string.me_on) else stringResource(R.string.me_off)
        },
        onSelect = onSelect
    )
}

@Preview(name = "Notifications", showSystemUi = true)
@Composable
private fun NotificationsScreenPreview() {
    JobFinderTheme {
        Surface {
            NotificationsScreen(
                morning = true,
                onMorning = {},
                applied = false,
                onApplied = {},
                onBack = {}
            )
        }
    }
}
