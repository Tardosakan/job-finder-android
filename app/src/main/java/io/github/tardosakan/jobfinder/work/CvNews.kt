package io.github.tardosakan.jobfinder.work

import androidx.navigation3.runtime.NavKey
import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.MasterCvState
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.navigation.CheckCvKey
import io.github.tardosakan.jobfinder.navigation.FeedKey
import io.github.tardosakan.jobfinder.navigation.MasterCvKey
import io.github.tardosakan.jobfinder.navigation.SavedKey

/** A CV change worth a notification. */
sealed interface CvNews {
    /** A tailored CV is ready to check: a tap opens it. */
    data class Ready(val tailoredId: Long, val title: String) : CvNews

    /** A tailored CV failed, or the cost cap refused it: a tap opens Saved. */
    data class Failed(val decisionId: Long, val title: String, val text: String?) : CvNews

    /** The master CV was read (or translated): a tap opens it. */
    data object MasterRead : CvNews

    /** Reading the master CV failed: [text] says why. */
    data class MasterFailed(val text: String) : CvNews
}

// The map remembers each CV's last stage ("t:<decision id>") and each master request's
// last status ("m:<request id>"). FIRST marks that the watcher has looked once: before
// that, every stage is new and nothing is news.
private const val FIRST = "looked"

/**
 * What changed since [seen] (the map the last look returned): a tailored CV that became
 * ready or failed, a master CV request that finished. The second value is what to
 * remember now. The first look says nothing, so installing the app sends no old news.
 */
fun cvNews(
    seen: Map<String, String>,
    saved: List<SavedJob>,
    master: MasterCvState
): Pair<List<CvNews>, Map<String, String>> {
    val first = FIRST !in seen
    val news = mutableListOf<CvNews>()
    val now = mutableMapOf(FIRST to "1")
    for (job in saved) {
        val key = "t:${job.decisionId}"
        val stage = job.cv.stage
        now[key] = stage.name
        if (first || seen[key] == stage.name) continue
        val id = job.cv.tailoredId
        when {
            stage == CvStage.READY && id != null -> news += CvNews.Ready(id, job.title)
            stage == CvStage.FAILED -> news += CvNews.Failed(job.decisionId, job.title, job.cv.text)
        }
    }
    for (request in master.requests) {
        val key = "m:${request.id}"
        now[key] = request.status
        if (first || seen[key] == request.status || request.open) continue
        news +=
            if (request.status ==
                "done"
            ) {
                CvNews.MasterRead
            } else {
                CvNews.MasterFailed(request.message)
            }
    }
    return news to now
}

/** The notification's extra that says which screen a tap opens. */
const val EXTRA_OPEN = "open"
const val EXTRA_TAILORED_ID = "tailored_id"
const val OPEN_CHECK_CV = "check_cv"
const val OPEN_MASTER_CV = "master_cv"
const val OPEN_SAVED = "saved"
const val OPEN_FEED = "feed"

/** The screen a notification's tap opens: from its [open] extra and [tailoredId] (-1: none). */
fun openKey(open: String?, tailoredId: Long): NavKey? = when (open) {
    OPEN_CHECK_CV -> if (tailoredId >= 0) CheckCvKey(tailoredId) else null
    OPEN_MASTER_CV -> MasterCvKey
    OPEN_SAVED -> SavedKey
    OPEN_FEED -> FeedKey
    else -> null
}
