package io.github.tardosakan.jobfinder.ui.me

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import io.github.tardosakan.jobfinder.model.ThemeChoice
import io.github.tardosakan.jobfinder.ui.ChoiceSwitch
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.status.StatusLine
import io.github.tardosakan.jobfinder.ui.status.statusLine
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * Me, as the web's Me page: the top bar (Back for [onBack], "Me"), the [greeting], the last
 * run's problems when [run] had any, the Filters item ([onFilters]), the CV items (Master CV:
 * [onMasterCv], Photo: [onPhoto]), Appearance with
 * Dark | Light (showing [theme], the one in effect; a tap calls [onTheme]) and Notifications
 * with the Morning notification's On | Off ([morning]; a tap calls [onMorning]) and the
 * Applied notification's ([applied], [onApplied]).
 */
@Composable
fun MeScreen(
    greeting: String,
    run: RunStatus?,
    theme: ThemeChoice,
    onTheme: (ThemeChoice) -> Unit,
    morning: Boolean,
    onMorning: (Boolean) -> Unit,
    applied: Boolean,
    onApplied: (Boolean) -> Unit,
    onFilters: () -> Unit,
    onMasterCv: () -> Unit,
    onPhoto: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(R.string.me_title), onBack = onBack) }
    ) { contentPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(contentPadding)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(greeting, style = MaterialTheme.typography.titleLarge)
            if (run != null && statusLine(run) == StatusLine.Problem) ProblemBanner(run)
            MeItem(R.drawable.ic_tune, R.string.filters_title, R.string.me_filters_sub, onFilters)
            MeItem(
                R.drawable.ic_cv_ready,
                R.string.me_master_cv,
                R.string.me_master_cv_sub,
                onMasterCv
            )
            MeItem(R.drawable.ic_person, R.string.me_photo, R.string.me_photo_sub, onPhoto)
            Appearance(theme, onTheme)
            Notifications(morning, onMorning, applied, onApplied)
        }
    }
}

/**
 * The run's problems, as the web's `.me-problem`: a warning on the warning colour, a stuck
 * or failed run on the error colour; each problem on its own line.
 */
@Composable
private fun ProblemBanner(run: RunStatus) {
    val warning = run.level == RunLevel.WARNING
    val ours = JobFinderTheme.colors
    val material = MaterialTheme.colorScheme
    val container = if (warning) ours.warningContainer else material.errorContainer
    val content = if (warning) ours.onWarningContainer else material.onErrorContainer
    val headline =
        when (run.level) {
            RunLevel.WARNING -> pluralStringResource(
                R.plurals.status_warning,
                run.new,
                run.time,
                run.new
            )

            RunLevel.STUCK -> stringResource(R.string.status_stuck, run.time)

            else -> stringResource(R.string.status_failed, run.time)
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(container, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
                // Read out when it appears (the web's role="alert" for an error).
                .semantics { if (!warning) liveRegion = LiveRegionMode.Assertive },
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painterResource(if (warning) R.drawable.ic_warning else R.drawable.ic_error),
            contentDescription = null,
            tint = content,
            modifier = Modifier.padding(top = 1.dp).size(20.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                headline,
                color = content,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            run.problems.forEach {
                Text(it, color = content, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                stringResource(R.string.status_details),
                color = content,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

/** A settings-style row that opens a screen, as the web's `.jf-item`. */
@Composable
private fun MeItem(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes sub: Int,
    onClick: () -> Unit
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable(onClick = onClick)
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Icon(painterResource(icon), contentDescription = null, tint = muted)
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(sub),
                color = muted,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = muted)
    }
}

/** Appearance: Dark | Light, as the web's `.me-card`. */
@Composable
private fun Appearance(theme: ThemeChoice, onTheme: (ThemeChoice) -> Unit) {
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
        Text(stringResource(R.string.me_appearance), style = MaterialTheme.typography.titleSmall)
        ChoiceSwitch(
            choices = ThemeChoice.entries,
            selected = theme,
            icon = {
                when (it) {
                    ThemeChoice.DARK -> R.drawable.ic_dark_mode
                    ThemeChoice.LIGHT -> R.drawable.ic_light_mode
                }
            },
            label = {
                when (it) {
                    ThemeChoice.DARK -> stringResource(R.string.me_dark)
                    ThemeChoice.LIGHT -> stringResource(R.string.me_light)
                }
            },
            onSelect = onTheme
        )
    }
}

/** Notifications: the Morning and Applied notifications' On | Off, in a card like Appearance. */
@Composable
private fun Notifications(
    morning: Boolean,
    onMorning: (Boolean) -> Unit,
    applied: Boolean,
    onApplied: (Boolean) -> Unit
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
        Text(
            stringResource(R.string.me_notifications),
            style = MaterialTheme.typography.titleSmall
        )
        OnOff(R.string.me_morning, morning, onMorning)
        OnOff(R.string.me_applied, applied, onApplied)
    }
}

/** One notification's name and its On | Off. */
@Composable
private fun OnOff(name: Int, on: Boolean, onSelect: (Boolean) -> Unit) {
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

@Composable
private fun PreviewMe(run: RunStatus?, dark: Boolean = false) {
    JobFinderTheme(darkTheme = dark) {
        Surface {
            MeScreen(
                greeting = "Good evening",
                run = run,
                theme = if (dark) ThemeChoice.DARK else ThemeChoice.LIGHT,
                onTheme = {},
                morning = true,
                onMorning = {},
                applied = true,
                onApplied = {},
                onFilters = {},
                onMasterCv = {},
                onPhoto = {},
                onBack = {}
            )
        }
    }
}

@Preview(name = "Me", showSystemUi = true)
@Composable
private fun MeScreenPreview() {
    PreviewMe(RunStatus(RunLevel.OK, "Today 07:00", 3))
}

@Preview(name = "Me, warning", showSystemUi = true)
@Composable
private fun MeScreenWarningPreview() {
    PreviewMe(
        RunStatus(
            RunLevel.WARNING,
            "Yesterday 07:01",
            9,
            listOf("\'inbox\': left 7 email(s) in the inbox: could not verify the sender")
        )
    )
}

@Preview(name = "Me, failed, dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MeScreenFailedPreview() {
    PreviewMe(
        RunStatus(RunLevel.FAILED, "Today 07:00", 0, listOf("profession.hu: timed out")),
        dark = true
    )
}
