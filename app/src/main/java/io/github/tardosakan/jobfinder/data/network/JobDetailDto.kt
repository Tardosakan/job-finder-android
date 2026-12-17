package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `GET /api/jobs/{id}`'s answer, exactly as the server sends it (job-finder: `web/api.py`,
 * `JobOut`); see `JobDetail` for what each field means. `FeedRepository` maps it.
 */
@Serializable
data class JobDetailDto(
    @SerialName("posting_id") val postingId: Long,
    val title: String,
    val company: String?,
    val score: Int,
    @SerialName("score_label") val scoreLabel: String,
    val facts: List<FactDto>,
    val salary: List<String>,
    @SerialName("key_tasks") val keyTasks: List<String>,
    val requirements: List<RequirementDto>,
    val reasons: List<ReasonDto>,
    val url: String,
    val site: String,
    val applied: AppliedDetailDto? = null
)

/** What an applied job's detail adds (the server's `AppliedJobOut`); see `AppliedDetail`. */
@Serializable
data class AppliedDetailDto(
    val applied: String,
    val company: String? = null,
    val job: String? = null,
    @SerialName("tailored_id") val tailoredId: Long? = null
)

/** One of the job's facts (the server's `FactOut`); [icon] is "" from a server before 10a. */
@Serializable
data class FactDto(val text: String, val warn: Boolean, val icon: String = "")

/** One requirement (the server's `RequirementOut`). */
@Serializable
data class RequirementDto(val label: String, val text: String)

/** One "Why this score" line (the server's `ReasonOut`); [sign] is "up", "down" or "zero". */
@Serializable
data class ReasonDto(val text: String, val weight: String, val sign: String)
