package io.github.tardosakan.jobfinder.ui.searches

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.network.JobDto
import io.github.tardosakan.jobfinder.data.network.JobListItemDto
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.aboveKeyboard
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * My searches for one [state], as the web's `/searches`: the top bar (Back: [onBack]), what
 * the list is for, the account's jobs as chips (a tap removes one: [onRemove] with its id),
 * the box ([onTyped]) with the list's jobs it may mean under it (a tap picks one:
 * [onPick]; the keyboard's Done picks the first: [onPickFirst]), then "no job starts like
 * that", the server's refusal, "Couldn't save", or the next-run line after a pick.
 */
@OptIn(ExperimentalLayoutApi::class) // FlowRow
@Composable
fun SearchesScreen(
    state: SearchesUiState,
    onTyped: (String) -> Unit,
    onPick: (String) -> Unit,
    onPickFirst: () -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hungarian = Locale.current.language == "hu"
    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(R.string.searches_title), onBack = onBack) }
    ) { contentPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .aboveKeyboard(contentPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Muted(stringResource(R.string.searches_intro))
            if (state.unreachable) {
                Muted(stringResource(R.string.cv_unreachable))
                return@Column
            }
            if (!state.loading && state.jobs.isEmpty()) {
                Muted(stringResource(R.string.searches_empty))
            }
            if (state.jobs.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.jobs.forEach { job ->
                        InputChip(
                            selected = false,
                            onClick = { onRemove(job.id) },
                            enabled = !state.saving,
                            label = { Text(job.name) },
                            trailingIcon = {
                                Icon(
                                    painterResource(R.drawable.ic_close),
                                    contentDescription =
                                        stringResource(R.string.searches_remove, job.name),
                                    modifier = Modifier.size(InputChipDefaults.IconSize)
                                )
                            }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = state.typed,
                onValueChange = onTyped,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.searches_keyword)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onPickFirst() })
            )
            if (state.suggestions.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column {
                        state.suggestions.forEach { job ->
                            val main = if (hungarian) job.hu else job.en
                            val other = if (hungarian) job.en else job.hu
                            ListItem(
                                headlineContent = { Text(main) },
                                supportingContent =
                                    if (other.equals(main, ignoreCase = true)) {
                                        null
                                    } else {
                                        ({ Text(other) })
                                    },
                                colors =
                                    ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier =
                                    Modifier.clickable(enabled = !state.saving) { onPick(job.id) }
                            )
                        }
                    }
                }
            }
            if (state.noMatch) Muted(stringResource(R.string.searches_no_match))
            state.problem?.let { Problem(it) }
            if (state.failed) Problem(stringResource(R.string.searches_failed))
            if (state.added) Muted(stringResource(R.string.searches_next_run))
        }
    }
}

@Composable
private fun Muted(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun Problem(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}

@Preview(showBackground = true)
@Composable
private fun SearchesScreenPreview() {
    JobFinderTheme {
        Surface {
            SearchesScreen(
                state =
                    SearchesUiState(
                        loading = false,
                        jobs = listOf(
                            JobDto("system-administrator", "system administrator", "it"),
                            JobDto("software-tester", "software tester", "it")
                        ),
                        typed = "help",
                        suggestions = listOf(
                            JobListItemDto("helpdesk", "helpdesk", "helpdesk", emptyList(), "it")
                        )
                    ),
                onTyped = {},
                onPick = {},
                onPickFirst = {},
                onRemove = {},
                onBack = {}
            )
        }
    }
}
