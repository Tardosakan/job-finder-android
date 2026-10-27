package io.github.tardosakan.jobfinder.ui.feed

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.model.Swipe
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import io.github.tardosakan.jobfinder.ui.theme.JobFinderType

/** The web's radius-lg: the swipe card is the one big object on screen. */
private val CardShape = RoundedCornerShape(24.dp)

/**
 * One card of the Feed's stack: the score top right, the title, the meta line, the salary at
 * the bottom. It fills the size it is given. Tap: [onClick]; `null` for the card behind the
 * top one, which only peeks out and can't be tapped.
 *
 * @param intent what releasing a dragged card would do: its label shows top left and the
 *   card's edge takes its colour, as on the web; `null` while not dragged far enough.
 */
@Composable
fun JobCard(
    job: Job,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    intent: Swipe? = null
) {
    val intentColor =
        when (intent) {
            Swipe.LIKE -> MaterialTheme.colorScheme.primary
            Swipe.PASS -> MaterialTheme.colorScheme.tertiary
            null -> null
        }
    // As the web's card: flat, a hairline edge that takes the intent's colour while dragged.
    val border = BorderStroke(1.dp, intentColor ?: MaterialTheme.colorScheme.outlineVariant)
    val colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                if (intent != null && intentColor != null) {
                    val label = if (intent ==
                        Swipe.LIKE
                    ) {
                        R.string.detail_like
                    } else {
                        R.string.detail_pass
                    }
                    Text(
                        text = stringResource(label),
                        color = intentColor,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(Modifier.weight(1f))
                ScoreText(job.score, size = 30.sp)
            }
            // No maxLines: titles wrap, never cut off (as in the list).
            Text(text = job.title, style = MaterialTheme.typography.titleMedium)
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
                Text(text = job.salary, style = JobFinderType.salary)
            }
        }
    }
    // Two Cards: the one with onClick reacts to taps (ripple, TalkBack "button").
    if (onClick == null) {
        Card(modifier, CardShape, colors, border = border) { content() }
    } else {
        Card(onClick, modifier, shape = CardShape, colors = colors, border = border) { content() }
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

@Preview(name = "Dragged right")
@Composable
private fun JobCardLikePreview() {
    JobFinderTheme {
        Surface {
            JobCard(
                sampleJobs.first(),
                onClick = {},
                modifier = Modifier.fillMaxWidth().height(400.dp),
                intent = Swipe.LIKE
            )
        }
    }
}

@Preview(name = "Long title, big font", fontScale = 2f)
@Composable
private fun JobCardLongTitlePreview() {
    PreviewCard(sampleJobs.first { it.title.length > 60 })
}
