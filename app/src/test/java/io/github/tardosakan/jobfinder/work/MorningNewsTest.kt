package io.github.tardosakan.jobfinder.work

import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MorningNewsTest {
    private val today: LocalDate = LocalDate.of(2026, 11, 13)

    /** 08:05 on [today], a few minutes after the notification's time. */
    private val now: LocalDateTime = today.atTime(8, 5)

    private fun run(
        level: RunLevel = RunLevel.OK,
        started: LocalDateTime? = today.atTime(7, 0),
        new: Int = 5
    ) = RunStatus(level, "Today 07:00", new, started = started)

    private fun announce(
        on: Boolean = true,
        now: LocalDateTime = this.now,
        run: RunStatus? = run(),
        lastAnnounced: LocalDate? = null
    ) = shouldAnnounce(on, now, run, lastAnnounced)

    @Test
    fun aGoodRunWithNewJobsAfterEight() = assertTrue(announce())

    @Test
    fun aWarningRunStillCounts() = assertTrue(announce(run = run(level = RunLevel.WARNING)))

    @Test
    fun lateInTheDayStillCounts() = assertTrue(announce(now = today.atTime(23, 0)))

    @Test
    fun beforeEight() = assertFalse(announce(now = today.atTime(7, 59)))

    @Test
    fun exactlyEight() = assertTrue(announce(now = today.atTime(8, 0)))

    @Test
    fun switchedOff() = assertFalse(announce(on = false))

    @Test
    fun failed() = assertFalse(announce(run = run(level = RunLevel.FAILED)))

    @Test
    fun going() = assertFalse(announce(run = run(level = RunLevel.GOING)))

    @Test
    fun stuck() = assertFalse(announce(run = run(level = RunLevel.STUCK)))

    @Test
    fun noNewJobs() = assertFalse(announce(run = run(new = 0)))

    @Test
    fun yesterdaysRun() =
        assertFalse(announce(run = run(started = LocalDateTime.of(2026, 11, 12, 23, 59))))

    @Test
    fun noRunYet() = assertFalse(announce(run = null))

    @Test
    fun startUnknown() = assertFalse(announce(run = run(started = null)))

    @Test
    fun alreadyAnnouncedToday() = assertFalse(announce(lastAnnounced = today))

    @Test
    fun announcedYesterday() = assertTrue(announce(lastAnnounced = today.minusDays(1)))

    @Test
    fun aRunGoingAtEightThenDone() {
        assertFalse(announce(now = today.atTime(8, 0), run = run(level = RunLevel.GOING)))
        assertTrue(announce(now = today.atTime(8, 20), run = run(level = RunLevel.OK)))
    }
}
