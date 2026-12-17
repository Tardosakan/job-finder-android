package io.github.tardosakan.jobfinder.ui.saved

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.NextRun
import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Status
import io.github.tardosakan.jobfinder.ui.SKELETON_ROWS
import io.github.tardosakan.jobfinder.ui.SkeletonJob
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.feed.Problem
import io.github.tardosakan.jobfinder.ui.status.StatusBar
import io.github.tardosakan.jobfinder.ui.status.statusLine
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * The Saved list for one [state]: the top bar (Back for [onBack], "Saved", the count, the
 * "＋ Add job" button for [onAdd]), the run's status line ([status]; none while `null`), a message line
 * when there is one, then the jobs of one [SavedTab]: To apply or Applied, two tabs under
 * the top bar with their counts, one [SavedRow] each (or the empty block; a tab with no
 * jobs says what goes there). Applied has a search box ([searchSaved]). Pull down to call [onRefresh]; a
 * row tap gives its job to [onOpen]; its "Mark applied" gives the decision id to
 * [onMarkApplied]; its CV button gives the decision id to [onMakeCv] or the CV's id to
 * [onCheckCv]; an added job's Try again and Edit give its decision id to [onReadAgain] and
 * [onEditHeading] (with the typed title and company); any not applied job's Remove gives
 * it to [onRemove]; a ready job's Apply gives the job to [onApply]. The state's notice shows as a snackbar;
 * [onNoticeShown] hears when it went.
 */
