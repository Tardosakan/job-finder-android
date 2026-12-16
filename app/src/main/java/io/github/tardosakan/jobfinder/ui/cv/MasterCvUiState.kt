package io.github.tardosakan.jobfinder.ui.cv

import io.github.tardosakan.jobfinder.model.CvRequest
import io.github.tardosakan.jobfinder.model.MasterCv

/**
 * What the Master CV screen shows.
 *
 * @property cvs the master CVs, `"hu"` and/or `"en"`; empty before the first upload.
 * @property language the tab shown; `null` with no CV.
 * @property requests what the worker is doing (reading, translating), in its words.
 * @property open the open section's name; `null`: all closed.
 * @property notes why edits stay in one language (a draft waits, the two don't pair).
 * @property problem why loading or a change failed, in plain words; `null` when all is well.
 * @property noServer the app has no usable server address.
 */
data class MasterCvUiState(
    val loading: Boolean = true,
    val cvs: List<MasterCv> = emptyList(),
    val language: String? = null,
    val requests: List<CvRequest> = emptyList(),
    val open: String? = null,
    val notes: List<String> = emptyList(),
    val problem: String? = null,
    val noServer: Boolean = false
) {
    /** The CV on the chosen tab. */
    val shown: MasterCv? get() = cvs.firstOrNull { it.language == language }

    /** A request still running: the screen says so, and loads again soon. */
    val working: Boolean get() = requests.any { it.open }

    /**
     * The requests with a line: "Your CV is read: check it below" goes once nothing is left
     * to check (every CV approved); one still running or failed always shows.
     */
    val shownRequests: List<CvRequest>
        get() = requests.filter { it.status != "done" || cvs.any { cv -> cv.status == "draft" } }
}
