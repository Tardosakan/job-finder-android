package io.github.tardosakan.jobfinder.ui.cv

import io.github.tardosakan.jobfinder.model.CvField
import io.github.tardosakan.jobfinder.model.CvRequest
import io.github.tardosakan.jobfinder.model.MasterCv

/**
 * What the Master CV screen shows.
 *
 * @property cvs the master CVs, `"hu"` and/or `"en"`; empty before the first upload.
 * @property language the tab shown; `null` with no CV.
 * @property requests what the worker is doing (reading, translating), in its words.
 * @property open the open section's name; `null`: all closed.
 * @property editing the field in the editor; [editError] the server's last refusal of it.
 * @property problem why loading or a change failed, in plain words; `null` when all is well.
 * @property noServer the app has no usable server address.
 */
data class MasterCvUiState(
    val loading: Boolean = true,
    val cvs: List<MasterCv> = emptyList(),
    val language: String? = null,
    val requests: List<CvRequest> = emptyList(),
    val open: String? = null,
    val editing: CvField? = null,
    val editError: String? = null,
    val saving: Boolean = false,
    val problem: String? = null,
    val noServer: Boolean = false
) {
    /** The CV on the chosen tab. */
    val shown: MasterCv? get() = cvs.firstOrNull { it.language == language }

    /** A request still running: the screen says so, and loads again soon. */
    val working: Boolean get() = requests.any { it.open }
}
