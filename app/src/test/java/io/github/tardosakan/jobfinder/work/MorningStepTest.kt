package io.github.tardosakan.jobfinder.work

import io.github.tardosakan.jobfinder.work.MorningStep.NOTHING
import io.github.tardosakan.jobfinder.work.MorningStep.POST
import io.github.tardosakan.jobfinder.work.MorningStep.QUIET
import org.junit.Assert.assertEquals
import org.junit.Test

/** What the morning look does once [shouldAnnounce] has spoken. */
class MorningStepTest {
    @Test
    fun nothingToSay() = assertEquals(NOTHING, morningStep(false, inFront = false, allowed = true))

    @Test
    fun nothingToSayWhileOpen() =
        assertEquals(NOTHING, morningStep(false, inFront = true, allowed = true))

    @Test
    fun appOpenRemembersQuietly() =
        assertEquals(QUIET, morningStep(true, inFront = true, allowed = true))

    @Test
    fun appOpenWithoutPermissionToo() =
        assertEquals(QUIET, morningStep(true, inFront = true, allowed = false))

    @Test
    fun noPermissionWaits() =
        assertEquals(NOTHING, morningStep(true, inFront = false, allowed = false))

    @Test
    fun closedAndAllowedPosts() =
        assertEquals(POST, morningStep(true, inFront = false, allowed = true))
}
