package io.github.tardosakan.jobfinder.ui.filters

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.FilterLine
import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.model.RunStatus
import io.github.tardosakan.jobfinder.ui.MeButton
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.feed.Problem
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import io.github.tardosakan.jobfinder.ui.theme.JobFinderType

/**
 * The Filters screen for one [state], as the web's Filters page: the top bar (Back for
 * [onBack], "Filters", the Me button for [onMe] with [run]'s dot), how many jobs are hidden
 * now, then the rules in three groups (job types, the other rules, switched off) and how to
 * change them. The job types are chips: ✕ calls [onRemoveFamily], the field's Add
 * [onAddFamily]. Pull down to call [onRefresh].
 */
@OptIn(ExperimentalMaterial3Api::class) // PullToRefreshBox
@Composable
fun FiltersScreen(
    state: FiltersUiState,
    run: RunStatus?,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onMe: () -> Unit,
    modifier: Modifier = Modifier,
    onAddFamily: (String) -> Unit = {},
    onRemoveFamily: (String) -> Unit = {}
) {
    val ready = state as? FiltersUiState.Ready
    val spinning = state is FiltersUiState.Loading || ready?.refreshing == true
    val message = filtersMessageRes(state)
    val pull = rememberPullToRefreshState()
    Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title = stringResource(R.string.filters_title),
                onBack = onBack,
                actions = { MeButton(run = run, onClick = onMe) }
            )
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
                if (message != null) {
                    item { Muted(stringResource(message), Modifier.padding(16.dp)) }
                }
                if (ready != null) rules(ready, onAddFamily, onRemoveFamily)
            }
        }
    }
}

/** The rules as list items: the banner, the three groups, the note; or the empty text. */
private fun LazyListScope.rules(
    ready: FiltersUiState.Ready,
    onAddFamily: (String) -> Unit,
    onRemoveFamily: (String) -> Unit
) {
    val filters = ready.filters
    if (filters.isEmpty) {
        item { Muted(stringResource(R.string.filters_empty), Modifier.padding(16.dp)) }
        return
    }
    item { HiddenNow(filters.hiddenNow) }
    if (filters.jobTypes.isNotEmpty()) {
        item { Heading(R.string.filters_job_types) }
        if (filters.families.isNotEmpty()) {
            item {
                JobTypes(
                    filters.families,
                    saving = ready.saving,
                    saveFailed = ready.saveFailed,
                    onAdd = onAddFamily,
                    onRemove = onRemoveFamily
                )
            }
        }
        group(filters.jobTypes, off = false)
    }
    if (filters.rules.isNotEmpty()) {
        item { Heading(R.string.filters_rules) }
        group(filters.rules, off = false)
    }
    if (filters.off.isNotEmpty()) {
        item { Heading(R.string.filters_off) }
        group(filters.off, off = true)
    }
    item {
        Muted(
            stringResource(R.string.filters_how_to_change),
            Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)
        )
    }
}

/**
 * The job types as chips, each with ✕ (a tap calls [onRemove]; not on the last one), then a field and
 * Add ([onAdd], or the keyboard's Done), and when the change applies. Nothing can change
 * while one is [saving]; [saveFailed] says the last one wasn't saved.
 */
