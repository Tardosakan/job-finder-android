package io.github.tardosakan.jobfinder.ui.cv

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.CvField
import io.github.tardosakan.jobfinder.model.CvItem
import io.github.tardosakan.jobfinder.model.FieldValue
import io.github.tardosakan.jobfinder.ui.TopBar

/**
 * The master CV for one [state]: the top bar (Back: [onBack]), a tab per language
 * ([onLanguage]), what the worker is doing, the sections ([onToggle] opens one; a field tap
 * gives it to [onEdit]; "Remove" gives an item's path to [onRemove] after a confirm),
 * "Approve" for a draft ([onApprove]) and "Upload a new CV" ([onUpload]). The editor shows
 * while [MasterCvUiState.editing]: [onSave], [onDismissEdit].
 */
@Composable
fun MasterCvScreen(
    state: MasterCvUiState,
    onBack: () -> Unit,
    onLanguage: (String) -> Unit,
    onToggle: (String) -> Unit,
    onEdit: (CvField) -> Unit,
    onSave: (FieldValue) -> Unit,
    onDismissEdit: () -> Unit,
    onRemove: (String) -> Unit,
    onApprove: () -> Unit,
    onUpload: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(R.string.cv_title), onBack = onBack) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.cvs.size > 1) {
                val index = state.cvs.indexOfFirst {
                    it.language == state.language
                }.coerceAtLeast(0)
                SecondaryTabRow(selectedTabIndex = index) {
                    state.cvs.forEach { cv ->
                        Tab(
                            selected = cv.language == state.language,
                            onClick = { onLanguage(cv.language) },
                            text = { Text(cv.language.uppercase()) }
                        )
                    }
                }
            }
            state.requests.forEach { request ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (request.open) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    Text(request.message, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Problem(state, onRetry)
            when {
                state.loading -> CircularProgressIndicator(
                    Modifier.align(Alignment.CenterHorizontally)
                )

                state.noServer -> Text(stringResource(R.string.cv_no_server))

                state.shown == null -> Text(stringResource(R.string.cv_none))

                else -> {
                    val cv = state.shown!!
                    Text(
                        stringResource(
                            if (cv.status ==
                                "draft"
                            ) {
                                R.string.cv_status_draft
                            } else {
                                R.string.cv_status_approved
                            }
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CvSections(cv.sections, state.open, onToggle) { item ->
                        MasterItem(item, onEdit, onRemove = { removing = it })
                    }
                    if (cv.status == "draft") {
                        Button(onClick = onApprove, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.cv_approve))
                        }
                    }
                }
            }
            if (!state.loading && !state.noServer) {
                OutlinedButton(
                    onClick = onUpload,
                    enabled = !state.working,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.cv_upload))
                }
            }
        }
    }
    state.editing?.let { field ->
        FieldEditor(field, onSave, onDismissEdit, error = state.editError, saving = state.saving)
    }
    removing?.let { path ->
        AlertDialog(
            onDismissRequest = { removing = null },
            text = { Text(stringResource(R.string.cv_remove_ask)) },
            confirmButton = {
                TextButton(onClick = {
                    onRemove(path)
                    removing = null
                }) { Text(stringResource(R.string.cv_remove)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    removing = null
                }) { Text(stringResource(R.string.cv_cancel)) }
            }
        )
    }
}

/** One item: each field as label, value and its ⚠ text; a tap edits. "Remove" when it can go. */
@Composable
private fun MasterItem(item: CvItem, onEdit: (CvField) -> Unit, onRemove: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item.fields.forEach { field -> FieldRow(field, onClick = { onEdit(field) }) }
        if (item.removable) {
            TextButton(onClick = {
                onRemove(item.path)
            }) { Text(stringResource(R.string.cv_remove)) }
        }
    }
}

/** A field's label over its value (an empty one shows a dash), with its flag in warning colour. */
@Composable
fun FieldRow(field: CvField, onClick: (() -> Unit)?) {
    Column(
        Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(vertical = 4.dp)
    ) {
        Text(
            field.label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium
        )
        Text(valueText(field.value).ifEmpty { "—" }, style = MaterialTheme.typography.bodyLarge)
        field.flag?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.tertiary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun valueText(value: FieldValue): String = when (value) {
    is FieldValue.Text -> value.text
    is FieldValue.Lines -> value.lines.joinToString("\n") { "• $it" }
    is FieldValue.Check -> stringResource(if (value.on) R.string.cv_yes else R.string.cv_no)
    FieldValue.Empty -> ""
}

/** A failed load or change: the server's words, or "couldn't reach", with Try again. */
@Composable
private fun Problem(state: MasterCvUiState, onRetry: () -> Unit) {
    val problem = state.problem ?: return
    Column {
        Text(
            problem.ifEmpty { stringResource(R.string.cv_unreachable) },
            color = MaterialTheme.colorScheme.error
        )
        TextButton(onClick = onRetry) { Text(stringResource(R.string.saved_try_again)) }
    }
}
