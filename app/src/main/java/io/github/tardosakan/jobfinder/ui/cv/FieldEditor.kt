package io.github.tardosakan.jobfinder.ui.cv

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import io.github.tardosakan.jobfinder.model.FieldValue

/**
 * Edits one [field] in a dialog: a text box (one entry per line for a list), a switch, or a
 * choice. "Save" gives the new value to [onSave]; "Cancel" or a tap outside calls
 * [onDismiss]. [error] is the server's last refusal, shown under the box; [saving] greys
 * out Save while the server answers.
 */
@Composable
fun FieldEditor(
    field: CvField,
    onSave: (FieldValue) -> Unit,
    onDismiss: () -> Unit,
    error: String? = null,
    saving: Boolean = false
) {
    val start = when (val value = field.value) {
        is FieldValue.Text -> value.text
        is FieldValue.Lines -> value.lines.joinToString("\n")
        else -> ""
    }
    var text by rememberSaveable(field.path) { mutableStateOf(start) }
    val startOn = (field.value as? FieldValue.Check)?.on == true
    var on by rememberSaveable(field.path) { mutableStateOf(startOn) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(field.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (field.kind) {
                    FieldKind.CHECK -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(field.label, Modifier.weight(1f))
                        Switch(checked = on, onCheckedChange = { on = it })
                    }

                    FieldKind.CHOICE -> field.choices.forEach { choice ->
                        Row(
                            Modifier.fillMaxWidth().clickable { text = choice },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = text == choice, onClick = { text = choice })
                            Text(
                                field.choiceText(choice).ifEmpty {
                                    stringResource(R.string.cv_choice_none)
                                }
                            )
                        }
                    }

                    FieldKind.LINES -> {
                        Text(
                            stringResource(R.string.cv_lines_hint),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Box(text, { text = it }, single = false)
                    }

                    FieldKind.AREA -> Box(text, { text = it }, single = false)

                    FieldKind.TEXT -> Box(text, { text = it }, single = true)
                }
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                onClick = {
                    onSave(
                        when (field.kind) {
                            FieldKind.CHECK -> FieldValue.Check(on)

                            FieldKind.LINES -> FieldValue.Lines(linesOf(text))

                            FieldKind.CHOICE ->
                                if (text.isEmpty()) FieldValue.Empty else FieldValue.Text(text)

                            else -> FieldValue.Text(text.trim())
                        }
                    )
                }
            ) { Text(stringResource(R.string.cv_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cv_cancel)) }
        }
    )
}

/** The editor's text box: one line, or a few for a list or a paragraph. */
@Composable
private fun Box(text: String, onChange: (String) -> Unit, single: Boolean) {
    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = single,
        minLines = if (single) 1 else 3,
        // A long text scrolls inside the box: the dialog stays short enough that the
        // keyboard never pushes Save off the screen.
        maxLines = if (single) 1 else 6
    )
}
