package io.github.tardosakan.jobfinder.work

import java.time.Duration
import java.time.LocalDateTime

/** How long without the permission makes the first look after it only remember. */
val QUIET_AFTER: Duration = Duration.ofDays(1)

/**
 * Whether the first look after a block only remembers, posting nothing.
 *
 * - [blockedSince]: when a look first found the permission off; `null` when it wasn't off.
 * - True when it was off for at least [QUIET_AFTER] until [now]: news from weeks ago is no
 *   news, and posting all of it at once would flood the phone.
 * - False after a shorter block: the news still comes, only later (step 19's ruling: the
 *   permission back the same day still brings that day's news).
 */
fun quietCatchUp(blockedSince: LocalDateTime?, now: LocalDateTime): Boolean {
    if (blockedSince == null) return false
    return Duration.between(blockedSince, now) >= QUIET_AFTER
}
