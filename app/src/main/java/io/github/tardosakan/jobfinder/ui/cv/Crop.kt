package io.github.tardosakan.jobfinder.ui.cv

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The server's limit for a photo (`cv/photo.py`). */
const val MAX_PHOTO_BYTES = 1_000_000

/** The photo's side on the CV, in pixels: enough for a print, small to send. */
const val PHOTO_SIZE = 800

/** A picked picture is decoded to at most this many pixels on its long side. */
const val MAX_DECODED = 2048

// The crop view draws the picture to cover a square frame of `frame` pixels ("cover":
// the short side fills it), times the pinch's `scale`, moved by the drag's `offset`.

/**
 * How far the picture may move: the frame never shows anything outside it. [offset] is
 * the drag in frame pixels; a [scale] under 1 counts as 1.
 */
fun clampOffset(imageW: Int, imageH: Int, frame: Float, scale: Float, offset: Offset): Offset {
    val k = max(scale, 1f)
    val short = min(imageW, imageH).toFloat()
    val maxX = (k * imageW * frame / short - frame) / 2
    val maxY = (k * imageH * frame / short - frame) / 2
    return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
}

/** The part of the picture (in its own pixels) inside the frame: always a square. */
fun cropRect(imageW: Int, imageH: Int, frame: Float, scale: Float, offset: Offset): Rect {
    val k = max(scale, 1f)
    val side = min(imageW, imageH) / k
    val moved = clampOffset(imageW, imageH, frame, k, offset)
    // A drag right shows more of the left: the centre moves the other way.
    val centreX = imageW / 2f - moved.x * side / frame
    val centreY = imageH / 2f - moved.y * side / frame
    return Rect(centreX - side / 2, centreY - side / 2, centreX + side / 2, centreY + side / 2)
}

/**
 * [rect] of [bitmap] as a square JPEG of [PHOTO_SIZE] pixels (or less, when the rect is
 * smaller), its quality stepped down until it fits [MAX_PHOTO_BYTES].
 */
fun encodePhoto(bitmap: Bitmap, rect: Rect): ByteArray {
    val left = rect.left.roundToInt().coerceIn(0, bitmap.width - 1)
    val top = rect.top.roundToInt().coerceIn(0, bitmap.height - 1)
    val side = rect.width.roundToInt().coerceAtMost(min(bitmap.width - left, bitmap.height - top))
    val square = Bitmap.createBitmap(bitmap, left, top, side, side)
    val out = min(side, PHOTO_SIZE)
    val sized = if (out == side) square else square.scale(out, out)
    var quality = 90
    while (true) {
        val bytes = ByteArrayOutputStream().also {
            sized.compress(Bitmap.CompressFormat.JPEG, quality, it)
        }
            .toByteArray()
        if (bytes.size <= MAX_PHOTO_BYTES || quality <= 30) return bytes
        quality -= 10
    }
}

/**
 * A picked picture, decoded at most [MAX_DECODED] pixels on its long side and turned the
 * way the camera's EXIF tag says (a phone photo is often stored sideways).
 */
fun uprightBitmap(bytes: ByteArray): Bitmap {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_DECODED) sample *= 2
    val decoded =
        BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            BitmapFactory.Options().apply {
                inSampleSize =
                    sample
            }
        )
            ?: throw IllegalArgumentException("not a picture")
    val exif = ExifInterface(ByteArrayInputStream(bytes))
    val degrees = exif.rotationDegrees
    if (degrees == 0 && !exif.isFlipped) return decoded
    val matrix = Matrix().apply {
        if (exif.isFlipped) postScale(-1f, 1f)
        postRotate(degrees.toFloat())
    }
    return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
}
