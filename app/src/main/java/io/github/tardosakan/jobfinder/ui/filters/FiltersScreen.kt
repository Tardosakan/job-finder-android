package io.github.tardosakan.jobfinder.ui.filters

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.FilterForm
import io.github.tardosakan.jobfinder.model.FilterState
import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.model.Level
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.aboveKeyboard
import io.github.tardosakan.jobfinder.ui.feed.Problem
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * The Filters screen for one [state]: the top bar (Back for [onBack], "Filters"; no Me
 * button, Me is on the Feed), the "Filled in from your CV" banner with "Looks
 * right" ([onLooksRight]) while the form waits for its check, how many jobs are hidden now,
 * then the form's five sections: Where, My level, Languages I speak, Hide titles
 * with, Student jobs (its switch [onHideStudents]; its words only while it is on). A chip's ✕ calls [onRemoveChip], a field's Add [onAddChip]; Remote [onRemoteOk], a
 * level [onLevel], the years [onMaxYears]. Each change is saved at once; nothing can change
 * while one saves. Pull down to call [onRefresh].
 */
@OptIn(ExperimentalMaterial3Api::class) // PullToRefreshBox
@Composable
fun FiltersScreen(
    state: FiltersUiState,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onAddChip: (ChipList, String) -> Unit = { _, _ -> },
    onRemoveChip: (ChipList, String) -> Unit = { _, _ -> },
    onRemoteOk: (Boolean) -> Unit = {},
    onHideStudents: (Boolean) -> Unit = {},
    onLevel: (Level) -> Unit = {},
    onMaxYears: (Int?) -> Unit = {},
    onLooksRight: () -> Unit = {}
) {
    val ready = state as? FiltersUiState.Ready
    val spinning = state is FiltersUiState.Loading || ready?.refreshing == true
    val message = filtersMessageRes(state)
    val pull = rememberPullToRefreshState()
    val actions =
        FormActions(
            addChip = onAddChip,
            removeChip = onRemoveChip,
            remoteOk = onRemoteOk,
            hideStudents = onHideStudents,
            level = onLevel,
            maxYears = onMaxYears,
            looksRight = onLooksRight
        )
    Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title = stringResource(R.string.filters_title),
                onBack = onBack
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
            LazyColumn(
                modifier = Modifier.fillMaxSize().aboveKeyboard(contentPadding),
                contentPadding = contentPadding
            ) {
                if (message != null) {
                    item { Muted(stringResource(message), Modifier.padding(16.dp)) }
                }
                if (ready != null) form(ready, actions)
            }
        }
    }
}

/** What the form's controls call; one bundle, so the list's parts take one argument. */
private class FormActions(
    val addChip: (ChipList, String) -> Unit,
    val removeChip: (ChipList, String) -> Unit,
    val remoteOk: (Boolean) -> Unit,
    val hideStudents: (Boolean) -> Unit,
    val level: (Level) -> Unit,
    val maxYears: (Int?) -> Unit,
    val looksRight: () -> Unit
)

