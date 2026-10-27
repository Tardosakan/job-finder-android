package io.github.tardosakan.jobfinder.model

/** How the latest run went, as the server's `level`. */
enum class RunLevel { OK, GOING, STUCK, WARNING, FAILED }

/**
 * The latest run, as `/api/status` sends it.
 *
 * @property time when it started, as text: "Today 07:00", "Tue 21 Oct 07:00".
 * @property new how many new jobs it found.
 * @property problems what went wrong, one line each; empty for a good run.
 */
data class RunStatus(
    val level: RunLevel,
    val time: String,
    val new: Int,
    val problems: List<String> = emptyList()
)
