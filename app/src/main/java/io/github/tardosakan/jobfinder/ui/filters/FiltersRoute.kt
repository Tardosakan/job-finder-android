package io.github.tardosakan.jobfinder.ui.filters

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tardosakan.jobfinder.ui.status.StatusViewModel

/**
 * Filters with its [viewModel]: watches the state and hands it to [FiltersScreen], which
 * only draws. The Me button's dot comes from [statusViewModel]; Back calls [onBack], Me [onMe].
 */
@Composable
fun FiltersRoute(
    viewModel: FiltersViewModel,
    statusViewModel: StatusViewModel,
    onBack: () -> Unit,
    onMe: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val status by statusViewModel.status.collectAsStateWithLifecycle()
    FiltersScreen(
        state = state,
        run = status?.run,
        onRefresh = viewModel::refresh,
        onBack = onBack,
        onMe = onMe,
        onAddChip = viewModel::addChip,
        onRemoveChip = viewModel::removeChip,
        onRemoteOk = viewModel::setRemoteOk,
        onLevel = viewModel::pickLevel,
        onMaxYears = viewModel::setMaxYears,
        onLooksRight = viewModel::confirm
    )
}
