package io.github.tardosakan.jobfinder.work

import java.time.LocalDateTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** After how long without the permission the first look only remembers. */
class CatchUpTest {
    private val t0 = LocalDateTime.of(2026, 11, 1, 9, 0)

    @Test fun neverBlocked() = assertFalse(quietCatchUp(null, t0))

    @Test fun justUnderADay() = assertFalse(quietCatchUp(t0, t0.plusHours(23).plusMinutes(59)))

    @Test fun exactlyADay() = assertTrue(quietCatchUp(t0, t0.plusDays(1)))

    @Test fun weeks() = assertTrue(quietCatchUp(t0, t0.plusWeeks(3)))
}
