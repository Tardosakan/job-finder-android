package io.github.tardosakan.jobfinder.ui.feed

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.model.NextRun
import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import io.github.tardosakan.jobfinder.model.Status
import io.github.tardosakan.jobfinder.model.Swipe
import io.github.tardosakan.jobfinder.navigation.SavedKey
import io.github.tardosakan.jobfinder.navigation.originOf
import io.github.tardosakan.jobfinder.ui.ChoiceSwitch
import io.github.tardosakan.jobfinder.ui.MeButton
import io.github.tardosakan.jobfinder.ui.SKELETON_ROWS
import io.github.tardosakan.jobfinder.ui.SkeletonJob
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.status.StatusBar
import io.github.tardosakan.jobfinder.ui.status.statusLine
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The Feed for one [state]: the top bar ("Feed", how many to decide; a button for [onSaved]
 * and the round Me button for [onMe], with a dot when [status]'s run had problems; Filters
 * lives on Me) and the Cards | List switch (showing [view]; a tap calls [onView]), the run's
 * status line (none while [status] is `null`), a message line when there is one, then the
 * jobs as a [CardStack] or one [JobRow] each; with none left and the run done, "That's all
 * for today" (how many the filters hide, the next run, Check filters → [onFilters]). Pull down to call [onRefresh]; tap a card or row for [onJobClick]
 * with its id; the stack's buttons call [onDecide], its Undo [onUndo] (on while [canUndo]).
 * The state's notice shows as a snackbar at the bottom for [SNACKBAR_MS], and
 * [onNoticeShown] hears when it has gone; a Like or a Pass offers Undo there, except over
 * the cards (their button does it, and the snackbar would cover it). List has the sort
 * chips over its rows: [sort] checked, a tap calls [onSort].
 */
