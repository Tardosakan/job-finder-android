package io.github.tardosakan.jobfinder.ui.feed

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The Feed with its [viewModel]: watches the state (only while the app is visible) and
 * hands it to [FeedScreen], which only draws. Pulling down asks the ViewModel to refresh;
 * a tapped card's or row's id goes to [onJobClick]; the stack's buttons and the snackbar's
 * Undo go to the ViewModel. Cards or List is kept here: it is the screen's own choice, not
 * the ViewModel's data.
 */
@Composable
fun FeedRoute(
    viewModel: FeedViewModel,
    header: String,
    contentPadding: PaddingValues,
    onJobClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // rememberSaveable: kept when the phone turns (a plain remember would start over).
    var view by rememberSaveable { mutableStateOf(FeedView.CARDS) }
    FeedScreen(
        state = state,
        header = header,
        view = view,
        onView = { view = it },
        onRefresh = viewModel::refresh,
        onJobClick = onJobClick,
        onDecide = viewModel::decide,
        onUndo = viewModel::undo,
        onNoticeShown = viewModel::noticeShown,
        contentPadding = contentPadding
    )
}