/** The banner (only while the form waits for its check), the hidden count, the five sections. */
private fun LazyListScope.form(ready: FiltersUiState.Ready, actions: FormActions) {
    val form = ready.filters.form
    val enabled = !ready.saving
    val failed = { section: FormSection -> ready.saveFailed?.takeIf { it.section == section } }
    if (ready.filters.state == FilterState.FILLED) {
        item(key = "check") { CheckBanner(enabled, failed(FormSection.CHECK), actions.looksRight) }
    }
    ready.filters.draftNote?.let { note ->
        item(key = "draft") { Muted(note, Modifier.padding(16.dp)) }
    }
    item(key = "hidden") { HiddenNow(ready.filters.hiddenNow) }
    item(key = "where") {
        Section(R.string.filters_where, failed(FormSection.WHERE)) {
            Chips(ChipList.PLACES, form.places, R.string.filters_new_place, enabled, actions)
            SwitchRow(R.string.filters_remote_ok, form.remoteOk, enabled, actions.remoteOk)
        }
    }
    item(key = "level") {
        Section(R.string.filters_level, failed(FormSection.LEVEL)) {
            Levels(form.level, enabled, actions.level)
            if (form.level?.asksYears == true) MaxYears(form.maxYears, enabled, actions.maxYears)
        }
    }
    item(key = "languages") {
        Section(R.string.filters_languages, failed(FormSection.LANGUAGES)) {
            // The server keeps "english"; the chip says "English", or "angol" in Hungarian.
            Chips(
                ChipList.LANGUAGES,
                form.languages,
                R.string.filters_new_language,
                enabled,
                actions,
                show = { word ->
                    ready.filters.languageLabels[word]
                        ?: word.replaceFirstChar { it.titlecase() }
                }
            )
        }
    }
    item(key = "hide_titles") {
        Section(R.string.filters_hide_titles, failed(FormSection.HIDE_TITLES)) {
            Chips(
                ChipList.HIDE_TITLES,
                form.hideTitles,
                R.string.filters_new_title_word,
                enabled,
                actions
            )
        }
    }
    item(key = "students") {
        Section(R.string.filters_students, failed(FormSection.STUDENTS)) {
            SwitchRow(
                R.string.filters_hide_students,
                form.hideStudents,
                enabled,
                actions.hideStudents
            )
            if (form.hideStudents) {
                Muted(stringResource(R.string.filters_student_words))
                Chips(
                    ChipList.STUDENT_WORDS,
                    form.studentWords,
                    R.string.filters_new_student_word,
                    enabled,
                    actions
                )
            }
        }
    }
    item(key = "note") {
        Muted(
            stringResource(R.string.filters_next_run),
            Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp)
        )
    }
}

/** "Filled in from your CV…" and "Looks right" ([onLooksRight]); [failed] when it wasn't saved. */
@Composable
private fun CheckBanner(enabled: Boolean, failed: SaveFailed?, onLooksRight: () -> Unit) {
    Column(
        modifier =
            Modifier
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.secondaryContainer,
                    RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.filters_filled),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.bodyMedium
        )
        FilledTonalButton(onClick = onLooksRight, enabled = enabled) {
            Text(stringResource(R.string.filters_looks_right))
        }
        if (failed != null) Failure(failed)
    }
}

/**
 * One section: a hairline, its [heading], then [content] and, when its last change
 * [failed], why, as the web's `.filter-block`.
 */
@Composable
private fun Section(
    @StringRes heading: Int,
    failed: SaveFailed?,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.padding(top = 20.dp)) {
        HorizontalDivider()
        Text(
            stringResource(heading),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)
                .semantics { heading() }
        )
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
            if (failed != null) Failure(failed)
        }
    }
}

/** Why a change wasn't saved: the server's words, or "Couldn't save" when it wasn't reached. */
@Composable
private fun Failure(failed: SaveFailed) {
    Text(
        failed.problem ?: stringResource(R.string.filters_save_failed),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium
    )
}

/**
 * The [chips] of [list], each with ✕, then a field ([fieldLabel]) and Add (or the
 * keyboard's Done). A chip shows [show] of its word; the word itself goes to the actions.
 */
@OptIn(ExperimentalLayoutApi::class) // FlowRow
@Composable
private fun Chips(
    list: ChipList,
    chips: List<String>,
    @StringRes fieldLabel: Int,
    enabled: Boolean,
    actions: FormActions,
    show: (String) -> String = { it }
) {
    var draft by rememberSaveable { mutableStateOf("") }
    val canAdd = enabled && draft.isNotBlank()
    val add = {
        if (canAdd) {
            actions.addChip(list, draft)
            draft = ""
        }
    }
    if (chips.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            chips.forEach { word ->
                InputChip(
                    selected = false,
                    onClick = { actions.removeChip(list, word) },
                    enabled = enabled,
                    label = { Text(show(word)) },
                    trailingIcon = {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(
                                R.string.filters_remove,
                                show(word)
                            ),
                            modifier = Modifier.size(InputChipDefaults.IconSize)
                        )
                    }
                )
            }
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
            label = { Text(stringResource(fieldLabel)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { add() })
        )
        TextButton(onClick = add, enabled = canAdd) {
            Text(stringResource(R.string.filters_add))
        }
    }
}

