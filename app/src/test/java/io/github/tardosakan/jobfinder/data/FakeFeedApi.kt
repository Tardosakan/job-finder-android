package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.FeedApi
import io.github.tardosakan.jobfinder.data.network.FeedDto
import io.github.tardosakan.jobfinder.data.network.JobDetailDto

/**
 * A hand-written stand-in for the server: answers [feed] and [detail] (or throws [error])
 * and remembers the sorts and job ids asked for. All are `var`s, so a test can change the
 * answer between loads.
 */
internal class FakeFeedApi(
    var feed: FeedDto? = null,
    var error: Exception? = null,
    var detail: JobDetailDto? = null
) : FeedApi {
    val sorts = mutableListOf<String>()
    val jobIds = mutableListOf<Long>()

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
}
