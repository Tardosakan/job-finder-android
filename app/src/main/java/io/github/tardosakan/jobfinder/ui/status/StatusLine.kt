package io.github.tardosakan.jobfinder.ui.status

import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus

/** What the top of the Feed and Saved shows for the latest run, as the web's `base.html`. */
sealed interface StatusLine {
    /** "No run yet." */
    data object NoRun : StatusLine

    /** "Today 07:00, no new jobs" */
    data class NoneNew(val time: String) : StatusLine

    /** "Today 07:00, 3 new jobs" */
    data class NewJobs(val time: String, val new: Int) : StatusLine

    /** The plain banner: "Today's run is still going. New jobs appear here when it's done." */
    data object Going : StatusLine

    /** Nothing here: Me shows the problem, and the Me button's dot points there. */
    data object Problem : StatusLine
}

/**
 * The line for [run] (`null`: no run yet). A run with problems (warning, stuck, failed)
 * shows no line at all: [StatusLine.Problem], and Me shows the banner. A failed run must
 * not look like a quiet day.
 */
fun statusLine(run: RunStatus?): StatusLine {
    if (run == null) return StatusLine.NoRun
    return when (run.level) {
        RunLevel.OK -> if (run.new >
            0
        ) {
            StatusLine.NewJobs(run.time, run.new)
        } else {
            StatusLine.NoneNew(run.time)
        }

        RunLevel.GOING -> StatusLine.Going

        RunLevel.WARNING, RunLevel.STUCK, RunLevel.FAILED -> StatusLine.Problem
    }
}
