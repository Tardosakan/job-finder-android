package io.github.tardosakan.jobfinder.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The Add form with its [viewModel]: hands the state to [AddJobScreen], which only draws.
 * ✕ calls [onClose]; once the job was added, [onClose] too (Saved loads again on return).
 */
@Composable
fun AddJobRoute(viewModel: AddJobViewModel, onClose: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val done by viewModel.done.collectAsStateWithLifecycle()
    LaunchedEffect(done) { if (done) onClose() }
    AddJobScreen(
        state = state,
        onText = viewModel::text,
        onLink = viewModel::link,
        onPaste = viewModel::paste,
        onSave = viewModel::save,
        onClose = onClose
    )
}
