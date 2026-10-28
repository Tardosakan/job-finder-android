package io.github.tardosakan.jobfinder.ui.cv

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.geometry.Rect
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** Decoding and encoding the photo, on made-up pictures (Robolectric's real graphics). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PhotoBytesTest {
    private fun jpeg(width: Int, height: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.GRAY)
        return ByteArrayOutputStream().also {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)
        }.toByteArray()
    }

    @Test
    fun rotatesByExif() {
        // A phone photo taken sideways: stored 40 × 20, tagged "turn 90°".
        val file = File.createTempFile("sideways", ".jpg")
        try {
            file.writeBytes(jpeg(40, 20))
            ExifInterface(file).apply {
                setAttribute(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_ROTATE_90.toString()
                )
                saveAttributes()
            }

            val upright = uprightBitmap(file.readBytes())

            assertEquals(20, upright.width)
            assertEquals(40, upright.height)
        } finally {
            file.delete()
        }
    }

    @Test
    fun bigPhotosAreShrunk() {
        val big = uprightBitmap(jpeg(4096, 1024))
        assertTrue(big.width <= MAX_DECODED && big.height <= MAX_DECODED)
    }

    @Test
    fun staysUnderLimit() {
        // Noise compresses worst: the hardest case for the 1 MB limit.
        val random = Random(1)
        val pixels = IntArray(3000 * 3000) { random.nextInt() or (0xFF shl 24) }
        val noisy = Bitmap.createBitmap(pixels, 3000, 3000, Bitmap.Config.ARGB_8888)

        val bytes = encodePhoto(noisy, Rect(0f, 0f, 3000f, 3000f))

        assertTrue(bytes.size <= MAX_PHOTO_BYTES)
        assertEquals(0xFF.toByte(), bytes[0])
        assertEquals(0xD8.toByte(), bytes[1])
    }

    @Test
    fun encodesASquareOfTheRect() {
        val photo = Bitmap.createBitmap(1000, 600, Bitmap.Config.ARGB_8888)

        val bytes = encodePhoto(photo, Rect(100f, 0f, 700f, 600f))
        val out = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

        assertEquals(600, out.width) // smaller than 800: kept at its size
        assertEquals(600, out.height)
    }

    /** A 40 × 20 JPEG with its left quarter red, tagged with EXIF [orientation]. */
    private fun quarterRed(orientation: Int): ByteArray {
        val stored = Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888)
        stored.eraseColor(Color.BLUE)
        for (x in 0 until 10) for (y in 0 until 20) stored.setPixel(x, y, Color.RED)
        val file = File.createTempFile("selfie", ".jpg")
        try {
            file.writeBytes(
                ByteArrayOutputStream().also {
                    stored.compress(Bitmap.CompressFormat.JPEG, 100, it)
                }.toByteArray()
            )
            ExifInterface(file).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
                saveAttributes()
            }
            return file.readBytes()
        } finally {
            file.delete()
        }
    }

    @Test
    fun mirroredSelfieIsNotUpsideDown() {
        // "Transpose" (orientation 5, some front cameras): shown 20 × 40, the top quarter red.
        val upright = uprightBitmap(quarterRed(ExifInterface.ORIENTATION_TRANSPOSE))

        assertEquals(20, upright.width)
        assertTrue(Color.red(upright.getPixel(10, 3)) > 200)
        assertTrue(Color.red(upright.getPixel(10, 36)) < 60)
    }

    @Test
    fun transverseSelfieIsTheOtherWay() {
        // "Transverse" (orientation 7): shown 20 × 40, the bottom quarter red.
        val upright = uprightBitmap(quarterRed(ExifInterface.ORIENTATION_TRANSVERSE))

        assertEquals(20, upright.width)
        assertTrue(Color.red(upright.getPixel(10, 36)) > 200)
        assertTrue(Color.red(upright.getPixel(10, 3)) < 60)
    }
}