@OptIn(ExperimentalMaterial3Api::class) // PullToRefreshBox
@Composable
fun SavedScreen(
    state: SavedUiState,
    onRefresh: () -> Unit,
    onOpen: (SavedJob) -> Unit,
    onMarkApplied: (Long) -> Unit,
    onMakeCv: (Long) -> Unit,
    onCheckCv: (Long) -> Unit,
    onNoticeShown: (SavedNotice) -> Unit,
    onBack: () -> Unit,
    status: Status?,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    onReadAgain: (Long) -> Unit = {},
    onEditHeading: (Long, String, String) -> Unit = { _, _, _ -> },
    onRemove: (Long) -> Unit = {},
    onApply: (SavedJob) -> Unit = {}
) {
    val ready = state as? SavedUiState.Ready
    val jobs = ready?.jobs.orEmpty()
    // The first load shows the shimmer's placeholders, not the spinner.
    val spinning = ready?.refreshing == true
    val message = savedMessageRes(state)
    val pull = rememberPullToRefreshState()
    var tab by rememberSaveable { mutableStateOf(SavedTab.TO_APPLY) }
    // Saveable: still typed after a look at a job's detail.
    var query by rememberSaveable { mutableStateOf("") }
    val ofTab = tab.jobsOf(jobs)
    val searching = tab == SavedTab.APPLIED && ofTab.isNotEmpty()
    val shown = if (searching) searchSaved(ofTab, query) else ofTab
    val snackbar = remember { SnackbarHostState() }
    val notice = ready?.notice
    // Looked up here: stringResource only works while drawing, not inside the effect.
    val noticeText = notice?.let { stringResource(savedNoticeRes(it)) }
    LaunchedEffect(notice) {
        if (notice == null || noticeText == null) return@LaunchedEffect
        snackbar.showSnackbar(noticeText)
        onNoticeShown(notice)
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                TopBar(
                    title = stringResource(R.string.saved_title),
                    onBack = onBack,
                    actions = {
                        FilledTonalButton(
                            onClick = onAdd,
                            modifier = Modifier.padding(end = 8.dp),
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_add),
                                contentDescription = null,
                                modifier = Modifier.size(ButtonDefaults.IconSize)
                            )
                            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                            Text(stringResource(R.string.saved_add))
                        }
                    }
                )
                if (jobs.isNotEmpty()) SavedTabs(tab, jobs) { tab = it }
                if (searching) SearchField(query) { query = it }
            }
        }
    ) { contentPadding ->
        PullToRefreshBox(
            isRefreshing = spinning,
            onRefresh = onRefresh,
            state = pull,
            indicator = {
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
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
                if (status != null) {
                    item { StatusBar(statusLine(status.run)) }
                }
                if (state is SavedUiState.Loading) {
                    items(SKELETON_ROWS) {
                        SkeletonJob(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
                if (message != null) {
                    item {
                        Text(
                            text = stringResource(message),
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (ready != null && jobs.isEmpty()) {
                    item { EmptySaved() }
                }
                if (ready != null && jobs.isNotEmpty() && shown.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(
                                if (searching) R.string.saved_search_none else tab.empty
                            ),
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // animateItem on each keyed item: a job marked applied leaves this tab, and
                // the rows around it slide to close the gap.
                items(shown, key = { it.decisionId }) { job ->
                    Column(Modifier.animateItem()) {
                        SavedRow(
                            job,
                            marking = job.decisionId in ready?.marking.orEmpty(),
                            onOpen = { onOpen(job) },
                            onMarkApplied = { onMarkApplied(job.decisionId) },
                            onMakeCv = { onMakeCv(job.decisionId) },
                            onCheckCv = onCheckCv,
                            onReadAgain = { onReadAgain(job.decisionId) },
                            onEditHeading = { title, company ->
                                onEditHeading(job.decisionId, title, company)
                            },
                            onRemove = { onRemove(job.decisionId) },
                            onApply = { onApply(job) }
                        )
                        HorizontalDivider()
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

/** The two tabs with their counts ([SavedTab]); a tap on one calls [onTab]. */
@Composable
private fun SavedTabs(tab: SavedTab, jobs: List<SavedJob>, onTab: (SavedTab) -> Unit) {
    PrimaryTabRow(selectedTabIndex = tab.ordinal) {
        SavedTab.entries.forEach { each ->
            Tab(
                selected = each == tab,
                onClick = { onTab(each) },
                text = { Text(stringResource(each.label, each.jobsOf(jobs).size)) }
            )
        }
    }
}

/** Applied's search box: the typed [query], ✕ to clear it; each change goes to [onQuery]. */
@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        label = { Text(stringResource(R.string.saved_search)) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.saved_search_clear)
                    )
                }
            }
        },
        singleLine = true,
        // The list is filtered already: Search only closes the keyboard.
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() })
    )
}

/** No saved job yet: what Saved is for. */
@Composable
private fun EmptySaved() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.saved_empty_title),
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = stringResource(R.string.saved_empty),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** The line under the header for [state]; `null` with jobs, or when the empty block shows. */
@StringRes
fun savedMessageRes(state: SavedUiState): Int? = when (state) {
    SavedUiState.Loading -> R.string.saved_loading

    is SavedUiState.Error -> when (state.problem) {
        Problem.NoServer -> R.string.feed_no_server
        Problem.LoadFailed -> R.string.feed_error
    }

    is SavedUiState.Ready -> if (state.refreshFailed) R.string.feed_refresh_error else null
}

/** The snackbar's text for [notice]. */
@StringRes
fun savedNoticeRes(notice: SavedNotice): Int = when (notice) {
    SavedNotice.NotSaved -> R.string.notice_not_saved
    SavedNotice.MarkFailed -> R.string.notice_save_failed
    SavedNotice.MakeCvFailed -> R.string.saved_make_cv_failed
    SavedNotice.ActionFailed -> R.string.saved_action_failed
    SavedNotice.RemoveApplied -> R.string.saved_remove_applied
}

@Composable
private fun PreviewSaved(state: SavedUiState) {
    JobFinderTheme {
        Surface {
            SavedScreen(
                state,
                onRefresh = {},
                onOpen = {},
                onMarkApplied = {},
                onMakeCv = {},
                onCheckCv = {},
                onNoticeShown = {},
                onBack = {},
                status = Status(RunStatus(RunLevel.OK, "Today 07:00", 3), NextRun(false, "07:00")),
                onAdd = {}
            )
        }
    }
}

@Preview(name = "Saved", showSystemUi = true)
@Composable
private fun SavedScreenPreview() {
    PreviewSaved(SavedUiState.Ready(sampleSaved))
}

@Preview(name = "Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SavedScreenDarkPreview() {
    PreviewSaved(SavedUiState.Ready(sampleSaved))
}

@Preview(name = "Empty", showSystemUi = true)
@Composable
private fun SavedScreenEmptyPreview() {
    PreviewSaved(SavedUiState.Ready(emptyList()))
}

@Preview(name = "Big font", fontScale = 2f)
@Composable
private fun SavedScreenBigFontPreview() {
    PreviewSaved(SavedUiState.Ready(sampleSaved))
}
