package io.github.tardosakan.jobfinder.ui.apply

import io.github.tardosakan.jobfinder.model.ApplyKit
import io.github.tardosakan.jobfinder.ui.feed.Problem

/**
 * What the Apply screen shows.
 *
 * @property kit the job's kit; `null` until it has loaded (or when it can't).
 * @property problem why there is no kit; `null` while it loads or once it is here.
 * @property busy a route change, a PDF fetch or a mark is running: the buttons wait.
 * @property launch an outside app to open now; the screen opens it once and says so.
 * @property askApplied back from that app: "Did you apply?" shows.
 * @property notice what the snackbar says once; the screen reports it shown, then it goes.
 * @property done marked applied: the screen goes back to Saved.
 */
data class ApplyUiState(
    val kit: ApplyKit? = null,
    val problem: Problem? = null,
    val busy: Boolean = false,
    val launch: ApplyLaunch? = null,
    val askApplied: Boolean = false,
    val notice: ApplyNotice? = null,
    val done: Boolean = false
)

/** An outside app Apply opens: the mail app with the CV attached, or the browser. */
sealed interface ApplyLaunch {
    /** [attachment] is the CV's `content://` address as text (see `ApplyFiles.forMail`). */
    data class Email(
        val to: String,
        val subject: String,
        val body: String,
        val attachment: String
    ) : ApplyLaunch

    data class Browser(val url: String) : ApplyLaunch
}

/** What happened, for the snackbar. */
enum class ApplyNotice {
    /** The CV is in Downloads (Download CV). */
    Downloaded,

    /** The PDF couldn't be fetched or written: nothing was opened. */
    CvFailed,

    /** The route change didn't reach the server; the old route stays. */
    RouteFailed,

    /** Mark applied failed (no network, a server error). */
    MarkFailed,

    /** No app on the phone opens it (no mail app, no browser). */
    NoApp
}
