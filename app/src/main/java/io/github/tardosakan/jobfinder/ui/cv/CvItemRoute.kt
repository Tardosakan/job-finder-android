package io.github.tardosakan.jobfinder.ui.cv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** An item's edit page with its [viewModel]; [onClose] once saved, removed or cancelled. */
@Composable
fun CvItemRoute(viewModel: CvItemViewModel, onClose: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.done, state.missing) {
        if (state.done || state.missing) onClose()
    }
    CvItemScreen(
        state = state,
        onText = viewModel::setText,
        onCheck = viewModel::setCheck,
        onSave = viewModel::save,
        onCancel = onClose,
        onRemove = viewModel::remove
    )
}
