package io.github.tardosakan.jobfinder.ui.feed

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/** One row of the Feed list: the score on the left, the job's words beside it. Tap: [onClick]. */
@Composable
fun JobRow(job: Job, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        // clickable before padding: the whole row reacts, margins too.
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        // Top, so a title that wraps onto more lines doesn't move the score down.
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = signed(job.score),
            modifier = Modifier.width(48.dp),
            color = scoreColor(signOf(job.score)),
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.titleMedium
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // No maxLines: titles wrap, never cut off.
            Text(text = job.title, style = MaterialTheme.typography.titleSmall)
            if (job.meta.isNotEmpty()) {
                Text(
                    text = job.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (job.salary != null) {
                Text(text = job.salary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** The template's theme colours until step 10 brings the design system's. */
@Composable
internal fun scoreColor(sign: ScoreSign): Color = when (sign) {
    ScoreSign.UP -> MaterialTheme.colorScheme.primary
    ScoreSign.ZERO -> MaterialTheme.colorScheme.onSurfaceVariant
    ScoreSign.DOWN -> MaterialTheme.colorScheme.tertiary
}

// Previews: Android Studio draws these in the Split / Design view; the app never calls them.
// Surface gives each preview the theme's background, so dark looks dark.

@Composable
private fun PreviewRow(job: Job) {
    JobFinderTheme {
        Surface { JobRow(job, onClick = {}) }
    }
}

@Preview(name = "Normal")
@Composable
private fun JobRowPreview() {
    PreviewRow(sampleJobs.first())
}

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun JobRowDarkPreview() {
    PreviewRow(sampleJobs.first { it.score < 0 })
}

@Preview(name = "Long title, big font", fontScale = 2f)
@Composable
private fun JobRowLongTitlePreview() {
    PreviewRow(sampleJobs.first { it.title.length > 60 })
}

@Preview(name = "No salary, no company")
@Composable
private fun JobRowMissingPreview() {
    // sampleJobs has no job missing both, so copy() makes one.
    PreviewRow(sampleJobs.first { it.salary == null }.copy(meta = ""))
}