@OptIn(ExperimentalMaterial3Api::class) // PullToRefreshBox
@Composable
fun FeedScreen(
    state: FeedUiState,
    view: FeedView,
    onView: (FeedView) -> Unit,
    onRefresh: () -> Unit,
    onJobClick: (Long) -> Unit,
    onDecide: (Long, Swipe) -> Unit,
    onUndo: () -> Unit,
    onNoticeShown: (Notice) -> Unit,
    onSaved: () -> Unit,
    status: Status?,
    onFilters: () -> Unit,
    onMe: () -> Unit,
    modifier: Modifier = Modifier,
    canUndo: Boolean = false,
    sort: FeedSort = FeedSort.SCORE,
    onSort: (FeedSort) -> Unit = {}
) {
    val ready = state as? FeedUiState.Ready
    val jobs = ready?.jobs.orEmpty()
    // The first load shows the shimmer's placeholders, not the spinner.
    val spinning = ready?.refreshing == true
    val message = messageRes(state)
    val pull = rememberPullToRefreshState()
    val snackbar = remember { SnackbarHostState() }
    // The cards have their own Undo button, while a card is left to put it under.
    ShowNotice(
        notice = ready?.notice,
        undoButton = view == FeedView.CARDS && jobs.isNotEmpty(),
        snackbar = snackbar,
        onUndo = onUndo,
        onNoticeShown = onNoticeShown
    )
    val direction = LocalLayoutDirection.current
    Scaffold(
        modifier = modifier,
        topBar = { FeedTopBar(ready, status, onSaved, onMe) }
    ) { contentPadding ->
        PullToRefreshBox(
            isRefreshing = spinning,
            onRefresh = onRefresh,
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
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(
                            start = contentPadding.calculateStartPadding(direction),
                            top = contentPadding.calculateTopPadding(),
                            end = contentPadding.calculateEndPadding(direction)
                        )
            ) {
                ViewSwitch(
                    view,
                    onView,
                    Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp)
                )
                if (status != null) StatusBar(statusLine(status.run))
                if (message != null) {
                    Text(
                        text = stringResource(message),
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // A LazyColumn in both views: pulling to refresh needs something scrollable.
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding())
                ) {
                    if (state is FeedUiState.Loading) {
                        items(SKELETON_ROWS) {
                            SkeletonJob(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (ready?.showsDone() == true) {
                        item { EmptyFeed(ready.hidden, status?.nextRun, onFilters) }
                    }
                    when (view) {
                        FeedView.CARDS -> cardItems(jobs, onJobClick, onDecide, canUndo, onUndo)
                        FeedView.LIST -> listItems(jobs, onJobClick, sort, onSort)
                    }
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
}

/**
 * Shows [notice] in [snackbar] for [SNACKBAR_MS], with Undo for a Like or a Pass ([onUndo]),
 * then tells [onNoticeShown]. While the cards' own Undo button shows ([undoButton]) a Like or
 * a Pass shows nothing: the snackbar would cover that button, which already says it all.
 */
@Composable
private fun ShowNotice(
    notice: Notice?,
    undoButton: Boolean,
    snackbar: SnackbarHostState,
    onUndo: () -> Unit,
    onNoticeShown: (Notice) -> Unit
) {
    // Looked up here: stringResource only works while drawing, not inside the effect.
    val noticeText = notice?.let { stringResource(noticeRes(it)) }
    val undoText = stringResource(R.string.notice_undo)
    // Runs again whenever the notice changes; the snackbar waits inside it until it goes.
    LaunchedEffect(notice) {
        if (notice == null || noticeText == null) return@LaunchedEffect
        val undo = offersUndo(notice)
        if (undo && undoButton) {
            onNoticeShown(notice)
            return@LaunchedEffect
        }
        // Our own clock, not Short/Long: the phone's accessibility settings can stretch
        // those (with an action) until the snackbar seems to never go. A timeout cancels
        // showSnackbar, which takes the snackbar down.
        val result =
            withTimeoutOrNull(SNACKBAR_MS) {
                snackbar.showSnackbar(
                    message = noticeText,
                    actionLabel = if (undo) undoText else null,
                    duration = SnackbarDuration.Indefinite
                )
            }
        if (result == SnackbarResult.ActionPerformed) onUndo()
        onNoticeShown(notice)
    }
}

/** "Feed", how many to decide ([ready]), the Saved button and the round Me button. */
@Composable
private fun FeedTopBar(
    ready: FeedUiState.Ready?,
    status: Status?,
    onSaved: () -> Unit,
    onMe: () -> Unit
) {
    TopBar(
        title = stringResource(R.string.feed_title),
        sub = ready?.let {
            pluralStringResource(R.plurals.feed_to_decide, it.toDecide(), it.toDecide())
        },
        actions = {
            IconButton(onClick = onSaved, modifier = Modifier.originOf(SavedKey, 24.dp)) {
                Icon(
                    painterResource(R.drawable.ic_saved),
                    contentDescription = stringResource(R.string.saved_title)
                )
            }
            MeButton(run = status?.run, onClick = onMe)
        }
    )
}

/** The Cards | List switch: [view] selected, a tap calls [onView]. */
@Composable
private fun ViewSwitch(view: FeedView, onView: (FeedView) -> Unit, modifier: Modifier) {
    ChoiceSwitch(
        choices = FeedView.entries,
        selected = view,
        icon = {
            when (it) {
                FeedView.CARDS -> R.drawable.ic_cards
                FeedView.LIST -> R.drawable.ic_list
            }
        },
        label = {
            when (it) {
                FeedView.CARDS -> stringResource(R.string.feed_view_cards)
                FeedView.LIST -> stringResource(R.string.feed_view_list)
            }
        },
        onSelect = onView,
        modifier = modifier
    )
}

/**
 * Cards: the [jobs] as one [CardStack], an item as big as the list itself (the cards fill
 * the screen, and a vertical drag on them still reaches the refresh). None: nothing.
 */
private fun LazyListScope.cardItems(
    jobs: List<Job>,
    onJobClick: (Long) -> Unit,
    onDecide: (Long, Swipe) -> Unit,
    canUndo: Boolean,
    onUndo: () -> Unit
) {
    if (jobs.isEmpty()) return
    item {
        CardStack(
            jobs,
            onJobClick = onJobClick,
            onDecide = onDecide,
            modifier = Modifier.fillParentMaxSize(),
            canUndo = canUndo,
            onUndo = onUndo
        )
    }
}

/** List: the sort chips (when there are [jobs]), then one [JobRow] per job. */
private fun LazyListScope.listItems(
    jobs: List<Job>,
    onJobClick: (Long) -> Unit,
    sort: FeedSort,
    onSort: (FeedSort) -> Unit
) {
    if (jobs.isNotEmpty()) item { SortChips(sort, onSort) }
    item { Spacer(Modifier.height(8.dp)) }
    // The key tells rows apart when the list changes (decided jobs go).
    items(jobs, key = { it.id }) { job ->
        // animateItem: the rows below a decided one slide up into its place instead of
        // jumping. Row and line move together.
        Column(Modifier.animateItem()) {
            JobRow(job, onClick = { onJobClick(job.id) })
            HorizontalDivider()
        }
    }
}

/** List's sorts as a row of chips that scrolls sideways: [sort] checked, a tap calls [onSort]. */
@Composable
private fun SortChips(sort: FeedSort, onSort: (FeedSort) -> Unit) {
    val label = stringResource(R.string.feed_sort_label)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FeedSort.entries.forEach { choice ->
            FilterChip(
                selected = choice == sort,
                onClick = { onSort(choice) },
                label = { Text(stringResource(choice.label)) },
                leadingIcon =
                    if (choice == sort) {
                        {
                            Icon(
                                painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    } else {
                        null
                    }
            )
        }
    }
}

/**
 * Nothing left to decide: "That's all for today", how many jobs the filters [hidden], when
 * the [next] run starts (left out while the status is unknown), and Check filters.
 */
@Composable
private fun EmptyFeed(hidden: Int, next: NextRun?, onFilters: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.feed_done),
            style = MaterialTheme.typography.titleMedium
        )
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        if (hidden > 0) {
            Text(
                text = pluralStringResource(R.plurals.feed_done_hidden, hidden, hidden),
                color = muted,
                textAlign = TextAlign.Center
            )
        }
        if (next != null) {
            val text = if (next.today) R.string.feed_next_today else R.string.feed_next_tomorrow
            Text(stringResource(text, next.time), color = muted, textAlign = TextAlign.Center)
        }
        FilledTonalButton(onClick = onFilters, modifier = Modifier.padding(top = 8.dp)) {
            Icon(
                painterResource(R.drawable.ic_tune),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize)
            )
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.feed_check_filters))
        }
    }
}

