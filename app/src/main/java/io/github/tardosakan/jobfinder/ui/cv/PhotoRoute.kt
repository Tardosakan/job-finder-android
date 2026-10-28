package io.github.tardosakan.jobfinder.ui.cv

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The Photo screen with its [viewModel]. "Choose photo" opens Android's photo picker; the
 * picked picture is decoded upright and held here (in memory only) while it is cropped;
 * "Use photo" encodes the square and sends it, then drops the picture.
 */
@Composable
fun PhotoRoute(viewModel: PhotoViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val resolver = LocalContext.current.contentResolver
    var cropping by remember { mutableStateOf<Bitmap?>(null) }
    var unreadable by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        cropping = runCatching {
            resolver.openInputStream(uri)?.use { it.readBytes() }?.let(::uprightBitmap)
        }.getOrNull()
        unreadable = cropping == null
    }
    PhotoScreen(
        state = if (unreadable) state.copy(problem = UNREADABLE) else state,
        cropping = cropping,
        onBack = onBack,
        onChoose = {
            unreadable = false
            pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemove = viewModel::remove,
        onUse = { rect ->
            cropping?.let { viewModel.save(encodePhoto(it, rect)) }
            cropping = null
        },
        onCancelCrop = { cropping = null }
    )
}

/** Shown when the picked file can't be decoded (the web's `photo.error.unreadable`). */
private const val UNREADABLE = "This picture can't be opened. Try another one."
