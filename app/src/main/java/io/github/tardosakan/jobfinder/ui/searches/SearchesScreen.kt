package io.github.tardosakan.jobfinder.ui.searches

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.network.SearchDto
import io.github.tardosakan.jobfinder.ui.ChoiceSwitch
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * My searches for one [state], as the web's `/searches`: the top bar (Back: [onBack]), what
 * the searches are for, the keywords as chips (a tap removes one: [onRemove] with its id),
 * the keyword box ([onKeyword]) with Add ([onAdd]), the pages 1 | 2 ([onPages]), then the
 * server's refusal, "Couldn't save", or the next-run line after an add.
 */
@OptIn(ExperimentalLayoutApi::class) // FlowRow
@Composable
fun SearchesScreen(
    state: SearchesUiState,
    onKeyword: (String) -> Unit,
    onPages: (Int) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(R.string.searches_title), onBack = onBack) }
    ) { contentPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(contentPadding)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Muted(stringResource(R.string.searches_intro))
            if (state.unreachable) {
                Muted(stringResource(R.string.cv_unreachable))
                return@Column
            }
            if (!state.loading && state.searches.isEmpty()) {
                Muted(stringResource(R.string.searches_empty))
            }
            if (state.searches.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.searches.forEach { search ->
                        InputChip(
                            selected = false,
                            onClick = { onRemove(search.id) },
                            enabled = !state.saving,
                            label = { Text(search.keyword) },
                            trailingIcon = {
                                Icon(
                                    painterResource(R.drawable.ic_close),
                                    contentDescription =
                                        stringResource(R.string.searches_remove, search.keyword),
                                    modifier = Modifier.size(InputChipDefaults.IconSize)
                                )
                            }
                        )
                    }
                }
            }
            val canAdd = !state.saving && state.keyword.isNotBlank()
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.keyword,
                    onValueChange = onKeyword,
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.searches_keyword)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (canAdd) onAdd() })
                )
                OutlinedButton(onClick = onAdd, enabled = canAdd) {
                    Text(stringResource(R.string.searches_add))
                }
            }
            Text(
                stringResource(R.string.searches_pages),
                style = MaterialTheme.typography.bodyMedium
            )
            ChoiceSwitch(
                choices = (1..state.maxPages).toList(),
                selected = state.pages,
                icon = { null },
                label = { it.toString() },
                onSelect = onPages,
                modifier = Modifier.fillMaxWidth()
            )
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
                        searches = listOf(
                            SearchDto(1, "rendszergazda", 2),
                            SearchDto(2, "tesztelő", 1)
                        ),
                        added = true
                    ),
                onKeyword = {},
                onPages = {},
                onAdd = {},
                onRemove = {},
                onBack = {}
            )
        }
    }
}