/** How long a snackbar shows, in milliseconds. */
const val SNACKBAR_MS = 4_000L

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

/**
 * The line under the header for [state], or `null` when the jobs (or the empty Feed's block)
 * speak for themselves.
 */
@StringRes
fun messageRes(state: FeedUiState): Int? = when (state) {
    FeedUiState.Loading -> R.string.feed_loading

    is FeedUiState.Error -> when (state.problem) {
        Problem.NoServer -> R.string.feed_no_server
        Problem.LoadFailed -> R.string.feed_error
    }

    is FeedUiState.Ready -> when {
        state.refreshFailed -> R.string.feed_refresh_error
        else -> null
    }
}

private val previewStatus =
    Status(RunStatus(RunLevel.OK, "Today 07:00", 3), NextRun(today = false, time = "07:00"))

@Composable
private fun PreviewFeed(
    state: FeedUiState,
    view: FeedView = FeedView.CARDS,
    status: Status? = previewStatus
) {
    JobFinderTheme {
        Surface {
            FeedScreen(
                state,
                view = view,
                onView = {},
                onRefresh = {},
                onJobClick = {},
                onDecide = { _, _ -> },
                onUndo = {},
                onNoticeShown = {},
                onSaved = {},
                status = status,
                onFilters = {},
                onMe = {}
            )
        }
    }
}

@Preview(name = "Feed", showSystemUi = true)
@Composable
private fun FeedScreenPreview() {
    PreviewFeed(FeedUiState.Ready(listOf(fullJob) + sampleJobs.drop(1)))
}

@Preview(name = "List", showSystemUi = true)
@Composable
private fun FeedScreenListPreview() {
    PreviewFeed(FeedUiState.Ready(sampleJobs), FeedView.LIST)
}

@Preview(name = "Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FeedScreenDarkPreview() {
    PreviewFeed(FeedUiState.Ready(listOf(fullJob) + sampleJobs.drop(1)))
}

@Preview(name = "Empty, filters hide some")
@Composable
private fun FeedScreenEmptyPreview() {
    PreviewFeed(FeedUiState.Ready(emptyList(), hidden = 9))
}

@Preview(name = "Empty, nothing hidden")
@Composable
private fun FeedScreenEmptyNoneHiddenPreview() {
    PreviewFeed(FeedUiState.Ready(emptyList()))
}

@Preview(name = "Empty, no status yet")
@Composable
private fun FeedScreenEmptyNoStatusPreview() {
    PreviewFeed(FeedUiState.Ready(emptyList(), hidden = 1), status = null)
}

@Preview(name = "Empty while the run is going")
@Composable
private fun FeedScreenEmptyGoingPreview() {
    PreviewFeed(
        FeedUiState.Ready(emptyList(), runInProgress = true),
        status = Status(RunStatus(RunLevel.GOING, "Today 07:00", 0), NextRun(true, "07:00"))
    )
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

@Preview(name = "Run going, problem dot")
@Composable
private fun FeedScreenGoingPreview() {
    PreviewFeed(
        FeedUiState.Ready(sampleJobs),
        status = Status(RunStatus(RunLevel.GOING, "Today 07:00", 0), NextRun(true, "07:00"))
    )
}

@Preview(name = "Run warning: no line, a dot")
@Composable
private fun FeedScreenWarningPreview() {
    PreviewFeed(
        FeedUiState.Ready(sampleJobs),
        status = Status(RunStatus(RunLevel.WARNING, "Today 07:00", 2), NextRun(true, "07:00"))
    )
}
