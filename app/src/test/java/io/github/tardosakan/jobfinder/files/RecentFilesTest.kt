package io.github.tardosakan.jobfinder.files

import org.junit.Assert.assertEquals
import org.junit.Test

/** Which approved CVs the file picker's "Recent" view shows, and in which order. */
class RecentFilesTest {
    private fun file(id: Long, modified: Long?) =
        PickerFile(id, "CV $id.pdf", "Job $id", 1000, modified)

    @Test
    fun newestFirst() {
        val files = listOf(file(1, 100), file(2, 300), file(3, 200))

        assertEquals(listOf(2L, 3L, 1L), recentFiles(files).map { it.tailoredId })
    }

    @Test
    fun leavesOutFilesWithoutDate() {
        val files = listOf(file(1, null), file(2, 200))

        assertEquals(listOf(2L), recentFiles(files).map { it.tailoredId })
    }

    @Test
    fun keepsAtMostTheLimit() {
        val files = (1L..5L).map { file(it, it * 100) }

        assertEquals(listOf(5L, 4L), recentFiles(files, limit = 2).map { it.tailoredId })
    }

    @Test
    fun emptyStaysEmpty() {
        assertEquals(emptyList<PickerFile>(), recentFiles(emptyList()))
    }
}
