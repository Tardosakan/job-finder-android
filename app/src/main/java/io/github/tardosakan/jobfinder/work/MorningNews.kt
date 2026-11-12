package io.github.tardosakan.jobfinder.work

import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** The morning notification's earliest time. */
val MORNING_AT: LocalTime = LocalTime.of(8, 0)

/**
 * Whether to post "New jobs are in" now. True only when all hold:
 * - [on]: Me's switch is on;
 * - [now] is [MORNING_AT] or later;
 * - [run] exists, its `started` is known and on [now]'s date;
 * - its level is OK or WARNING (WARNING still delivered jobs);
 * - its `new` is more than 0;
 * - [lastAnnounced] (the day of the last notification) is not [now]'s date.
 */
fun shouldAnnounce(
    on: Boolean,
    now: LocalDateTime,
    run: RunStatus?,
    lastAnnounced: LocalDate?
): Boolean {
    if (!on || now.toLocalTime() < MORNING_AT) return false
    if (run == null || run.level !in DELIVERED || run.new <= 0) return false
    val today = now.toLocalDate()
    val started = run.started ?: return false
    return started.toLocalDate() == today && lastAnnounced != today
}

/** The levels whose run delivered jobs. */
private val DELIVERED = setOf(RunLevel.OK, RunLevel.WARNING)
