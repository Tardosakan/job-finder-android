package io.github.tardosakan.jobfinder.ui.cv

import androidx.annotation.StringRes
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.CvField
import io.github.tardosakan.jobfinder.model.CvItem
import io.github.tardosakan.jobfinder.model.CvRequest
import io.github.tardosakan.jobfinder.model.FieldValue
import io.github.tardosakan.jobfinder.ui.ChoiceSwitch
import io.github.tardosakan.jobfinder.ui.TopBar

/**
 * The master CV for one [state]: the top bar (Back: [onBack]), an EN | HU switch
 * ([onLanguage]), what the worker is doing (a failed update of the other language has
 * Retry: [onRetryMirror]), the sections ([onToggle] opens one). An open section lists its
 * items short (a job's title and dates), each with "Edit" ([onEditItem] gets the section and
 * the item's path, "" for contact and summary), and a list section ends with "Add"
 * ([onAdd]). "Approve" for a draft ([onApprove]) and "Upload a new CV" ([onUpload]).
 */
@Composable
fun MasterCvScreen(
    state: MasterCvUiState,
    onBack: () -> Unit,
    onLanguage: (String) -> Unit,
    onToggle: (String) -> Unit,
    onEditItem: (section: String, path: String) -> Unit,
    onAdd: (String) -> Unit,
    onApprove: () -> Unit,
    onUpload: () -> Unit,
    onRetry: () -> Unit,
    onRetryMirror: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            val languages = state.cvs.map { it.language }
            if (languages.size > 1) {
                ChoiceSwitch(
                    choices = languages,
                    selected = state.language ?: languages.first(),
                    icon = { R.drawable.ic_public },
                    label = { stringResource(languageName(it)) },
                    onSelect = onLanguage,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            state.shownRequests.forEach { request -> RequestLine(request, onRetryMirror) }
            state.notes.forEach {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.bodyMedium
                )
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
                    CvSections(
                        cv.sections,
                        state.open,
                        onToggle,
                        footer = { section ->
                            if (section.blank != null) {
                                TextButton(onClick = { onAdd(section.name) }) {
                                    Icon(
                                        painterResource(R.drawable.ic_add),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        stringResource(R.string.cv_add),
                                        Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        }
                    ) { item ->
                        val section = cv.sections.first { item in it.items }
                        ItemRow(item) { onEditItem(section.name, item.path) }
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
}

/** What the worker is doing, in its words; a mirror Retry can send again has Retry. */
@Composable
private fun RequestLine(request: CvRequest, onRetryMirror: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (request.open) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
        Text(
            request.message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        if (request.retry) {
            TextButton(onClick = onRetryMirror) { Text(stringResource(R.string.cv_mirror_retry)) }
        }
    }
}

/** One item, short: its name over its dates (or a field's flag), and a visible Edit. */
@Composable
private fun ItemRow(item: CvItem, onEdit: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                item.head.ifEmpty { "—" },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item.sub.isNotEmpty()) {
                Text(
                    item.sub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            item.fields.firstNotNullOfOrNull { it.flag }?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        OutlinedButton(onClick = onEdit) {
            Icon(
                painterResource(R.drawable.ic_edit),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(stringResource(R.string.cv_edit), Modifier.padding(start = 8.dp))
        }
    }
}

@StringRes
private fun languageName(code: String): Int =
    if (code == "hu") R.string.cv_language_hu else R.string.cv_language_en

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
