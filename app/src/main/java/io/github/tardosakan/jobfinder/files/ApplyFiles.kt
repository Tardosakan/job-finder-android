package io.github.tardosakan.jobfinder.files

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The FileProvider's name in the manifest: the mail app reads the attached CV through it. */
const val APPLY_AUTHORITY = "io.github.tardosakan.jobfinder.apply"

/** Where Apply's CV for the mail app waits (`res/xml/apply_paths.xml` shares only this). */
fun applyCacheDir(context: Context): File = File(context.cacheDir, "apply")

/**
 * [name] as a file name that is safe on the phone: no folder separators or characters
 * Android's storage refuses, never blank, and always ending in ".pdf".
 */
fun safePdfName(name: String): String {
    val clean = name.replace(Regex("""[\\/:*?"<>|\x00-\x1F]"""), "_").trim().trim('.')
    val base = clean.ifBlank { "CV" }
    return if (base.endsWith(".pdf", ignoreCase = true)) base else "$base.pdf"
}

/**
 * Where Apply puts a CV's PDF: a copy the mail app may read ([forMail]), and a copy in the
 * phone's Downloads ([toDownloads]), where a site's file picker shows it first in "Recent".
 * An interface, so the ViewModel's tests need no phone.
 */
interface ApplyFiles {
    /**
     * Writes [pdf] as [name] for a mail app to attach; returns its `content://` address as
     * text. The copy before it goes (one CV waits at a time): the mail app reads the file
     * while its draft is open, so the copy stays until the next one.
     *
     * @throws IOException when it can't be written.
     */
    suspend fun forMail(name: String, pdf: ByteArray): String

    /**
     * Saves [pdf] in Downloads as [name], replacing this app's earlier file of that name.
     * Before Android 10 it needs the storage permission, which the screen asks for first.
     *
     * @throws IOException when it can't be written.
     */
    suspend fun toDownloads(name: String, pdf: ByteArray)
}

/** The real [ApplyFiles]: the app's cache with a FileProvider, and MediaStore's Downloads. */
class AndroidApplyFiles @Inject constructor(@ApplicationContext private val context: Context) :
    ApplyFiles {
    override suspend fun forMail(name: String, pdf: ByteArray): String =
        withContext(Dispatchers.IO) {
            val dir = applyCacheDir(context)
            dir.listFiles()?.forEach { it.delete() }
            dir.mkdirs()
            val file = File(dir, safePdfName(name))
            file.writeBytes(pdf)
            FileProvider.getUriForFile(context, APPLY_AUTHORITY, file).toString()
        }

    override suspend fun toDownloads(name: String, pdf: ByteArray) = withContext(Dispatchers.IO) {
        val file = safePdfName(name)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            toMediaStore(file, pdf)
        } else {
            toDownloadsFolder(file, pdf)
        }
    }

    /**
     * Android 10 and later: through MediaStore, no permission needed. The app's earlier file
     * of the same name is deleted first, or Android would add "name (1).pdf". IS_PENDING
     * hides the file until all of it is written.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun toMediaStore(name: String, pdf: ByteArray) {
        val resolver = context.contentResolver
        val downloads = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        resolver.delete(downloads, "${MediaStore.Downloads.DISPLAY_NAME} = ?", arrayOf(name))
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(downloads, values) ?: throw IOException("No Downloads entry")
        try {
            resolver.openOutputStream(uri)?.use { it.write(pdf) }
                ?: throw IOException("Can't write to Downloads")
        } catch (e: IOException) {
            resolver.delete(uri, null, null)
            throw e
        }
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    }

    /** Android 8 and 9: a plain file in Downloads, then the media scanner lists it. */
    @Suppress("DEPRECATION") // the only way before Android 10
    private fun toDownloadsFolder(name: String, pdf: ByteArray) {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        dir.mkdirs()
        val file = File(dir, name)
        file.writeBytes(pdf)
        MediaScannerConnection.scanFile(
            context,
            arrayOf(file.path),
            arrayOf("application/pdf"),
            null
        )
    }
}
