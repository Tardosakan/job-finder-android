package io.github.tardosakan.jobfinder.ui.cv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** The check screen with its [viewModel]; "Open ad" goes to [onOpenAd], "Open PDF" to [onOpenPdf]. */
@Composable
fun CheckCvRoute(
    viewModel: CheckCvViewModel,
    onBack: () -> Unit,
    onOpenAd: (String) -> Unit,
    onOpenPdf: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CheckCvScreen(
        state = state,
        onBack = onBack,
        onToggle = viewModel::toggle,
        onEdit = viewModel::edit,
        onSave = viewModel::save,
        onDismissEdit = viewModel::dismissEdit,
        onRemove = viewModel::remove,
        onConfirm = viewModel::confirm,
        onApprove = viewModel::approve,
        onOpenAd = onOpenAd,
        onOpenPdf = onOpenPdf,
        onRetry = viewModel::refresh
    )
}
