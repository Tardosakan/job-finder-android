package io.github.tardosakan.jobfinder.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tardosakan.jobfinder.model.Swipe

/**
 * The job's detail with its [viewModel]: watches the state (only while the app is visible)
 * and hands it to [JobDetailScreen], which only draws. [onBack] leaves the screen;
 * [onDecide] gets "Interested" or "Not for me", offered only when [canDecide]; [onViewCv]
 * gets the id of the CV sent for an applied job.
 */
@Composable
fun JobDetailRoute(
    viewModel: JobDetailViewModel,
    canDecide: Boolean,
    onBack: () -> Unit,
    onDecide: (Swipe) -> Unit,
    onViewCv: (Long) -> Unit,
    known: KnownTitle? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    JobDetailScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onDecide = onDecide,
        onViewCv = onViewCv,
        canDecide = canDecide,
        known = known
    )
}
