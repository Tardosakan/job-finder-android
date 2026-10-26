package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET /api/saved`'s answer (job-finder: `web/api.py`, `SavedOut`): newest decision first. */
@Serializable
data class SavedDto(val jobs: List<SavedRowDto>)

/**
 * One saved job (the server's `SavedRowOut`); see `SavedJob` for what each field means.
 *
 * @property stage `"open"`, `"closed"` or `"applied"`.
 * @property applied `null` in the JSON until the job is marked applied.
 */
@Serializable
data class SavedRowDto(
    @SerialName("decision_id") val decisionId: Long,
    @SerialName("posting_id") val postingId: Long,
    val title: String,
    val meta: String,
    val score: Int,
    val stage: String,
    val applied: String?,
    val url: String
)

/**
 * `POST /api/decisions/{id}/applied`'s answer (`AppliedOut`).
 *
 * @property appliedAt the ISO timestamp; a second mark answers the first one's.
 * @property applied the text to show ("Applied 26 Oct"), so the app formats no date.
 */
@Serializable
data class AppliedDto(
    @SerialName("decision_id") val decisionId: Long,
    @SerialName("applied_at") val appliedAt: String,
    val applied: String
)
