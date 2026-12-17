package io.github.tardosakan.jobfinder.ui.saved

import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Test

/** Finding an applied job when the company calls. */
class SavedSearchTest {
    private fun job(id: Long, title: String, company: String?, search: String = "") = SavedJob(
        id,
        100 + id,
        title,
        "",
        0,
        Stage.APPLIED,
        "Applied 20 Oct",
        "https://example.com/$id",
        company = company,
        search = search
    )

    private val support = job(
        1,
        "Technical support",
        "Örömhír Kft.",
        "muszaki ugyfelszolgalat technical support oromhir kft."
    )
    private val admin = job(2, "Műszaki rendszergazda", "Minta Zrt.") // an older server
    private val jobs = listOf(support, admin)

    private fun found(query: String) = searchSaved(jobs, query)

    @Test
    fun accentsAndCapitalsDontMatter() {
        assertEquals(jobs, found("MUSZAKI"))
        assertEquals(listOf(support), found("örömhír"))
        assertEquals(listOf(support), found("Oromhir Kft."))
    }

    @Test
    fun bothLanguagesAndAnyWordOrderMatch() {
        assertEquals(listOf(support), found("support technical"))
        assertEquals(listOf(support), found("ügyfélszolg"))
        assertEquals(listOf(admin), found("minta rendszer"))
    }

    @Test
    fun blankKeepsAllAndNonsenseNone() {
        assertEquals(jobs, found("   "))
        assertEquals(emptyList<SavedJob>(), found("zzzz"))
        assertEquals(emptyList<SavedJob>(), found("?!"))
    }
}
