package io.github.tardosakan.jobfinder.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import io.github.tardosakan.jobfinder.ui.status.StatusLine
import io.github.tardosakan.jobfinder.ui.status.statusLine
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * The round Me button at the right of a top bar, as the web's `.jf-avatar`: a person in a
 * filled circle, with a dot when [run] had problems (the pass colour for a warning, the error
 * colour for a stuck or failed run). The dot points to Me, where the problems are listed.
 */
@Composable
fun MeButton(run: RunStatus?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val problem = statusLine(run) == StatusLine.Problem
    val label =
        stringResource(if (problem) R.string.status_me_problem else R.string.me_title)
    IconButton(onClick = onClick, modifier = modifier) {
        Box {
            Box(
                modifier =
                    Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_person),
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (problem) {
                val dot =
                    if (run?.level == RunLevel.WARNING) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                // Over the circle's top right corner, ringed in the bar's colour.
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp)
                            .size(12.dp)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            .background(dot, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun PreviewMeButtons() {
    JobFinderTheme {
        Surface {
            Row {
                MeButton(run = null, onClick = {})
                MeButton(RunStatus(RunLevel.WARNING, "Today 07:00", 2), onClick = {})
                MeButton(RunStatus(RunLevel.FAILED, "Today 07:00", 0), onClick = {})
            }
        }
    }
}

@Preview(name = "Me button: none, warning, failed")
@Composable
private fun MeButtonPreview() {
    PreviewMeButtons()
}

@Preview(name = "Me button, dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MeButtonDarkPreview() {
    PreviewMeButtons()
}
