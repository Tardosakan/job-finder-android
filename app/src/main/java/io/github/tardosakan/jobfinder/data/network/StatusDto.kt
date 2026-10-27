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
 */
@Serializable
data class RunDto(
    val level: String,
    val time: String,
    val new: Int,
    val problems: List<String> = emptyList()
)

/** When the timer starts the next run (`NextRunOut`): today or tomorrow, at [time]. */
@Serializable
data class NextRunDto(val today: Boolean, val time: String)
