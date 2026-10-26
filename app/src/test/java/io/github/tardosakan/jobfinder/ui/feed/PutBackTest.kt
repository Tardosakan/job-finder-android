package io.github.tardosakan.jobfinder.ui.feed

import io.github.tardosakan.jobfinder.model.Job
import org.junit.Assert.assertEquals
import org.junit.Test

class PutBackTest {
    private val a = Job(1, "Rendszergazda", "Minta Kft.", 3, null)
    private val b = Job(2, "Linux rendszergazda", "", 2, null)
    private val c = Job(3, "Helpdesk", "", 0, null)
    private val x = Job(9, "Éjszakai operátor", "", -4, null)

    @Test
    fun putBackInTheMiddle() {
        assertEquals(listOf(a, b, c), listOf(a, c).putBack(b, 1))
    }

    @Test
    fun putBackAtTheStart() {
        assertEquals(listOf(a, b, c), listOf(b, c).putBack(a, 0))
    }

    @Test
    fun putBackPastTheEndAppends() {
        // The list got shorter since the row was removed.
        assertEquals(listOf(a, x), listOf(a).putBack(x, 5))
    }

    @Test
    fun putBackIntoAnEmptyList() {
        assertEquals(listOf(x), emptyList<Job>().putBack(x, 3))
    }

    @Test
    fun putBackWhenAlreadyThereChangesNothing() {
        // A refresh brought the job back already, maybe with a new score: compare by id.
        val refreshed = x.copy(score = 1)
        assertEquals(listOf(a, refreshed, b), listOf(a, refreshed, b).putBack(x, 0))
    }
}
