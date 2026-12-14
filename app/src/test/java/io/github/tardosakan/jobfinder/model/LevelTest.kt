package io.github.tardosakan.jobfinder.model

import io.github.tardosakan.jobfinder.model.Level.ENTRY
import io.github.tardosakan.jobfinder.model.Level.ENTRY_JUNIOR
import io.github.tardosakan.jobfinder.model.Level.JUNIOR
import io.github.tardosakan.jobfinder.model.Level.MEDIOR
import io.github.tardosakan.jobfinder.model.Level.SENIOR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelTest {
    @Test
    fun thePickedOneUnpicks() {
        for (level in Level.buttons) assertEquals(level.name, null, levelAfterTap(level, level))
    }

    @Test
    fun mediorAndSeniorStandAlone() {
        for (current in listOf(null, ENTRY, JUNIOR, ENTRY_JUNIOR, SENIOR)) {
            assertEquals("$current", MEDIOR, levelAfterTap(current, MEDIOR))
        }
        for (current in listOf(null, ENTRY, JUNIOR, ENTRY_JUNIOR, MEDIOR)) {
            assertEquals("$current", SENIOR, levelAfterTap(current, SENIOR))
        }
    }

    @Test
    fun entryAndJuniorGoTogether() {
        assertEquals(ENTRY_JUNIOR, levelAfterTap(JUNIOR, ENTRY))
        assertEquals(ENTRY_JUNIOR, levelAfterTap(ENTRY, JUNIOR))
    }

    @Test
    fun aTapTakesOneOutOfThePair() {
        assertEquals(JUNIOR, levelAfterTap(ENTRY_JUNIOR, ENTRY))
        assertEquals(ENTRY, levelAfterTap(ENTRY_JUNIOR, JUNIOR))
    }

    @Test
    fun entryOrJuniorFromNothingOrAnotherLevel() {
        for (current in listOf(null, MEDIOR, SENIOR)) {
            assertEquals("$current", ENTRY, levelAfterTap(current, ENTRY))
            assertEquals("$current", JUNIOR, levelAfterTap(current, JUNIOR))
        }
    }

    @Test
    fun thePairPressesBothButtons() {
        assertEquals(listOf(ENTRY, JUNIOR), Level.buttons.filter { ENTRY_JUNIOR.presses(it) })
        assertEquals(listOf(MEDIOR), Level.buttons.filter { MEDIOR.presses(it) })
    }

    @Test
    fun theYearsLineWithEntryJuniorOrBoth() {
        assertTrue(ENTRY.asksYears && JUNIOR.asksYears && ENTRY_JUNIOR.asksYears)
        assertFalse(MEDIOR.asksYears || SENIOR.asksYears)
    }

    @Test
    fun theServerWords() {
        assertEquals(ENTRY_JUNIOR, Level.of("entry_junior"))
        assertEquals("entry_junior", ENTRY_JUNIOR.wire)
        assertEquals(null, Level.of("entry+junior"))
    }
}
