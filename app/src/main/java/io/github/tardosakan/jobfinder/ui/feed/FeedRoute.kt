package io.github.tardosakan.jobfinder.ui.feed

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The Feed with its [viewModel]: watches the state (only while the app is visible) and
 * hands it to [FeedScreen], which only draws. Pulling down asks the ViewModel to refresh;
 * a tapped row's id goes to [onJobClick]; the snackbar's Undo goes to the ViewModel.
 */
@Composable
fun FeedRoute(
    viewModel: FeedViewModel,
    header: String,
    contentPadding: PaddingValues,
    onJobClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    FeedScreen(
        state = state,
        header = header,
        onRefresh = viewModel::refresh,
        onJobClick = onJobClick,
        onUndo = viewModel::undo,
        onNoticeShown = viewModel::noticeShown,
        contentPadding = contentPadding
    )
}
