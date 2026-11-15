package io.github.tardosakan.jobfinder.files

import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.FeedRepository
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/** The provider's name in the manifest; URIs to its files start with it. */
const val PICKER_AUTHORITY = "io.github.tardosakan.jobfinder.documents"

private const val ROOT = "cvs"
private const val FOLDER = "approved"
private const val PDF = "application/pdf"

/**
 * The root's flags. SUPPORTS_RECENTS puts our CVs in the picker's "Recent" view; the
 * picker asks only LOCAL_ONLY roots for recent files, so we set that too (the PDF still
 * comes from the Asus when it is opened, as before).
 */
const val ROOT_FLAGS = Root.FLAG_SUPPORTS_RECENTS or Root.FLAG_LOCAL_ONLY

/** Where the picker's file waits while the reading app has it open. */
fun pickerCacheDir(context: Context): File = File(context.cacheDir, "picker")

/** Deletes every copy left in [dir] (a reading app that crashed never closed its file). */
fun wipePickerCache(dir: File) {
    dir.listFiles()?.forEach { it.delete() }
}

/** Where the picker gets its list and its PDFs: the Asus, through the repositories. */
interface PickerSource {
    suspend fun files(): List<PickerFile>

    suspend fun pdf(tailoredId: Long): ByteArray
}

/** The list, or none when the Asus can't be reached: the picker then shows an empty folder. */
suspend fun filesOrNone(source: PickerSource): List<PickerFile> = try {
    source.files()
} catch (_: IOException) {
    emptyList()
} catch (_: HttpException) {
    emptyList()
} catch (_: SerializationException) {
    emptyList()
}

private val DOCUMENT_COLUMNS = arrayOf(
    Document.COLUMN_DOCUMENT_ID,
    Document.COLUMN_MIME_TYPE,
    Document.COLUMN_DISPLAY_NAME,
    Document.COLUMN_SUMMARY,
    Document.COLUMN_FLAGS,
    Document.COLUMN_SIZE,
    Document.COLUMN_LAST_MODIFIED
)

/** [files] as the picker's rows (size and date null only from a server without them). */
fun fileRows(files: List<PickerFile>, projection: Array<out String>?): Cursor {
    val cursor = MatrixCursor(projection ?: DOCUMENT_COLUMNS)
    files.forEach { file ->
        cursor.newRow()
            .add(Document.COLUMN_DOCUMENT_ID, file.tailoredId.toString())
            .add(Document.COLUMN_MIME_TYPE, PDF)
            .add(Document.COLUMN_DISPLAY_NAME, file.name)
            .add(Document.COLUMN_SUMMARY, file.summary)
            .add(Document.COLUMN_FLAGS, 0)
            .add(Document.COLUMN_SIZE, file.size)
            .add(Document.COLUMN_LAST_MODIFIED, file.modified)
    }
    return cursor
}

/**
 * Writes [pdf] to a new file in [dir] (`<id>-<random>.pdf`) and opens it read-only; the
 * file is deleted the moment the reading app closes it, so no CV stays on the phone.
 * Each open gets its own file: Chrome opens a picked file twice at once, and one shared
 * `<id>.pdf` was rewritten (emptied first) by the second open while the first was read.
 *
 * The copy's modification time is set to [modified] (the CV's approval time, the row's
 * `COLUMN_LAST_MODIFIED`): Chrome notes a file's time when it is picked and checks it
 * again when the upload starts. A fresh copy is "changed now" on every open, so Chrome
 * stopped the upload with `ERR_UPLOAD_FILE_CHANGED` (profession.hu, 2026-11-15).
 */
fun openCopy(
    dir: File,
    tailoredId: Long,
    pdf: ByteArray,
    modified: Long? = null
): ParcelFileDescriptor {
    dir.mkdirs()
    val file = File.createTempFile("$tailoredId-", ".pdf", dir)
    file.writeBytes(pdf)
    modified?.let { file.setLastModified(it) }
    return ParcelFileDescriptor.open(
        file,
        ParcelFileDescriptor.MODE_READ_ONLY,
        Handler(Looper.getMainLooper())
    ) {
        file.delete()
    }
}

