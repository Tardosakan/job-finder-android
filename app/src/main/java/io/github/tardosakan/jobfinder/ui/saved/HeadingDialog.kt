package io.github.tardosakan.jobfinder.ui.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R

/** The most a title or a company may have, as the server takes them. */
private const val MAX_HEADING_CHARS = 200

/**
 * An added job's Edit (its ⋮ menu): the job title and the company, filled in with [title]
 * and [company]. Save gives both to [onSave] (as typed; the ViewModel trims them), and only
 * for a title of 1–200 characters after trimming and a company of at most 200. Cancel, a
 * tap outside or Back: [onDismiss].
 */
@Composable
fun HeadingDialog(
    title: String,
    company: String?,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var typedTitle by rememberSaveable { mutableStateOf(title) }
    var typedCompany by rememberSaveable { mutableStateOf(company.orEmpty()) }
    val titleLength = typedTitle.trim().length
    val canSave = titleLength in 1..MAX_HEADING_CHARS &&
        typedCompany.trim().length <= MAX_HEADING_CHARS
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.saved_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = typedTitle,
                    onValueChange = { typedTitle = it },
                    label = { Text(stringResource(R.string.added_title_label)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = typedCompany,
                    onValueChange = { typedCompany = it },
                    label = { Text(stringResource(R.string.added_company_label)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(typedTitle, typedCompany) }, enabled = canSave) {
                Text(stringResource(R.string.add_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.saved_cancel)) }
        }
    )
}
