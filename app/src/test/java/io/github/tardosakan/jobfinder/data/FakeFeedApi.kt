package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.DecisionDto
import io.github.tardosakan.jobfinder.data.network.DecisionInDto
import io.github.tardosakan.jobfinder.data.network.FeedApi
import io.github.tardosakan.jobfinder.data.network.FeedDto
import io.github.tardosakan.jobfinder.data.network.JobDetailDto
import kotlinx.coroutines.CompletableDeferred

/**
 * A hand-written stand-in for the server: answers [feed] and [detail] (or throws [error]),
 * saves decisions as [decisionId] (or throws [saveError]), and remembers what it was asked.
 * All are `var`s, so a test can change the answer between calls. [saveError] is apart from
 * [error], so a save can fail while the feed still loads; with a [saveGate], a save waits
 * until the test completes it (a slow server); [undoGate] does the same for an Undo, and
 * [undoError], when set, fails only Undo.
 */
internal class FakeFeedApi(
    var feed: FeedDto? = null,
    var error: Exception? = null,
    var detail: JobDetailDto? = null,
    var decisionId: Long = 1,
    var saveError: Exception? = null,
    var saveGate: CompletableDeferred<Unit>? = null,
    var undoGate: CompletableDeferred<Unit>? = null,
    var undoError: Exception? = null
) : FeedApi {
    val sorts = mutableListOf<String>()
    val jobIds = mutableListOf<Long>()
    val decided = mutableListOf<DecisionInDto>()
    val undone = mutableListOf<Long>()

    override suspend fun feed(sort: String): FeedDto {
        sorts += sort
        error?.let { throw it }
        return checkNotNull(feed)
    }

    override suspend fun job(id: Long): JobDetailDto {
        jobIds += id
        error?.let { throw it }
        return checkNotNull(detail)
    }

    override suspend fun decide(body: DecisionInDto): DecisionDto {
        decided += body
        saveGate?.await()
        saveError?.let { throw it }
        return DecisionDto(decisionId)
    }

    override suspend fun undo(decisionId: Long) {
        undone += decisionId
        undoGate?.await()
        (undoError ?: saveError)?.let { throw it }
    }
}
