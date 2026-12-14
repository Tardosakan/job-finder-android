package io.github.tardosakan.jobfinder.ui.apply

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

/** Gmail's package: the mail app Apply prefers (the plan's choice). */
const val GMAIL = "com.google.android.gm"

/**
 * The mail app's new message for [launch]: the address, the subject, the text and the CV
 * attached ([Intent.EXTRA_STREAM], `application/pdf`). The read grant lets the mail app
 * open the CV's `content://` address (only that file, only for this message); the ClipData
 * carries the grant, as Android does for a share.
 */
fun emailIntent(launch: ApplyLaunch.Email): Intent {
    val attachment: Uri = launch.attachment.toUri()
    // setClipData returns nothing, so the intent is built in apply.
    return Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_EMAIL, arrayOf(launch.to))
        putExtra(Intent.EXTRA_SUBJECT, launch.subject)
        putExtra(Intent.EXTRA_TEXT, launch.body)
        putExtra(Intent.EXTRA_STREAM, attachment)
        clipData = ClipData.newRawUri(launch.subject, attachment)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

/** The apply page in the browser (Custom Tabs would be a new dependency: the plain one). */
fun browserIntent(launch: ApplyLaunch.Browser): Intent =
    Intent(Intent.ACTION_VIEW, launch.url.toUri()).addCategory(Intent.CATEGORY_BROWSABLE)

/**
 * Opens [launch]'s app from [context]; `false` when no app on the phone opens it. Email
 * tries Gmail first and otherwise lets the person pick a mail app (a chooser: some phones
 * have no Gmail).
 */
fun startApply(context: Context, launch: ApplyLaunch): Boolean = when (launch) {
    is ApplyLaunch.Email -> {
        val send = emailIntent(launch)
        tryStart(context, Intent(send).setPackage(GMAIL)) ||
            tryStart(context, Intent.createChooser(send, null))
    }

    is ApplyLaunch.Browser -> tryStart(context, browserIntent(launch))
}

private fun tryStart(context: Context, intent: Intent): Boolean = try {
    context.startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}
