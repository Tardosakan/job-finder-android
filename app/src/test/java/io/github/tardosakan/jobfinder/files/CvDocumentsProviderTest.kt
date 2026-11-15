package io.github.tardosakan.jobfinder.files

import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** The documents provider's parts: its rows, the short-lived copy, the clean-up. */
@RunWith(AndroidJUnit4::class)
class CvDocumentsProviderTest {
    private val files =
        listOf(
            PickerFile(
                11,
                "Junior SOC Analyst - Minta Kft.pdf",
                "Junior SOC Analyst",
                2345,
                1_761_642_000_000
            )
        )

    private fun tempDir(): File = Files.createTempDirectory("picker").toFile()

    @Test
    fun listsPickerFiles() {
        val cursor = fileRows(files, null)

        assertEquals(1, cursor.count)
        cursor.moveToFirst()
        assertEquals(
            "11",
            cursor.getString(cursor.getColumnIndexOrThrow(Document.COLUMN_DOCUMENT_ID))
        )
        assertEquals(
            "application/pdf",
            cursor.getString(cursor.getColumnIndexOrThrow(Document.COLUMN_MIME_TYPE))
        )
        assertEquals(
            files[0].name,
            cursor.getString(cursor.getColumnIndexOrThrow(Document.COLUMN_DISPLAY_NAME))
        )
        assertEquals(
            "Junior SOC Analyst",
            cursor.getString(cursor.getColumnIndexOrThrow(Document.COLUMN_SUMMARY))
        )
        assertEquals(2345L, cursor.getLong(cursor.getColumnIndexOrThrow(Document.COLUMN_SIZE)))
        assertEquals(
            1_761_642_000_000L,
            cursor.getLong(cursor.getColumnIndexOrThrow(Document.COLUMN_LAST_MODIFIED))
        )
    }

    @Test
    fun unknownSizeAndDateStayNull() {
        val cursor = fileRows(listOf(files[0].copy(size = null, modified = null)), null)

        cursor.moveToFirst()
        assertTrue(cursor.isNull(cursor.getColumnIndexOrThrow(Document.COLUMN_SIZE)))
        assertTrue(cursor.isNull(cursor.getColumnIndexOrThrow(Document.COLUMN_LAST_MODIFIED)))
    }

    @Test
    fun deletesFileOnClose() {
        val dir = tempDir()

        val descriptor = openCopy(dir, 11, "%PDF-1.4 made up".toByteArray())
        val copy = dir.listFiles()!!.single()
        assertTrue(copy.name.startsWith("11-") && copy.name.endsWith(".pdf"))

        descriptor.close()
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(copy.exists())
    }

    @Test
    fun copyKeepsTheApprovalTime() {
        val dir = tempDir()
        val pdf = "%PDF-1.4 made up".toByteArray()

        openCopy(dir, 11, pdf, modified = 1_761_642_000_000)
        openCopy(dir, 11, pdf, modified = 1_761_642_000_000)

        // Every open looks the same to the reading app, so Chrome sees no "changed" file.
        val times = dir.listFiles()!!.map { it.lastModified() }
        assertEquals(listOf(1_761_642_000_000L, 1_761_642_000_000L), times)
    }

    @Test
    fun twoOpensAtOnceGetTheirOwnCopies() {
        val dir = tempDir()
        val pdf = "%PDF-1.4 made up".toByteArray()

        val first = openCopy(dir, 11, pdf)
        val second = openCopy(dir, 11, pdf)
        assertEquals(2, dir.listFiles()!!.size)

        second.close()
        shadowOf(Looper.getMainLooper()).idle()

        // The first reader still gets the whole PDF, untouched by the second open.
        val read = ParcelFileDescriptor.AutoCloseInputStream(first).use { it.readBytes() }
        assertArrayEquals(pdf, read)
    }

    @Test
    fun rootOffersRecentFiles() {
        // The picker's "Recent" view asks only roots with both flags.
        assertTrue(ROOT_FLAGS and Root.FLAG_SUPPORTS_RECENTS != 0)
        assertTrue(ROOT_FLAGS and Root.FLAG_LOCAL_ONLY != 0)
    }

    @Test
    fun wipesLeftoversOnCreate() {
        val dir = tempDir()
        File(dir, "7.pdf").writeText("left over")

        wipePickerCache(dir)

        assertEquals(0, dir.listFiles()?.size ?: 0)
    }

    @Test
    fun emptyWhenServerDown() = runTest {
        val down = object : PickerSource {
            override suspend fun files(): List<PickerFile> = throw IOException("no route")
            override suspend fun pdf(tailoredId: Long): ByteArray = throw IOException("no route")
        }

        assertEquals(emptyList<PickerFile>(), filesOrNone(down))
    }
}
