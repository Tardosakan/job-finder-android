package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One of the account's own profession.hu keywords (job-finder: `web/api.py`, `SearchOut`). */
@Serializable
data class SearchDto(val id: Long, val keyword: String, val pages: Int)

/** `GET`/`POST /api/searches`'s answer: the list, and the caps the screen shows. */
@Serializable
data class SearchesDto(
    val searches: List<SearchDto>,
    @SerialName("max_searches") val maxSearches: Int,
    @SerialName("max_pages") val maxPages: Int
)

/** A search to add: the keyword as typed (the server tidies it) and its pages, 1 or 2. */
@Serializable
data class SearchInDto(val keyword: String, val pages: Int)
