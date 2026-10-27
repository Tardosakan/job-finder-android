package io.github.tardosakan.jobfinder.ui.saved

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Saved with its [viewModel]: watches the state (only while the app is visible) and hands
 * it to [SavedScreen], which only draws. A tapped row's ad address goes to [onOpen]; the top
 * bar's Back arrow calls [onBack].
 */
@Composable
fun SavedRoute(viewModel: SavedViewModel, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SavedScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onOpen = onOpen,
        onMarkApplied = viewModel::markApplied,
        onNoticeShown = viewModel::noticeShown,
        onBack = onBack
    )
}
