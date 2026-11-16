package io.github.tardosakan.jobfinder.ui.feed

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tardosakan.jobfinder.ui.status.StatusViewModel

/**
 * The Feed with its [viewModel]: watches the state (only while the app is visible) and
 * hands it to [FeedScreen], which only draws. Pulling down asks the ViewModel to refresh;
 * a tapped card's or row's id goes to [onJobClick]; the stack's buttons and the snackbar's
 * Undo go to the ViewModel; the top bar's Saved button calls [onSaved], Me [onMe];
 * the empty Feed's Check filters calls [onFilters]. The run status comes from [statusViewModel], which a pull refreshes too. Cards or List, and List's sort, are kept here: they are the
 * screen's own choices, not the ViewModel's data (which loads in the sort it is given).
 */
@Composable
fun FeedRoute(
    viewModel: FeedViewModel,
    statusViewModel: StatusViewModel,
    onJobClick: (Long) -> Unit,
    onSaved: () -> Unit,
    onFilters: () -> Unit,
    onMe: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val status by statusViewModel.status.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    // rememberSaveable: kept when the phone turns (a plain remember would start over).
    var view by rememberSaveable { mutableStateOf(FeedView.CARDS) }
    var sort by rememberSaveable { mutableStateOf(FeedSort.SCORE) }
    // The Cards keep the server's order; List shows its chosen sort.
    LaunchedEffect(view, sort) {
        viewModel.setSort(if (view == FeedView.LIST) sort else FeedSort.SCORE)
    }
    FeedScreen(
        state = state,
        view = view,
        onView = { view = it },
        onRefresh = {
            viewModel.refresh()
            statusViewModel.refresh()
        },
        onJobClick = onJobClick,
        onDecide = viewModel::decide,
        onUndo = viewModel::undo,
        onNoticeShown = viewModel::noticeShown,
        onSaved = onSaved,
        status = status,
        onFilters = onFilters,
        onMe = onMe,
        canUndo = canUndo,
        sort = sort,
        onSort = { sort = it }
    )
}