@OptIn(ExperimentalLayoutApi::class) // FlowRow
@Composable
private fun JobTypes(
    families: List<String>,
    saving: Boolean,
    saveFailed: Boolean,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }
    val canAdd = !saving && draft.isNotBlank()
    val add = {
        if (canAdd) {
            onAdd(draft)
            draft = ""
        }
    }
    Column(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            families.forEach { name ->
                // The last one has no ✕: the server needs at least one job type.
                val removable = families.size > 1
                InputChip(
                    selected = false,
                    onClick = { if (removable) onRemove(name) },
                    enabled = !saving,
                    label = { Text(name) },
                    trailingIcon =
                        if (removable) {
                            {
                                Icon(
                                    painterResource(R.drawable.ic_close),
                                    contentDescription =
                                        stringResource(R.string.filters_remove, name),
                                    modifier = Modifier.size(InputChipDefaults.IconSize)
                                )
                            }
                        } else {
                            null
                        }
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                label = { Text(stringResource(R.string.filters_new_job_type)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() })
            )
            TextButton(onClick = add, enabled = canAdd) {
                Text(stringResource(R.string.filters_add))
            }
        }
        if (saveFailed) {
            Text(
                stringResource(R.string.filters_save_failed),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Muted(stringResource(R.string.filters_next_run))
    }
}

/** One group's rules, a hairline between two. */
private fun LazyListScope.group(lines: List<FilterLine>, off: Boolean) {
    items(lines.size) { index ->
        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        Rule(lines[index], off)
    }
}

/** "9 jobs hidden right now", as the web's banner at the top of Filters. */
@Composable
private fun HiddenNow(count: Int) {
    Row(
        modifier =
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painterResource(R.drawable.ic_visibility_off),
            contentDescription = null,
            modifier = Modifier.padding(top = 1.dp).size(20.dp)
        )
        Column {
            Text(
                pluralStringResource(R.plurals.filters_hidden_now, count, count),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                stringResource(R.string.filters_several),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

/** A group's heading, with a hairline above it, as the web's `.filter-block`. */
@Composable
private fun Heading(@StringRes text: Int) {
    Column(modifier = Modifier.padding(top = 20.dp)) {
        HorizontalDivider()
        Text(
            stringResource(text),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)
        )
    }
}

/**
 * One rule: its label and, for a hide rule, what it hides (in the pass colour; muted when
 * the rule is [off]); its effect on the right in the numbers' style.
 */
@Composable
private fun Rule(line: FilterLine, off: Boolean) {
    val colors = MaterialTheme.colorScheme
    val ink = if (off) colors.onSurfaceVariant else colors.onSurface
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(line.label, color = ink, style = MaterialTheme.typography.bodyLarge)
            if (line.hides != null) {
                val tint = if (off) colors.onSurfaceVariant else colors.tertiary
                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.ic_visibility_off),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        line.hides,
                        color = tint,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (off) FontWeight.Medium else FontWeight.SemiBold
                    )
                }
            }
        }
        Text(line.effect, color = ink, style = JobFinderType.score(15.sp), maxLines = 1)
    }
}

@Composable
private fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium
    )
}

/** The line at the top for [state]; `null` once the rules are here and fresh. */
@StringRes
fun filtersMessageRes(state: FiltersUiState): Int? = when (state) {
    FiltersUiState.Loading -> R.string.filters_loading

    is FiltersUiState.Error -> when (state.problem) {
        Problem.NoServer -> R.string.feed_no_server
        Problem.LoadFailed -> R.string.feed_error
    }

    is FiltersUiState.Ready -> if (state.refreshFailed) R.string.feed_refresh_error else null
}

// Made-up rules for the previews (never real ones).
private val sampleFilters =
    Filters(
        hiddenNow = 12,
        families = listOf("IT support / helpdesk", "network"),
        jobTypes = listOf(FilterLine("my job type", "+3"), FilterLine("other job type", "\u22128")),
        rules =
            listOf(
                FilterLine("senior title", "Hides", "Hides 9 jobs"),
                FilterLine("linux", "+2"),
                FilterLine("old ads", "\u22121 per 30 days")
            ),
        off = listOf(FilterLine("night shifts", "Hides", "Would hide 4 jobs"))
    )

@Composable
private fun PreviewFilters(state: FiltersUiState) {
    JobFinderTheme {
        Surface {
            FiltersScreen(state, run = null, onRefresh = {}, onBack = {}, onMe = {})
        }
    }
}

@Preview(name = "Filters", showSystemUi = true)
@Composable
private fun FiltersScreenPreview() {
    PreviewFilters(FiltersUiState.Ready(sampleFilters))
}

@Preview(name = "Filters, dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FiltersScreenDarkPreview() {
    PreviewFilters(FiltersUiState.Ready(sampleFilters))
}

@Preview(name = "No rules yet")
@Composable
private fun FiltersScreenEmptyPreview() {
    PreviewFilters(
        FiltersUiState.Ready(Filters(0, emptyList(), emptyList(), emptyList(), emptyList()))
    )
}

@Preview(name = "Only switched off")
@Composable
private fun FiltersScreenOffOnlyPreview() {
    PreviewFilters(
        FiltersUiState.Ready(
            sampleFilters.copy(hiddenNow = 0, jobTypes = emptyList(), rules = emptyList())
        )
    )
}
