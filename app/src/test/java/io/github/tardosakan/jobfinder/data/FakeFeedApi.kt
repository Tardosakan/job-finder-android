package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.FeedApi
import io.github.tardosakan.jobfinder.data.network.FeedDto

/**
 * A hand-written stand-in for the server: answers [feed] (or throws [error]) and remembers
 * the sorts asked for. Both are `var`s, so a test can change the answer between loads.
 */
internal class FakeFeedApi(var feed: FeedDto? = null, var error: Exception? = null) : FeedApi {
    val sorts = mutableListOf<String>()

    override suspend fun feed(sort: String): FeedDto {
        sorts += sort
        error?.let { throw it }
        return checkNotNull(feed)
    }
}
