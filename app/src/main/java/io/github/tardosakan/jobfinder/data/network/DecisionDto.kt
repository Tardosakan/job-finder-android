package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `POST /api/decisions`'s body (job-finder: `web/app.py`, `SwipeIn`): only which job and
 * which way; the server ranks the job again and stores the rest itself.
 *
 * @property swipe `"like"` or `"pass"`.
 */
@Serializable
data class DecisionInDto(@SerialName("posting_id") val postingId: Long, val swipe: String)

/** `POST /api/decisions`'s answer (`DecisionOut`): the id Undo sends back. */
@Serializable
data class DecisionDto(@SerialName("decision_id") val decisionId: Long)
