package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One of the account's jobs in My searches (job-finder: `web/api.py`, `PickedJobOut`):
 * the list's [id], its [name] in the account's language, its [field] ("it").
 */
@Serializable
data class JobDto(val id: String, val name: String, val field: String)

/** `GET`/`POST /api/searches`'s answer: the account's jobs and the most it may pick. */
@Serializable
data class MyJobsDto(val jobs: List<JobDto>, @SerialName("max_jobs") val maxJobs: Int)

/** A job to pick, by its list id (`JobPickIn`): free text is never sent. */
@Serializable
data class JobPickInDto(val job: String)

/** One job of the built-in list (`JobListItem`): both names and the close ones. */
@Serializable
data class JobListItemDto(
    val id: String,
    val hu: String,
    val en: String,
    val also: List<String>,
    val field: String
)

/** `GET /api/jobs/list`'s answer: the whole list, in its order. */
@Serializable
data class JobListDto(val jobs: List<JobListItemDto>)
