package io.github.tardosakan.jobfinder.ui.cv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.CvField
import io.github.tardosakan.jobfinder.model.CvItem
import io.github.tardosakan.jobfinder.model.FieldValue
import io.github.tardosakan.jobfinder.model.Mark
import io.github.tardosakan.jobfinder.model.Zone
import io.github.tardosakan.jobfinder.ui.TopBar

/**
 * A tailored CV's check screen for one [state]: the job in the top bar (Back: [onBack]),
 * what still blocks approval, then the sections ([onToggle]). In a draft, a field tap gives
 * it to [onEdit], "Remove" an item's path to [onRemove], "Confirm" a 🟡 mark's path to
 * [onConfirm], and "Approve" calls [onApprove] once nothing blocks. Once approved it is
 * read-only, with "Open PDF" ([onOpenPdf]). "Open ad" gives the ad's address to [onOpenAd].
 */
@Composable
fun CheckCvScreen(
    state: CheckCvUiState,
    onBack: () -> Unit,
    onToggle: (String) -> Unit,
    onEdit: (CvField) -> Unit,
    onSave: (FieldValue) -> Unit,
    onDismissEdit: () -> Unit,
    onRemove: (String) -> Unit,
    onConfirm: (String) -> Unit,
    onApprove: () -> Unit,
    onOpenAd: (String) -> Unit,
    onOpenPdf: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cv = state.cv
    Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title = cv?.title ?: stringResource(R.string.check_title),
                sub = cv?.company,
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.problem?.let {
                Text(
                    it.ifEmpty {
                        stringResource(R.string.cv_unreachable)
                    },
                    color = MaterialTheme.colorScheme.error
                )
                TextButton(onClick = onRetry) { Text(stringResource(R.string.saved_try_again)) }
            }
            when {
                state.loading -> CircularProgressIndicator(
                    Modifier.align(Alignment.CenterHorizontally)
                )

                state.noServer -> Text(stringResource(R.string.cv_no_server))

                cv != null -> {
                    Text(
                        stringResource(statusText(cv.status)),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (cv.problems.isNotEmpty()) Problems(cv.problems)
                    cv.other.forEach { MarkLine(it, state.editable, onConfirm) }
                    CvSections(cv.sections, state.open, onToggle) { item ->
                        CheckItem(item, state.editable, onEdit, onRemove, onConfirm)
                    }
                    if (state.editable) {
                        Button(
                            onClick = onApprove,
                            enabled = cv.canApprove,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.cv_approve))
                        }
                    }
                    if (cv.status == "approved") {
                        Button(onClick = onOpenPdf, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.check_open_pdf))
                        }
                    }
                    OutlinedButton(onClick = {
                        onOpenAd(cv.url)
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.check_open_ad))
                    }
                }
            }
        }
    }
    state.editing?.let { field ->
        FieldEditor(field, onSave, onDismissEdit, error = state.editError, saving = state.saving)
    }
}

private fun statusText(status: String): Int = when (status) {
    "draft" -> R.string.check_status_draft
    "rendering" -> R.string.check_status_rendering
    "approved" -> R.string.check_status_approved
    else -> R.string.check_status_sent
}

/** What still blocks approval, in a red box. */
@Composable
private fun Problems(problems: List<String>) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        problems.forEach { Text(it, color = MaterialTheme.colorScheme.onErrorContainer) }
    }
}

/** One item: its head and sub, its fields with their marks, its own marks, "Remove". */
@Composable
private fun CheckItem(
    item: CvItem,
    editable: Boolean,
    onEdit: (CvField) -> Unit,
    onRemove: (String) -> Unit,
    onConfirm: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (item.head.isNotEmpty()) Text(item.head, style = MaterialTheme.typography.titleSmall)
        if (item.sub.isNotEmpty()) {
            Text(
                item.sub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        item.marks.forEach { MarkLine(it, editable, onConfirm) }
        item.fields.forEach { field ->
            FieldRow(field, onClick = if (editable) ({ onEdit(field) }) else null)
            field.marks.forEach { MarkLine(it, editable, onConfirm) }
        }
        if (editable && item.removable) {
            TextButton(onClick = {
                onRemove(item.path)
            }) { Text(stringResource(R.string.cv_remove)) }
        }
    }
}

/**
 * A mark: 🔴 "Blocks approval" or 🟡 "To confirm", the words marked and what to check. An
 * unconfirmed 🟡 in a draft has "Confirm".
 */
@Composable
private fun MarkLine(mark: Mark, editable: Boolean, onConfirm: (String) -> Unit) {
    val red = mark.zone == Zone.RED
    val colour = if (red) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        val label = when {
            red -> R.string.cv_section_blocked
            mark.confirmed -> R.string.check_confirmed
            else -> R.string.cv_section_confirm
        }
        Text(
            "${stringResource(label)}: ${mark.text}",
            color = colour,
            style = MaterialTheme.typography.labelLarge
        )
        // A red mark's words ("Splunk, 2019"), as the web shows them; a yellow one's are
        // in its notes.
        if (red && mark.detail.isNotEmpty()) {
            Text(mark.detail, style = MaterialTheme.typography.bodySmall)
        }
        mark.notes.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (!red && !mark.confirmed && editable) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    onConfirm(mark.path)
                }) { Text(stringResource(R.string.check_confirm)) }
            }
        }
    }
}
