package io.github.tardosakan.jobfinder.ui.searches

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** My searches with its [viewModel]; Back calls [onBack]. */
@Composable
fun SearchesRoute(viewModel: SearchesViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SearchesScreen(
        state = state,
        onTyped = viewModel::setTyped,
        onPick = viewModel::pick,
        onPickFirst = viewModel::pickFirst,
        onRemove = viewModel::remove,
        onBack = onBack
    )
}
