package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `GET /api/feed`'s answer, exactly as the server sends it (job-finder: `web/api.py`,
 * `FeedOut`). Network models stay apart from the app's own `Job`: the server's JSON can
 * change without the screens noticing, and `FeedRepository` is the one place that maps.
 *
 * @property jobs the rows, in the sort's order (at most 100).
 * @property capped the server had more rows than it sent.
 * @property runInProgress today's run is still going; its new jobs come when it's done.
 * @property toDecide every job in the feed, also those past the cap; 0 from a server older
 *   than step 10a.
 * @property hidden today's jobs the filters hide; 0 from a server older than step 10b.
 */
@Serializable
data class FeedDto(
    val jobs: List<FeedRowDto>,
    val capped: Boolean,
    @SerialName("run_in_progress") val runInProgress: Boolean,
    @SerialName("to_decide") val toDecide: Int = 0,
    val hidden: Int = 0
)

/**
 * One row of the feed (the server's `FeedRowOut`); see `Job` for what each field means. The
 * card's fields have defaults: a server before step 10a doesn't send them.
 */
@Serializable
data class FeedRowDto(
    @SerialName("posting_id") val postingId: Long,
    val title: String,
    val meta: String,
    val score: Int,
    val salary: String?,
    val company: String? = null,
    val posted: String? = null,
    val facts: List<FactDto> = emptyList(),
    val tasks: List<String> = emptyList(),
    val requirements: List<RequirementDto> = emptyList(),
    @SerialName("salary_lines") val salaryLines: List<String> = emptyList(),
    @SerialName("distance_km") val distanceKm: Int? = null,
    @SerialName("distance_band") val distanceBand: String? = null
)
