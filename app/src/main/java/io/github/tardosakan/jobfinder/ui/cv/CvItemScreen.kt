package io.github.tardosakan.jobfinder.ui.cv

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import io.github.tardosakan.jobfinder.model.FieldKind
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.aboveKeyboard

/**
 * One master CV item on its own page: every field of [state] at once (a text box, one
 * entry per line for a list, a switch, a choice), the server's refusal under them, and
 * Save ([onSave]), Cancel ([onCancel], as Back) and, for an existing list item, Remove
 * ([onRemove], after a confirm). Typing goes to [onText], a switch to [onCheck].
 */
@Composable
fun CvItemScreen(
    state: CvItemUiState,
    onText: (path: String, text: String) -> Unit,
    onCheck: (path: String, on: Boolean) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var removing by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = state.title, onBack = onCancel) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .aboveKeyboard(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.fields.forEach { field -> FieldInput(field, state, onText, onCheck) }
            state.error?.let {
                Text(
                    it.ifEmpty { stringResource(R.string.cv_unreachable) },
                    color = MaterialTheme.colorScheme.error
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.canRemove) {
                    TextButton(onClick = { removing = true }, enabled = !state.saving) {
                        Text(
                            stringResource(R.string.cv_remove),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Text("", Modifier.weight(1f))
                OutlinedButton(onClick = onCancel) { Text(stringResource(R.string.cv_cancel)) }
                Button(onClick = onSave, enabled = !state.saving) {
                    Text(stringResource(R.string.cv_save))
                }
            }
        }
    }
    if (removing) {
        AlertDialog(
            onDismissRequest = { removing = false },
            text = { Text(stringResource(R.string.cv_remove_ask)) },
            confirmButton = {
                TextButton(onClick = {
                    removing = false
                    onRemove()
                }) { Text(stringResource(R.string.cv_remove_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { removing = false }) {
                    Text(stringResource(R.string.cv_cancel))
                }
            }
        )
    }
}

/** One field's label and its input; its flag (unsure, odd dates) under it. */
@Composable
private fun FieldInput(
    field: CvField,
    state: CvItemUiState,
    onText: (String, String) -> Unit,
    onCheck: (String, Boolean) -> Unit
) {
    val text = state.texts[field.path].orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when (field.kind) {
            FieldKind.CHECK -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(field.label, Modifier.weight(1f))
                Switch(
                    checked = state.checks[field.path] == true,
                    onCheckedChange = { onCheck(field.path, it) }
                )
            }

            FieldKind.CHOICE -> {
                Text(
                    field.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium
                )
                field.choices.forEach { choice ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onText(field.path, choice) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = text == choice, onClick = {
                            onText(field.path, choice)
                        })
                        Text(
                            field.choiceText(choice).ifEmpty {
                                stringResource(R.string.cv_choice_none)
                            }
                        )
                    }
                }
            }

            else -> {
                val many = field.kind != FieldKind.TEXT
                OutlinedTextField(
                    value = text,
                    onValueChange = { onText(field.path, it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(field.label) },
                    singleLine = !many,
                    minLines = if (many) 3 else 1,
                    supportingText = if (field.kind == FieldKind.LINES) {
                        { Text(stringResource(R.string.cv_lines_hint)) }
                    } else {
                        null
                    }
                )
            }
        }
        field.flag?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.tertiary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
