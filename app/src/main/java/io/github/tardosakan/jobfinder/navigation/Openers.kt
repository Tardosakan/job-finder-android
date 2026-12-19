package io.github.tardosakan.jobfinder.navigation

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.DocumentsContract
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.files.PICKER_AUTHORITY

/**
 * Opens an approved CV in the phone's PDF viewer, through the file picker's provider: the
 * copy it makes is deleted when the viewer closes it. No PDF app: noted in [errorLog].
 */
@Composable
fun pdfOpener(errorLog: ErrorLog): (Long) -> Unit {
    val context = LocalContext.current
    return { id ->
        val uri = DocumentsContract.buildDocumentUri(PICKER_AUTHORITY, id.toString())
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/pdf")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            context.startActivity(view)
        } catch (e: ActivityNotFoundException) {
            errorLog.log("No app opens a PDF", e)
        }
    }
}

/** Opens an ad in the browser (Saved's rows, the check screen's "Open ad"). */
@Composable
fun urlOpener(errorLog: ErrorLog): (String) -> Unit {
    val uriHandler = LocalUriHandler.current
    return { url ->
        // Throws when no app can open it: nothing to do but note it.
        try {
            uriHandler.openUri(url)
        } catch (e: IllegalArgumentException) {
            errorLog.log("Couldn't open $url", e)
        }
    }
}
