package io.github.tardosakan.jobfinder.ui.cv

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.ui.TopBar

/** How far the pinch may zoom in. */
private const val MAX_ZOOM = 5f

/**
 * The CV photo for one [state]: the photo in a circle (or an empty one), "Choose photo"
 * ([onChoose]) and "Remove" ([onRemove], only with a photo). While [cropping] holds a
 * picked picture, the crop view shows instead: drag and pinch it inside the round frame,
 * then "Use photo" gives the part inside to [onUse] (in the picture's pixels), "Cancel"
 * calls [onCancelCrop].
 */
@Composable
fun PhotoScreen(
    state: PhotoUiState,
    cropping: Bitmap?,
    onBack: () -> Unit,
    onChoose: () -> Unit,
    onRemove: () -> Unit,
    onUse: (Rect) -> Unit,
    onCancelCrop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(R.string.me_photo), onBack = onBack) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (cropping != null) {
                CropView(cropping, onUse, onCancelCrop)
                return@Column
            }
            Text(
                stringResource(R.string.me_photo_sub),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            CurrentPhoto(state)
            state.problem?.let {
                Text(
                    it.ifEmpty {
                        stringResource(R.string.cv_unreachable)
                    },
                    color = MaterialTheme.colorScheme.error
                )
            }
            Button(
                onClick = onChoose,
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.photo_choose))
            }
            if (state.photo != null) {
                OutlinedButton(
                    onClick = onRemove,
                    enabled = !state.saving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.photo_remove))
                }
            }
        }
    }
}

/** The stored photo in a 160 dp circle; an empty circle without one; a spinner meanwhile. */
@Composable
private fun CurrentPhoto(state: PhotoUiState) {
    val image = remember(state.photo) {
        state.photo?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    Box(
        Modifier.size(
            160.dp
        ).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        when {
            state.loading || state.saving -> CircularProgressIndicator()

            image != null -> Image(
                image,
                contentDescription = stringResource(R.string.photo_current),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * The crop step: [bitmap] covers a square frame; a drag moves it, a pinch zooms it (never
 * so far that the frame shows past its edge). Outside the round frame is dimmed.
 */
@Composable
private fun CropView(bitmap: Bitmap, onUse: (Rect) -> Unit, onCancel: () -> Unit) {
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    var frame by remember { mutableFloatStateOf(1f) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val gestures = rememberTransformableState { _, zoom, pan, _ ->
        scale = (scale * zoom).coerceIn(1f, MAX_ZOOM)
        offset = clampOffset(bitmap.width, bitmap.height, frame, scale, offset + pan)
    }
    Text(
        stringResource(R.string.photo_crop_hint),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(androidx.compose.ui.graphics.RectangleShape)
            .onSizeChanged { frame = it.width.toFloat() }
            .transformable(gestures)
    ) {
        Image(
            image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
        )
        // The dim outside the circle: drawn on its own layer, the circle cut out of it.
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                compositingStrategy =
                    CompositingStrategy.Offscreen
            }
        ) {
            drawRect(Color.Black.copy(alpha = 0.55f))
            drawCircle(
                Color.Transparent,
                radius = size.minDimension / 2,
                blendMode = BlendMode.Clear
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onCancel) { Text(stringResource(R.string.cv_cancel)) }
        Button(onClick = { onUse(cropRect(bitmap.width, bitmap.height, frame, scale, offset)) }) {
            Text(stringResource(R.string.photo_use))
        }
    }
}
