package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `POST /api/added`'s body (job-finder: `web/app.py`, `AddedIn`): a whole pasted ad and,
 * when given, its link. The server trims both and checks them (422 with its own words).
 */
@Serializable
data class AddedInDto(val text: String, val link: String?)

/**
 * `POST /api/added`'s answer (`AddedOut`).
 *
 * @property short under the CV maker's minimum: saved, but no CV can be made from it.
 */
@Serializable
data class AddedOutDto(
    @SerialName("decision_id") val decisionId: Long,
    @SerialName("posting_id") val postingId: Long,
    val short: Boolean
)

/** `POST /api/added/{id}/heading`'s body (`HeadingIn`): the title, and the company or null. */
@Serializable
data class HeadingInDto(val title: String, val company: String?)
