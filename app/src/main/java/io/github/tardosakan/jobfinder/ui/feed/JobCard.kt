package io.github.tardosakan.jobfinder.ui.feed

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * One card of the Feed's stack: the score top right, the title, the meta line, the salary at
 * the bottom. It fills the size it is given. Tap: [onClick]; `null` for the card behind the
 * top one, which only peeks out and can't be tapped.
 */
@Composable
fun JobCard(job: Job, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                ScoreText(job.score)
            }
            // No maxLines: titles wrap, never cut off (as in the list).
            Text(text = job.title, style = MaterialTheme.typography.headlineSmall)
            if (job.meta.isNotEmpty()) {
                Text(
                    text = job.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            // Pushes the salary down to the card's bottom edge.
            Spacer(Modifier.weight(1f))
            if (job.salary != null) {
                Text(text = job.salary, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
    // Two ElevatedCards: the one with onClick reacts to taps (ripple, TalkBack "button").
    if (onClick == null) {
        ElevatedCard(modifier = modifier) { content() }
    } else {
        ElevatedCard(onClick = onClick, modifier = modifier) { content() }
    }
}

@Composable
private fun PreviewCard(job: Job) {
    JobFinderTheme {
        Surface { JobCard(job, onClick = {}, modifier = Modifier.fillMaxWidth().height(400.dp)) }
    }
}

@Preview(name = "Card")
@Composable
private fun JobCardPreview() {
    PreviewCard(sampleJobs.first())
}

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun JobCardDarkPreview() {
    PreviewCard(sampleJobs.first { it.score < 0 })
}

@Preview(name = "Long title, big font", fontScale = 2f)
@Composable
private fun JobCardLongTitlePreview() {
    PreviewCard(sampleJobs.first { it.title.length > 60 })
}
