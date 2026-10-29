package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.AppliedDto
import io.github.tardosakan.jobfinder.data.network.DecisionDto
import io.github.tardosakan.jobfinder.data.network.DecisionInDto
import io.github.tardosakan.jobfinder.data.network.FamiliesInDto
import io.github.tardosakan.jobfinder.data.network.FeedApi
import io.github.tardosakan.jobfinder.data.network.FeedDto
import io.github.tardosakan.jobfinder.data.network.FiltersDto
import io.github.tardosakan.jobfinder.data.network.JobDetailDto
import io.github.tardosakan.jobfinder.data.network.SavedDto
import io.github.tardosakan.jobfinder.data.network.StatusDto
import kotlinx.coroutines.CompletableDeferred

/**
 * A hand-written stand-in for the server: answers [feed] and [detail] (or throws [error]),
 * saves decisions as [decisionId] (or throws [saveError]), and remembers what it was asked.
 * All are `var`s, so a test can change the answer between calls. [saveError] is apart from
 * [error], so a save can fail while the feed still loads; with a [saveGate], a save waits
 * until the test completes it (a slow server); [undoGate] does the same for an Undo, and
 * [undoError], when set, fails only Undo. Saved: [saved] (or [error]); Mark applied answers
 * [appliedText] (or throws [markError]), and waits for [markGate] when one is set. The
 * status: [status] (or throws [statusError], apart from [error]). Filters: [filters] (or
 * [error]); saving the job types answers [filters] with the new list (or throws
 * [familiesError]), and waits for [familiesGate] when one is set.
 */
internal class FakeFeedApi(
    var feed: FeedDto? = null,
    var error: Exception? = null,
    var detail: JobDetailDto? = null,
    var decisionId: Long = 1,
    var saveError: Exception? = null,
    var saveGate: CompletableDeferred<Unit>? = null,
    var undoGate: CompletableDeferred<Unit>? = null,
    var undoError: Exception? = null,
    var saved: SavedDto? = null,
    var appliedText: String = "Applied 26 Oct",
    var markError: Exception? = null,
    var markGate: CompletableDeferred<Unit>? = null,
    var status: StatusDto? = null,
    var statusError: Exception? = null,
    var filters: FiltersDto? = null,
    var familiesError: Exception? = null,
    var familiesGate: CompletableDeferred<Unit>? = null
) : FeedApi {
    val sorts = mutableListOf<String>()
    val jobIds = mutableListOf<Long>()
    val decided = mutableListOf<DecisionInDto>()
    val undone = mutableListOf<Long>()
    val marked = mutableListOf<Long>()
    val madeCv = mutableListOf<Long>()
    val savedFamilies = mutableListOf<List<String>>()
    var savedCalls = 0
    var makeCvError: Exception? = null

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

    override suspend fun saved(): SavedDto {
        savedCalls++
        error?.let { throw it }
        return checkNotNull(saved)
    }

    override suspend fun applied(decisionId: Long): AppliedDto {
        marked += decisionId
        markGate?.await()
        markError?.let { throw it }
        return AppliedDto(decisionId, "2026-10-26T10:00:00+02:00", appliedText)
    }

    override suspend fun makeCv(decisionId: Long) {
        madeCv += decisionId
        makeCvError?.let { throw it }
    }

    override suspend fun status(): StatusDto {
        statusError?.let { throw it }
        return checkNotNull(status)
    }

    override suspend fun filters(): FiltersDto {
        error?.let { throw it }
        return checkNotNull(filters)
    }

    override suspend fun saveFamilies(body: FamiliesInDto): FiltersDto {
        savedFamilies += body.families
        familiesGate?.await()
        familiesError?.let { throw it }
        return checkNotNull(filters).copy(families = body.families).also { filters = it }
    }
}