/** A switch with its [label] ("Remote is OK"): the whole row toggles ([onChange]). */
@Composable
private fun SwitchRow(
    @StringRes label: Int,
    on: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(
                    value = on,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onChange
                )
                .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(label),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge
        )
        Switch(checked = on, onCheckedChange = null, enabled = enabled)
    }
}

/** The four levels as chips, [level] pressed (Entry+Junior presses both); a tap calls [onPick]. */
@OptIn(ExperimentalLayoutApi::class) // FlowRow
@Composable
private fun Levels(level: Level?, enabled: Boolean, onPick: (Level) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Level.buttons.forEach { choice ->
            FilterChip(
                selected = level?.presses(choice) == true,
                onClick = { onPick(choice) },
                enabled = enabled,
                label = { Text(stringResource(levelRes(choice))) }
            )
        }
    }
}

@StringRes
private fun levelRes(level: Level): Int = when (level) {
    Level.ENTRY -> R.string.filters_level_entry
    Level.JUNIOR, Level.ENTRY_JUNIOR -> R.string.filters_level_junior
    Level.MEDIOR -> R.string.filters_level_medior
    Level.SENIOR -> R.string.filters_level_senior
}

/**
 * "Hide jobs that ask for N+ years": a number field (digits only, empty for no limit) and
 * Set (or Done), which calls [onSet] when the number differs from [years].
 */
@Composable
private fun MaxYears(years: Int?, enabled: Boolean, onSet: (Int?) -> Unit) {
    // Starts again from the server's number after each save.
    var draft by rememberSaveable(years) { mutableStateOf(years?.toString().orEmpty()) }
    val typed = draft.toIntOrNull()
    val canSet = enabled && typed != years
    val set = { if (canSet) onSet(typed) }
    Text(stringResource(R.string.filters_max_years), style = MaterialTheme.typography.bodyLarge)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { text -> draft = text.filter(Char::isDigit).take(2) },
            modifier = Modifier.width(96.dp),
            label = { Text(stringResource(R.string.filters_max_years_field)) },
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { set() })
        )
        TextButton(onClick = set, enabled = canSet) {
            Text(stringResource(R.string.filters_set))
        }
    }
    Muted(stringResource(R.string.filters_max_years_hint))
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
            if (count > 0) {
                Text(
                    stringResource(R.string.filters_several),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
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

/** The line at the top for [state]; `null` once the form is here and fresh. */
@StringRes
fun filtersMessageRes(state: FiltersUiState): Int? = when (state) {
    FiltersUiState.Loading -> R.string.filters_loading

    is FiltersUiState.Error -> when (state.problem) {
        Problem.NoServer -> R.string.feed_no_server
        Problem.LoadFailed -> R.string.feed_error
    }

    is FiltersUiState.Ready -> if (state.refreshFailed) R.string.feed_refresh_error else null
}

// A made-up form for the previews (never a real one).
private val sampleFilters =
    Filters(
        hiddenNow = 12,
        state = FilterState.CONFIRMED,
        form =
            FilterForm(
                places = listOf("Budapest", "Pest megye"),
                remoteOk = true,
                level = Level.JUNIOR,
                maxYears = 3,
                languages = listOf("hungarian", "english"),
                hideTitles = listOf("senior", "diákmunka"),
                hideStudents = true,
                studentWords = listOf("gyakornok*", "intern")
            )
    )

@Composable
private fun PreviewFilters(state: FiltersUiState) {
    JobFinderTheme {
        Surface {
            FiltersScreen(state, onRefresh = {}, onBack = {})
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

@Preview(name = "Filled in from the CV", showSystemUi = true)
@Composable
private fun FiltersScreenFilledPreview() {
    PreviewFilters(FiltersUiState.Ready(sampleFilters.copy(state = FilterState.FILLED)))
}

@Preview(name = "A new profile", showSystemUi = true)
@Composable
private fun FiltersScreenEmptyPreview() {
    PreviewFilters(FiltersUiState.Ready(Filters(0, FilterState.EMPTY, FilterForm())))
}
