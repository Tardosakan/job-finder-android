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
        onKeyword = viewModel::setKeyword,
        onPages = viewModel::setPages,
        onAdd = viewModel::add,
        onRemove = viewModel::remove,
        onBack = onBack
    )
}
