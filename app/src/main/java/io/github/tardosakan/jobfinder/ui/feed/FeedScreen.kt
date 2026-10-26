package io.github.tardosakan.jobfinder.ui.feed

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * The Feed for one [state]: [header] on top, a message line when there is one, then one
 * [JobRow] per job, scrolling. Pull down to call [onRefresh]; tap a row for [onJobClick]
 * with its id. The state's notice shows as a snackbar at the bottom; its Undo calls
 * [onUndo], and [onNoticeShown] hears when it has gone.
 *
 * @param contentPadding space the list's content keeps free (the system bars, from the
 *   Scaffold): the list itself scrolls under the bars, its first and last rows don't.
 */
@OptIn(ExperimentalMaterial3Api::class) // PullToRefreshBox
@Composable
fun FeedScreen(
    state: FeedUiState,
    header: String,
    onRefresh: () -> Unit,
    onJobClick: (Long) -> Unit,
    onUndo: () -> Unit,
    onNoticeShown: (Notice) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues()
) {
    val jobs = (state as? FeedUiState.Ready)?.jobs.orEmpty()
    val spinning = state is FeedUiState.Loading || (state is FeedUiState.Ready && state.refreshing)
    val message = messageRes(state)
    val pull = rememberPullToRefreshState()
    val snackbar = remember { SnackbarHostState() }
    val notice = (state as? FeedUiState.Ready)?.notice
    // Looked up here: stringResource only works while drawing, not inside the effect.
    val noticeText = notice?.let { stringResource(noticeRes(it)) }
    val undoText = stringResource(R.string.notice_undo)
    // Runs again whenever the notice changes; the snackbar waits inside it until it goes.
    LaunchedEffect(notice) {
        if (notice == null || noticeText == null) return@LaunchedEffect
        val undo = offersUndo(notice)
        val result =
            snackbar.showSnackbar(
                message = noticeText,
                actionLabel = if (undo) undoText else null,
                duration = if (undo) SnackbarDuration.Long else SnackbarDuration.Short
            )
        if (result == SnackbarResult.ActionPerformed) onUndo()
        onNoticeShown(notice)
    }
    PullToRefreshBox(
        isRefreshing = spinning,
        onRefresh = onRefresh,
        modifier = modifier,
        state = pull,
        indicator = {
            // Below the status bar, not under it.
            PullToRefreshDefaults.Indicator(
                state = pull,
                isRefreshing = spinning,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = contentPadding.calculateTopPadding())
            )
        }
    ) {
        // The LazyColumn stays in every state: pulling needs something scrollable.
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
            item {
                Text(
                    text = header,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleLarge
                )
            }
            if (message != null) {
                item {
                    Text(
                        text = stringResource(message),
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            // The key tells rows apart when the list changes (step 6 removes swiped jobs).
            items(jobs, key = { it.id }) { job ->
                JobRow(job, onClick = { onJobClick(job.id) })
                HorizontalDivider()
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = contentPadding.calculateBottomPadding())
        )
    }
}

/** The snackbar's text for [notice]. */
@StringRes
fun noticeRes(notice: Notice): Int = when (notice) {
    Notice.Liked -> R.string.notice_liked
    Notice.Passed -> R.string.notice_passed
    Notice.Gone -> R.string.notice_gone
    Notice.Refused -> R.string.notice_refused
    Notice.SaveFailed -> R.string.notice_save_failed
    Notice.UndoRefused -> R.string.notice_undo_refused
    Notice.UndoFailed -> R.string.notice_undo_failed
}

/** Only a saved decision can be undone. */
fun offersUndo(notice: Notice): Boolean = notice == Notice.Liked || notice == Notice.Passed

/** The line under the header for [state], or `null` when the jobs speak for themselves. */
@StringRes
fun messageRes(state: FeedUiState): Int? = when (state) {
    FeedUiState.Loading -> R.string.feed_loading

    is FeedUiState.Error -> when (state.problem) {
        Problem.NoServer -> R.string.feed_no_server
        Problem.LoadFailed -> R.string.feed_error
    }

    is FeedUiState.Ready -> when {
        state.refreshFailed -> R.string.feed_refresh_error
        state.jobs.isEmpty() -> R.string.feed_empty
        else -> null
    }
}

@Composable
private fun PreviewFeed(state: FeedUiState) {
    JobFinderTheme {
        Surface {
            FeedScreen(
                state,
                header = "Good morning",
                onRefresh = {},
                onJobClick = {},
                onUndo = {},
                onNoticeShown = {}
            )
        }
    }
}

@Preview(name = "Feed", showSystemUi = true)
@Composable
private fun FeedScreenPreview() {
    PreviewFeed(FeedUiState.Ready(sampleJobs))
}

@Preview(name = "Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FeedScreenDarkPreview() {
    PreviewFeed(FeedUiState.Ready(sampleJobs))
}

@Preview(name = "Empty")
@Composable
private fun FeedScreenEmptyPreview() {
    PreviewFeed(FeedUiState.Ready(emptyList()))
}

@Preview(name = "Loading")
@Composable
private fun FeedScreenLoadingPreview() {
    PreviewFeed(FeedUiState.Loading)
}

@Preview(name = "Error")
@Composable
private fun FeedScreenErrorPreview() {
    PreviewFeed(FeedUiState.Error(Problem.LoadFailed))
}

@Preview(name = "Refresh failed")
@Composable
private fun FeedScreenRefreshFailedPreview() {
    PreviewFeed(FeedUiState.Ready(sampleJobs, refreshFailed = true))
}
