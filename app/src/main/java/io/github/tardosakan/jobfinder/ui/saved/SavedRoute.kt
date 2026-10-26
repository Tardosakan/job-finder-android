package io.github.tardosakan.jobfinder.ui.saved

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Saved with its [viewModel]: watches the state (only while the app is visible) and hands
 * it to [SavedScreen], which only draws. A tapped row's ad address goes to [onOpen].
 */
@Composable
fun SavedRoute(viewModel: SavedViewModel, contentPadding: PaddingValues, onOpen: (String) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SavedScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onOpen = onOpen,
        onMarkApplied = viewModel::markApplied,
        onNoticeShown = viewModel::noticeShown,
        contentPadding = contentPadding
    )
}
