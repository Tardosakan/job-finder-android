package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET /api/filters`'s answer (job-finder: `web/api.py`, `FiltersOut`); see `Filters`. */
@Serializable
data class FiltersDto(
    @SerialName("hidden_now") val hiddenNow: Int,
    val families: List<String>,
    @SerialName("job_types") val jobTypes: List<FilterLineDto>,
    val rules: List<FilterLineDto>,
    val off: List<FilterLineDto>
)

/** `POST /api/filters/families`'s body (`FamiliesIn`): the whole list of job types. */
@Serializable
data class FamiliesInDto(val families: List<String>)

/** One rule (`FilterLineOut`); see `FilterLine`. */
@Serializable
data class FilterLineDto(val label: String, val effect: String, val hides: String? = null)
