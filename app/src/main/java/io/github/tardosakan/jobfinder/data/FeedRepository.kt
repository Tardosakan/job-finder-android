package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.DecisionInDto
import io.github.tardosakan.jobfinder.data.network.FeedApi
import io.github.tardosakan.jobfinder.data.network.FeedRowDto
import io.github.tardosakan.jobfinder.data.network.JobDetailDto
import io.github.tardosakan.jobfinder.data.network.ReasonDto
import io.github.tardosakan.jobfinder.model.Fact
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.model.JobDetail
import io.github.tardosakan.jobfinder.model.Reason
import io.github.tardosakan.jobfinder.model.Requirement
import io.github.tardosakan.jobfinder.model.Swipe
import io.github.tardosakan.jobfinder.ui.feed.ScoreSign

/**
 * The one place the app gets its jobs from (Google's data layer): screens ask here, never
 * the API itself. Errors are not hidden: they reach the caller, which shows them.
 */
class FeedRepository(private val api: FeedApi) {
    /** The ranked feed, sorted by [sort] ("score", "salary", "newest", "experience"). */
    suspend fun feed(sort: String = "score"): List<Job> = api.feed(sort).jobs.map { it.toJob() }

    /** One job in full; a 404 `HttpException` when it is no longer in the feed. */
    suspend fun job(id: Long): JobDetail = api.job(id).toJobDetail()

    /** Saves the decision on job [id]; returns the decision's id (for [undo]). */
    suspend fun decide(id: Long, swipe: Swipe): Long {
        val wire =
            when (swipe) {
                Swipe.LIKE -> "like"
                Swipe.PASS -> "pass"
            }
        return api.decide(DecisionInDto(id, wire)).decisionId
    }

    /** Undoes decision [decisionId]; a 409 `HttpException` when it isn't the latest one. */
    suspend fun undo(decisionId: Long) = api.undo(decisionId)
}

/** The network row as the app's own [Job]: the one place the two shapes meet. */
fun FeedRowDto.toJob(): Job = Job(
    id = postingId,
    title = title,
    meta = meta,
    score = score,
    salary = salary
)

/** The network detail as the app's own [JobDetail]. */
fun JobDetailDto.toJobDetail(): JobDetail = JobDetail(
    id = postingId,
    title = title,
    company = company,
    score = score,
    scoreLabel = scoreLabel,
    facts = facts.map { Fact(it.text, it.warn) },
    salary = salary,
    keyTasks = keyTasks,
    requirements = requirements.map { Requirement(it.label, it.text) },
    reasons = reasons.map { it.toReason() },
    url = url,
    site = site
)

/** A reason line; a sign the app doesn't know (a newer server) shows as [ScoreSign.ZERO]. */
fun ReasonDto.toReason(): Reason = Reason(
    text = text,
    weight = weight,
    sign = when (sign) {
        "up" -> ScoreSign.UP
        "down" -> ScoreSign.DOWN
        else -> ScoreSign.ZERO
    }
)
