package io.github.tardosakan.jobfinder.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The job's detail with its [viewModel]: watches the state (only while the app is visible)
 * and hands it to [JobDetailScreen], which only draws. [onBack] leaves the screen.
 */
@Composable
fun JobDetailRoute(viewModel: JobDetailViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    JobDetailScreen(state = state, onBack = onBack, onRetry = viewModel::retry)
}
