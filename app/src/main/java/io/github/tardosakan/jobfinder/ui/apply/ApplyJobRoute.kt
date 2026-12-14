package io.github.tardosakan.jobfinder.ui.apply

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tardosakan.jobfinder.model.ApplyRoute

/**
 * The Apply screen with its [viewModel]: opens the app the ViewModel asks for (the mail
 * app, the browser) and tells it so, and tells it each time the app is in front again (for
 * "Did you apply?"). Back calls [onBack]; once marked applied, [onDone] (back to Saved).
 * [title] is the job's, from Saved's row.
 */
@Composable
fun ApplyJobRoute(
    viewModel: ApplyViewModel,
    title: String,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(state.launch) {
        val launch = state.launch ?: return@LaunchedEffect
        if (startApply(context, launch)) viewModel.launched() else viewModel.launchFailed()
    }
    // Runs on each ON_RESUME (also the first one, when nothing was opened yet: no question).
    LifecycleResumeEffect(Unit) {
        viewModel.resumed()
        onPauseOrDispose {}
    }
    LaunchedEffect(state.done) {
        if (state.done) onDone()
    }
    // Android 8 and 9 write to Downloads only with the storage permission: asked first.
    // Remembered: the answer comes after the permission dialog, in a later composition.
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val askStorage =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) pending?.invoke()
            pending = null
        }
    val withStorage: (() -> Unit) -> Unit = { action ->
        val legacy = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

        @Suppress("DEPRECATION") // WRITE_EXTERNAL_STORAGE: only asked before Android 10
        val permission = Manifest.permission.WRITE_EXTERNAL_STORAGE
        if (!legacy ||
            ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            action()
        } else {
            pending = action
            askStorage.launch(permission)
        }
    }
    ApplyScreen(
        state = state,
        title = title,
        onBack = onBack,
        onRoute = viewModel::setRoute,
        onApply = {
            if (state.kit?.route == ApplyRoute.QUICK) {
                withStorage(viewModel::apply)
            } else {
                viewModel.apply()
            }
        },
        onDownload = { withStorage(viewModel::downloadCv) },
        onMarkApplied = viewModel::markApplied,
        onNotYet = viewModel::notYet,
        onNoticeShown = viewModel::noticeShown,
        onRetry = viewModel::refresh
    )
}
