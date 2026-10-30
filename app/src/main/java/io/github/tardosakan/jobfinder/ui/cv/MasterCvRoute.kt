package io.github.tardosakan.jobfinder.ui.cv

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The Master CV with its [viewModel]. "Upload a new CV" opens Android's file picker for a
 * PDF; its bytes go to the server and nowhere else. Edit and Add open an item's page:
 * [onEditItem] gets the CV's id, the section and the item's path ("" for a new item, or for
 * contact and summary, which are one record each).
 */
@Composable
fun MasterCvRoute(
    viewModel: MasterCvViewModel,
    onBack: () -> Unit,
    onEditItem: (cvId: Long, section: String, path: String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val resolver = LocalContext.current.contentResolver
    val pick =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "cv.pdf"
            val bytes =
                resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@rememberLauncherForActivityResult
            viewModel.upload(name, bytes)
        }
    MasterCvScreen(
        state = state,
        onBack = onBack,
        onLanguage = viewModel::selectLanguage,
        onToggle = viewModel::toggle,
        onEditItem = { section, path -> state.shown?.let { onEditItem(it.id, section, path) } },
        onAdd = { section -> state.shown?.let { onEditItem(it.id, section, "") } },
        onApprove = viewModel::approve,
        onUpload = { pick.launch(arrayOf("application/pdf")) },
        onRetry = viewModel::refresh,
        onRetryMirror = viewModel::retryMirror
    )
}
