package io.github.tardosakan.jobfinder.ui.feed

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.model.Fact
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.model.Requirement
import io.github.tardosakan.jobfinder.model.Swipe
import io.github.tardosakan.jobfinder.navigation.sharedTitle
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import io.github.tardosakan.jobfinder.ui.theme.JobFinderType

/** The web's radius-lg: the swipe card is the one big object on screen. */
private val CardShape = RoundedCornerShape(24.dp)

/** Below this height the card drops its requirements whole, as the web's card does. */
private val RequirementsMinHeight = 480.dp

/**
 * One card of the Feed's stack, as the web's card (`_card.html`): the score and the posted
 * date, the title and company, the fact tags, the key tasks, the requirements, and the
 * salary at the bottom. It fills the size it is given; when space is short the tasks give
 * way first (whole ones only), and a short card drops the requirements. Tap: [onClick];
 * `null` for the card behind the top one, which only peeks out and can't be tapped.
 *
 * @param intent what releasing a dragged card would do: its label replaces the posted date
 *   and the card's edge takes its colour, as on the web; `null` while not dragged far enough.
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
        // BoxWithConstraints: the card's own height is known here, so the requirements can go.
        BoxWithConstraints {
            val roomy = maxHeight >= RequirementsMinHeight
            // The foot outside the weighted body: Compose measures it first, so the salary
            // always fits and sits at the bottom edge; the body gets the rest.
            Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Head(job, intent, intentColor)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        // No maxLines: titles wrap, never cut off (as in the list).
                        Text(
                            text = job.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.sharedTitle(job.id)
                        )
                        if (job.company != null) {
                            Text(
                                text = job.company,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                    if (job.facts.isNotEmpty()) FactTags(job.facts)
                    if (job.tasks.isNotEmpty()) {
                        // The body's only weighted child: all the room left, whole tasks only.
                        WholeItems(gap = 6.dp, modifier = Modifier.weight(1f, fill = false)) {
                            job.tasks.forEach { Task(it) }
                        }
                    }
                    if (roomy && job.requirements.isNotEmpty()) Requirements(job.requirements)
                }
                Foot(job, modifier = Modifier.padding(top = 16.dp))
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

/** The posted date on the right, or the drag's intent instead. */
@Composable
private fun Head(job: Job, intent: Swipe?, intentColor: Color?) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.weight(1f))
        if (intent != null && intentColor != null) {
            val label = if (intent == Swipe.LIKE) R.string.detail_like else R.string.detail_pass
            Text(
                text = stringResource(label),
                color = intentColor,
                style = MaterialTheme.typography.labelLarge
            )
        } else if (job.posted != null) {
            Text(
                text = job.posted,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/** One key task: a bullet, at most two lines. */
@Composable
private fun Task(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "•", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** "REQUIREMENTS", then a label and its text per row, one line each. */
@Composable
private fun Requirements(requirements: List<Requirement>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(R.string.detail_requirements).uppercase(),
            modifier = Modifier.padding(bottom = 2.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp)
        )
        requirements.forEach { (label, text) ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** A hairline, then the salary: the figure big, what it is under it; muted when not posted. */
@Composable
private fun Foot(job: Job, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        HorizontalDivider(
            modifier = Modifier.padding(bottom = 14.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )
        // A server before step 10a sends no lines: the short text instead.
        val lines = job.salaryLines.ifEmpty { listOfNotNull(job.salary) }
        lines.forEachIndexed { index, line ->
            when {
                job.salary == null -> Text(
                    text = line,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleSmall
                )

                index == 0 -> Text(text = line, style = JobFinderType.salary)

                else -> Text(
                    text = line,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/** A made-up job with everything the card can show (also the Feed previews' top card). */
internal val fullJob =
    sampleJobs.first().copy(
        company = "Minta Kft.",
        posted = "2 days ago",
        facts =
            listOf(
                Fact("Budapest", false, "location_on"),
                Fact("Hybrid", false, "home_work"),
                Fact("Full-time", false, "schedule")
            ),
        tasks =
            listOf(
                "Python szolgáltatások fejlesztése és karbantartása a csapattal közösen",
                "Kódáttekintés, tesztek írása",
                "Hibaelhárítás éles környezetben, ügyeleti beosztásban is"
            ),
        requirements =
            listOf(
                Requirement("Experience", "1–2 years"),
                Requirement("Languages", "Hungarian, English (B2)"),
                Requirement("Education", "Not stated")
            ),
        salaryLines = listOf("650 000 – 800 000 Ft", "Gross per month")
    )

@Composable
private fun PreviewCard(job: Job, height: Int = 560, intent: Swipe? = null) {
    JobFinderTheme {
        Surface {
            JobCard(
                job,
                onClick = {},
                modifier = Modifier.fillMaxWidth().height(height.dp),
                intent = intent
            )
        }
    }
}

@Preview(name = "Card")
@Composable
private fun JobCardPreview() {
    PreviewCard(fullJob)
}

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun JobCardDarkPreview() {
    PreviewCard(fullJob)
}

@Preview(name = "Not read yet (no tasks), no salary")
@Composable
private fun JobCardBarePreview() {
    PreviewCard(
        sampleJobs.first { it.salary == null }.copy(
            facts = listOf(Fact("Remote, region not stated", true, "public")),
            salaryLines = listOf("Salary not posted")
        )
    )
}

@Preview(name = "Dragged right")
@Composable
private fun JobCardLikePreview() {
    PreviewCard(fullJob, intent = Swipe.LIKE)
}

@Preview(name = "Short card: no requirements", heightDp = 420)
@Composable
private fun JobCardShortPreview() {
    PreviewCard(fullJob, height = 400)
}

@Preview(name = "Long title, big font", fontScale = 2f)
@Composable
private fun JobCardLongTitlePreview() {
    PreviewCard(fullJob.copy(title = sampleJobs.first { it.title.length > 60 }.title))
}