/**
 * Job Finder in Android's file picker: one folder holding the approved CV of each job
 * waiting to be applied to. The list and each PDF come from the Asus when asked for; a
 * picked PDF is copied to the app's cache only while it is open.
 */
class CvDocumentsProvider : DocumentsProvider() {
    /** Hilt can't build a provider: it asks the app's graph through this. */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Repositories {
        fun feed(): FeedRepository?

        fun cvs(): CvRepository?
    }

    private val source: PickerSource? by lazy {
        val app = requireNotNull(context).applicationContext
        val repositories = EntryPointAccessors.fromApplication(app, Repositories::class.java)
        val feed = repositories.feed()
        val cvs = repositories.cvs()
        if (feed == null || cvs == null) {
            null
        } else {
            object : PickerSource {
                override suspend fun files() = pickerFiles(feed.saved())

                override suspend fun pdf(tailoredId: Long) = cvs.pdf(tailoredId)
            }
        }
    }

    override fun onCreate(): Boolean {
        context?.let { wipePickerCache(pickerCacheDir(it)) }
        return true
    }

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val cursor = MatrixCursor(
            projection ?: arrayOf(
                Root.COLUMN_ROOT_ID,
                Root.COLUMN_DOCUMENT_ID,
                Root.COLUMN_TITLE,
                Root.COLUMN_ICON,
                Root.COLUMN_FLAGS,
                Root.COLUMN_MIME_TYPES
            )
        )
        cursor.newRow()
            .add(Root.COLUMN_ROOT_ID, ROOT)
            .add(Root.COLUMN_DOCUMENT_ID, FOLDER)
            .add(Root.COLUMN_TITLE, requireNotNull(context).getString(R.string.app_name))
            .add(Root.COLUMN_ICON, R.mipmap.ic_launcher)
            .add(Root.COLUMN_FLAGS, ROOT_FLAGS)
            .add(Root.COLUMN_MIME_TYPES, PDF)
        return cursor
    }

    /** The picker's "Recent" view: the newest approved CVs ([recentFiles]). */
    override fun queryRecentDocuments(rootId: String, projection: Array<out String>?): Cursor =
        fileRows(if (rootId == ROOT) recentFiles(list()) else emptyList(), projection)

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        if (documentId == FOLDER) {
            val cursor = MatrixCursor(projection ?: DOCUMENT_COLUMNS)
            cursor.newRow()
                .add(Document.COLUMN_DOCUMENT_ID, FOLDER)
                .add(Document.COLUMN_MIME_TYPE, Document.MIME_TYPE_DIR)
                .add(
                    Document.COLUMN_DISPLAY_NAME,
                    requireNotNull(context).getString(R.string.picker_folder)
                )
                .add(Document.COLUMN_FLAGS, 0)
            return cursor
        }
        return fileRows(list().filter { it.tailoredId.toString() == documentId }, projection)
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val cursor = fileRows(if (parentDocumentId == FOLDER) list() else emptyList(), projection)
        cursor.setNotificationUri(
            requireNotNull(context).contentResolver,
            DocumentsContract.buildChildDocumentsUri(PICKER_AUTHORITY, FOLDER)
        )
        return cursor
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?
    ): ParcelFileDescriptor {
        if (mode != "r") throw UnsupportedOperationException("Job Finder's CVs are read-only")
        val id = documentId.toLongOrNull() ?: throw FileNotFoundException(documentId)
        val source = source ?: throw FileNotFoundException("no server address")
        val pdf = try {
            runBlocking { source.pdf(id) }
        } catch (e: IOException) {
            throw FileNotFoundException("couldn't reach the server: ${e.message}")
        } catch (e: HttpException) {
            throw FileNotFoundException("the server has no such CV (${e.code()})")
        }
        val modified = list().firstOrNull { it.tailoredId == id }?.modified
        return openCopy(pickerCacheDir(requireNotNull(context)), id, pdf, modified)
    }

    // The provider's calls come on binder threads, never the main one: blocking is fine.
    private fun list(): List<PickerFile> = source?.let { runBlocking { filesOrNone(it) } }.orEmpty()
}
