package io.github.tardosakan.jobfinder.model

import java.time.LocalDateTime

/** How the latest run went, as the server's `level`. */
enum class RunLevel { OK, GOING, STUCK, WARNING, FAILED }

/**
 * The latest run, as `/api/status` sends it.
 *
 * @property time when it started, as text: "Today 07:00", "Tue 21 Oct 07:00".
 * @property new how many new jobs it found.
 * @property problems what went wrong, one line each; empty for a good run.
 * @property started when it started, in the phone's time zone; `null` when the server
 *   didn't say (an older server) or said something unreadable.
 */
data class RunStatus(
    val level: RunLevel,
    val time: String,
    val new: Int,
    val problems: List<String> = emptyList(),
    val started: LocalDateTime? = null
)

/** When the next run starts: [today] or tomorrow, at [time] ("07:00"). */
data class NextRun(val today: Boolean, val time: String)

/**
 * `/api/status`'s answer.
 *
 * @property run `null` before the first run.
 */
data class Status(val run: RunStatus?, val nextRun: NextRun)
