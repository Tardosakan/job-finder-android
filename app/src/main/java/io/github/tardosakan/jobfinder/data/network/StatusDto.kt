package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET /api/status`'s answer (job-finder: `web/api.py`, `StatusOut`). */
@Serializable
data class StatusDto(val run: RunDto?, @SerialName("next_run") val nextRun: NextRunDto)

/**
 * The latest run (`RunOut`); see `RunStatus` for what each field means.
 *
 * @property level `"ok"`, `"going"`, `"stuck"`, `"warning"` or `"failed"`.
 * @property started when it started, ISO 8601 with offset ("2026-11-13T07:00:12+01:00");
 *   `null` from a server older than step 16.
 */
@Serializable
data class RunDto(
    val level: String,
    val time: String,
    val new: Int,
    val problems: List<String> = emptyList(),
    val started: String? = null
)

/** When the timer starts the next run (`NextRunOut`): today or tomorrow, at [time]. */
@Serializable
data class NextRunDto(val today: Boolean, val time: String)
