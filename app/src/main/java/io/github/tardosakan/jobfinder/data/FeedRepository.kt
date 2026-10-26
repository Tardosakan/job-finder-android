package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.FeedApi
import io.github.tardosakan.jobfinder.data.network.FeedRowDto
import io.github.tardosakan.jobfinder.model.Job

/**
 * The one place the app gets its jobs from (Google's data layer): screens ask here, never
 * the API itself. Errors are not hidden: they reach the caller, which shows them.
 */
class FeedRepository(private val api: FeedApi) {
    /** The ranked feed, sorted by [sort] ("score", "salary", "newest", "experience"). */
    suspend fun feed(sort: String = "score"): List<Job> = api.feed(sort).jobs.map { it.toJob() }
}

/** The network row as the app's own [Job]: the one place the two shapes meet. */
fun FeedRowDto.toJob(): Job = Job(
    id = postingId,
    title = title,
    meta = meta,
    score = score,
    salary = salary
)
