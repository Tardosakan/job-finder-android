package io.github.tardosakan.jobfinder.ui.status

import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class StatusLineTest {
    private fun run(level: RunLevel, new: Int = 0) = RunStatus(level, "Today 07:00", new)

    @Test
    fun noRunYet() {
        assertEquals(StatusLine.NoRun, statusLine(null))
    }

    @Test
    fun aGoodRunWithNewJobs() {
        assertEquals(StatusLine.NewJobs("Today 07:00", 3), statusLine(run(RunLevel.OK, new = 3)))
    }

    @Test
    fun aGoodRunWithNoNewJobs() {
        assertEquals(StatusLine.NoneNew("Today 07:00"), statusLine(run(RunLevel.OK, new = 0)))
    }

    @Test
    fun aRunStillGoing() {
        assertEquals(StatusLine.Going, statusLine(run(RunLevel.GOING)))
    }

    @Test
    fun aStuckOrFailedRunIsAProblem() {
        assertEquals(StatusLine.Problem, statusLine(run(RunLevel.STUCK)))
        assertEquals(StatusLine.Problem, statusLine(run(RunLevel.FAILED)))
    }

    @Test
    fun aWarningIsAProblemEvenWithNewJobs() {
        // Not "3 new jobs" as if all went well: the problems must be seen.
        assertEquals(StatusLine.Problem, statusLine(run(RunLevel.WARNING, new = 3)))
    }
}
