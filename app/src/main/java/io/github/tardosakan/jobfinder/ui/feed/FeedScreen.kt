package io.github.tardosakan.jobfinder.ui.feed

import android.content.res.Configuration
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * The Feed: [header] on top, then one [JobRow] per job, scrolling.
 *
 * @param message a line under the header instead of the empty text ("Loading jobs…", an
 *   error); `null` for none.
 * @param contentPadding space the list's content keeps free (the system bars, from the
 *   Scaffold): the list itself scrolls under the bars, its first and last rows don't.
 */
@Composable
fun FeedScreen(
    jobs: List<Job>,
    header: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    contentPadding: PaddingValues = PaddingValues()
) {
    LazyColumn(modifier = modifier, contentPadding = contentPadding) {
        item {
            Text(
                text = header,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.titleLarge
            )
        }
        if (message != null || jobs.isEmpty()) {
            item {
                Text(
                    text = message ?: stringResource(R.string.feed_empty),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // The key tells rows apart when the list changes (step 6 removes swiped jobs).
        items(jobs, key = { it.id }) { job ->
            JobRow(job)
            HorizontalDivider()
        }
    }
}

@Composable
private fun PreviewFeed(jobs: List<Job>, message: String? = null) {
    JobFinderTheme {
        Surface { FeedScreen(jobs, header = "Good morning", message = message) }
    }
}

@Preview(name = "Feed", showSystemUi = true)
@Composable
private fun FeedScreenPreview() {
    PreviewFeed(sampleJobs)
}

@Preview(name = "Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FeedScreenDarkPreview() {
    PreviewFeed(sampleJobs)
}

@Preview(name = "Empty")
@Composable
private fun FeedScreenEmptyPreview() {
    PreviewFeed(emptyList())
}

@Preview(name = "Error")
@Composable
private fun FeedScreenErrorPreview() {
    PreviewFeed(emptyList(), message = stringResource(R.string.feed_error))
}
