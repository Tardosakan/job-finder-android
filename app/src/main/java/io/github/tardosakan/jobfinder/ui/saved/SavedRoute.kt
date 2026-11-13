package io.github.tardosakan.jobfinder.ui.saved

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.ui.status.StatusViewModel

/**
 * Saved with its [viewModel]: watches the state (only while the app is visible) and hands
 * it to [SavedScreen], which only draws. A tapped row's job goes to [onOpen]; the top
 * bar's Back arrow calls [onBack], its Me button [onMe]; a CV's "Check CV" or "View CV"
 * gives its id to [onCheckCv]. The run status comes from
 * [statusViewModel]: asked again when Saved opens and on a pull.
 */
@Composable
fun SavedRoute(
    viewModel: SavedViewModel,
    statusViewModel: StatusViewModel,
    onBack: () -> Unit,
    onOpen: (SavedJob) -> Unit,
    onCheckCv: (Long) -> Unit,
    onMe: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val status by statusViewModel.status.collectAsStateWithLifecycle()
    // Once per visit (the key never changes), as Saved's own list loads once per visit.
    LaunchedEffect(Unit) { statusViewModel.refresh() }
    SavedScreen(
        state = state,
        onRefresh = {
            viewModel.refresh()
            statusViewModel.refresh()
        },
        onOpen = onOpen,
        onMarkApplied = viewModel::markApplied,
        onMakeCv = viewModel::makeCv,
        onCheckCv = onCheckCv,
        onNoticeShown = viewModel::noticeShown,
        onBack = onBack,
        status = status,
        onMe = onMe,
        onReadAgain = viewModel::readAgain,
        onEditHeading = viewModel::editHeading,
        onRemove = viewModel::remove
    )
}
