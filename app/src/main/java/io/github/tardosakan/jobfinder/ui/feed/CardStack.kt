package io.github.tardosakan.jobfinder.ui.feed

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.model.Swipe
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * The Feed as cards: the first of [jobs] on top, the next one peeking out behind it, and
 * "Not for me" / "Interested" under them for the top card ([onDecide] with its id). A tap on
 * the top card opens it ([onJobClick]). With no jobs it draws nothing: the Feed's message
 * line says why.
 */
@Composable
fun CardStack(
    jobs: List<Job>,
    onJobClick: (Long) -> Unit,
    onDecide: (Long, Swipe) -> Unit,
    modifier: Modifier = Modifier
) {
    val top = jobs.firstOrNull() ?: return
    val next = jobs.getOrNull(1)
    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // A Box draws its children on top of each other: the last one is on top.
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (next != null) {
                JobCard(
                    next,
                    onClick = null,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            // Only a picture behind the top card: TalkBack skips it.
                            .clearAndSetSemantics {}
                            .graphicsLayer {
                                // A little smaller, and moved down so its bottom edge shows
                                // 8 dp below the top card's.
                                scaleX = 0.95f
                                scaleY = 0.95f
                                translationY = size.height * 0.025f + 8.dp.toPx()
                            }
                )
            }
            JobCard(top, onClick = { onJobClick(top.id) }, modifier = Modifier.fillMaxSize())
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { onDecide(top.id, Swipe.PASS) },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.detail_pass))
            }
            Button(onClick = { onDecide(top.id, Swipe.LIKE) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.detail_like))
            }
        }
    }
}

@Composable
private fun PreviewStack(jobs: List<Job>) {
    JobFinderTheme {
        Surface {
            CardStack(jobs, onJobClick = {
            }, onDecide = { _, _ -> }, modifier = Modifier.fillMaxSize())
        }
    }
}

@Preview(name = "Stack", heightDp = 640)
@Composable
private fun CardStackPreview() {
    PreviewStack(sampleJobs)
}

@Preview(name = "Dark", heightDp = 640, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CardStackDarkPreview() {
    PreviewStack(sampleJobs)
}

@Preview(name = "The last card", heightDp = 640)
@Composable
private fun CardStackLastPreview() {
    PreviewStack(sampleJobs.take(1))
}
