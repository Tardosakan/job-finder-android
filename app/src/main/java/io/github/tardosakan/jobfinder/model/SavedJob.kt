package io.github.tardosakan.jobfinder.model

/** Where a saved job stands; only [OPEN] offers "Mark applied". */
enum class Stage { OPEN, CLOSED, APPLIED }

/** Where reading an added job stands: being read, or the read failed (Try again). */
enum class Reading { READING, FAILED }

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
 * @property appliedBy who marked it applied: `"email"` (a "you applied" email), `"hand"`, or
 *   `null` (not applied, marked before the server remembered, or an older server).
 * @property company the employer, `null` when the ad names none.
 * @property added pasted by hand ("Add a job"): its ⋮ menu has Edit, and its Remove deletes it whole.
 * @property reading for an added job, while the worker reads it or after that failed;
 *   `null` once read (and for every found job).
 * @property search what Applied's search looks in: the titles in both languages and the
 *   company, lower case without accents; "" from an older server.
 * @property route how Apply sends it (the apply queue's order).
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
    val cv: CvState = CvState(),
    val appliedBy: String? = null,
    val company: String? = null,
    val added: Boolean = false,
    val reading: Reading? = null,
    val route: ApplyRoute = ApplyRoute.FORM,
    val search: String = ""
)
