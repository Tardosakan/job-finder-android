package io.github.tardosakan.jobfinder.model

/**
 * The Feed as loaded: the rows the server sent, and how many more it has.
 *
 * @property jobs the rows, in the sort's order (at most the server's cap, 100).
 * @property more the jobs to decide that the server did not send (past its cap); never
 *   below 0. All to decide: `jobs.size + more`.
 * @property hidden today's jobs the filters hide.
 * @property runInProgress today's run is still going; its new jobs come when it's done.
 */
data class Feed(
    val jobs: List<Job>,
    val more: Int = 0,
    val hidden: Int = 0,
    val runInProgress: Boolean = false
)
