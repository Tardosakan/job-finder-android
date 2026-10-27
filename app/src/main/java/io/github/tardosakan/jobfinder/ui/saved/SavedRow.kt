package io.github.tardosakan.jobfinder.ui.saved

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.ui.feed.ScoreText
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * One row of the Saved list: the score swiped on, the title, the meta line, then where the
 * job stands. A tap on the score, title or meta: [onOpen]. The stage line is outside that
 * tap area: a tap on a waiting (disabled) button, or on the "Applied" text it turned into,
 * must not open the ad. The "Mark applied" button (only for an open job) calls
 * [onMarkApplied]; while [marking], it waits, disabled.
 */
@Composable
fun SavedRow(
    job: SavedJob,
    marking: Boolean,
    onOpen: () -> Unit,
    onMarkApplied: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            ScoreText(job.score)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = job.title, style = MaterialTheme.typography.titleSmall)
                if (job.meta.isNotEmpty()) {
                    Text(
                        text = job.meta,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        // Under the title: the row's side padding, the score's width, the gap beside it.
        Box(Modifier.padding(start = 16.dp + 48.dp + 16.dp, top = 4.dp, end = 16.dp)) {
            StageLine(job, marking, onMarkApplied)
        }
    }
}

/** Where [job] stands: an "Applied 21 Oct" or "Ad closed" chip, or the "Mark applied" button. */
@Composable
private fun StageLine(job: SavedJob, marking: Boolean, onMarkApplied: () -> Unit) {
    when (job.stage) {
        Stage.APPLIED -> StageChip(
            text = job.applied.orEmpty(),
            container = MaterialTheme.colorScheme.surfaceContainerHigh,
            content = MaterialTheme.colorScheme.onSurface,
            icon = R.drawable.ic_check_circle
        )

        Stage.CLOSED -> StageChip(
            text = stringResource(R.string.saved_closed),
            container = JobFinderTheme.colors.warningContainer,
            content = JobFinderTheme.colors.onWarningContainer
        )

        // No side padding: the button's text lines up with the title above it.
        Stage.OPEN -> TextButton(
            onClick = onMarkApplied,
            enabled = !marking,
            contentPadding = PaddingValues(horizontal = 0.dp)
        ) {
            Text(stringResource(R.string.saved_mark_applied))
        }
    }
}

/** A stage as the web's `.saved-stage`: a small rounded tag, an [icon] (in primary) before it. */
@Composable
private fun StageChip(
    text: String,
    container: Color,
    content: Color,
    @DrawableRes icon: Int? = null
) {
    Row(
        modifier =
            Modifier
                .padding(top = 6.dp)
                .background(container, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Text(text = text, color = content, style = MaterialTheme.typography.labelMedium)
    }
}

/** Made-up saved jobs for the previews: one per stage. */
internal val sampleSaved = listOf(
    SavedJob(
        3,
        13,
        "Linux rendszergazda",
        "Minta Kft. · Saved 24 Oct",
        4,
        Stage.OPEN,
        null,
        "https://example.com/13"
    ),
    SavedJob(
        2,
        12,
        "Rendszergazda (éjszakai műszak, Budaörs, hibrid munkavégzés lehetséges)",
        "Saved 22 Oct",
        -1,
        Stage.APPLIED,
        "Applied 23 Oct",
        "https://example.com/12"
    ),
    SavedJob(
        1,
        11,
        "Helpdesk",
        "Példa Zrt. · Saved 20 Oct",
        0,
        Stage.CLOSED,
        null,
        "https://example.com/11"
    )
)

@Composable
private fun PreviewRows(marking: Boolean = false) {
    JobFinderTheme {
        Surface {
            Column {
                sampleSaved.forEach { SavedRow(it, marking, onOpen = {}, onMarkApplied = {}) }
            }
        }
    }
}

@Preview(name = "Stages")
@Composable
private fun SavedRowPreview() {
    PreviewRows()
}

@Preview(name = "Dark, marking", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SavedRowDarkPreview() {
    PreviewRows(marking = true)
}

@Preview(name = "Big font", fontScale = 2f)
@Composable
private fun SavedRowBigFontPreview() {
    PreviewRows()
}
