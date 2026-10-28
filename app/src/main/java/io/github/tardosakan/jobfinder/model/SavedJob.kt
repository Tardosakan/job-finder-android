package io.github.tardosakan.jobfinder.model

/** Where a saved job stands; only [OPEN] offers "Mark applied". */
enum class Stage { OPEN, CLOSED, APPLIED }

/**
 * One job marked Interested, as the web app's Saved tab shows it.
 *
 * @property decisionId the decision's id on the server: Mark applied sends it.
 * @property postingId the posting's id (the same as [Job.id]).
 * @property meta the server's "company · Saved 21 Oct" line.
 * @property score the score the job had when it was swiped, not today's.
 * @property applied the server's "Applied 21 Oct" text; `null` until applied.
 * @property url the ad on its own site.
 * @property cv where its tailored CV stands.
 */
data class SavedJob(
    val decisionId: Long,
    val postingId: Long,
    val title: String,
    val meta: String,
    val score: Int,
    val stage: Stage,
    val applied: String?,
    val url: String,
    val cv: CvState = CvState()
)
