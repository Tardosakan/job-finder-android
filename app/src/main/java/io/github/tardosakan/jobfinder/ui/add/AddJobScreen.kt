package io.github.tardosakan.jobfinder.ui.add

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.ui.aboveKeyboard
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import java.text.NumberFormat
import kotlinx.coroutines.launch

/**
 * The Add form for [state]: ✕ ([onClose]), "Add a job" and Save ([onSave], only when
 * [AddJobUiState.canSave]); the intro; the big "The ad" box ([onText]); under it Paste,
 * which reads the clipboard only when tapped and gives its text to [onPaste], and the hint
 * (the count, too short, too long); the link box ([onLink]); and the error, if any.
 */
@OptIn(ExperimentalMaterial3Api::class) // TopAppBar
@Composable
fun AddJobScreen(
    state: AddJobUiState,
    onText: (String) -> Unit,
    onLink: (String) -> Unit,
    onPaste: (String) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    // Back waits too while saving (as ✕): the form closes once the server said yes.
    BackHandler(enabled = state.saving) {}
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.add_title)) },
                navigationIcon = {
                    // Not while saving: leaving would cancel the add half-way.
                    IconButton(onClick = onClose, enabled = !state.saving) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.add_close)
                        )
                    }
                },
                actions = {
                    TextButton(onClick = onSave, enabled = state.canSave) {
                        Text(stringResource(R.string.add_save))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .aboveKeyboard(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.add_intro),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedTextField(
                value = state.text,
                onValueChange = onText,
                label = { Text(stringResource(R.string.add_text_label)) },
                minLines = 8,
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        scope.launch {
                            // Text only: a link to a file or an app (an image, say) is not an
                            // ad, and reading it would block the screen.
                            val clip = clipboard.getClipEntry()?.clipData
                            val text = clip?.takeIf { it.itemCount > 0 }
                                ?.getItemAt(0)?.text?.toString()
                            if (!text.isNullOrBlank()) onPaste(text)
                        }
                    }
                ) { Text(stringResource(R.string.add_paste)) }
                Hint(state.hint)
            }
            OutlinedTextField(
                value = state.link,
                onValueChange = onLink,
                label = { Text(stringResource(R.string.add_link_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth()
            )
            val error = state.error ?: state.errorRes?.let { stringResource(it) }
            if (error != null) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

/** The line beside Paste: the count, or why it is short or too long (in the error colour). */
@Composable
private fun RowScope.Hint(hint: PasteHint) {
    val count = NumberFormat.getIntegerInstance()
    val (text, warn) = when (hint) {
        PasteHint.Empty -> return
        is PasteHint.Count -> stringResource(R.string.add_chars, count.format(hint.chars)) to false
        is PasteHint.Short -> stringResource(R.string.add_short) to true
        is PasteHint.TooLong -> stringResource(R.string.add_too_long) to true
    }
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        modifier = Modifier.weight(1f, fill = false).padding(start = 8.dp),
        color = if (warn) colors.error else colors.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun PreviewAdd(state: AddJobUiState) {
    JobFinderTheme {
        AddJobScreen(state, onText = {}, onLink = {}, onPaste = {}, onSave = {}, onClose = {})
    }
}

@Preview(name = "Empty")
@Composable
private fun AddJobEmptyPreview() {
    PreviewAdd(AddJobUiState())
}

@Preview(name = "Short, dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AddJobShortPreview() {
    PreviewAdd(AddJobUiState(text = "Junior Python fejlesztő\nPélda Kft."))
}

@Preview(name = "Big font", fontScale = 2f)
@Composable
private fun AddJobBigFontPreview() {
    PreviewAdd(AddJobUiState(text = "Feladatok… ".repeat(120), link = "https://example.com/ad/1"))
}
