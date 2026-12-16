package io.github.tardosakan.jobfinder.ui.filters

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Filters with its [viewModel]: watches the state and hands it to [FiltersScreen], which
 * only draws. Back calls [onBack]. (No Me button: Me is on the Feed, one Back away.)
 */
@Composable
fun FiltersRoute(viewModel: FiltersViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    FiltersScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onBack = onBack,
        onAddChip = viewModel::addChip,
        onRemoveChip = viewModel::removeChip,
        onRemoteOk = viewModel::setRemoteOk,
        onHideStudents = viewModel::setHideStudents,
        onLevel = viewModel::pickLevel,
        onMaxYears = viewModel::setMaxYears,
        onLooksRight = viewModel::confirm
    )
}
