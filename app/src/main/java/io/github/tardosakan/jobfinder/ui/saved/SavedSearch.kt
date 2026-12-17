package io.github.tardosakan.jobfinder.ui.saved

import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.ui.searches.plainWords

/**
 * The [jobs] a typed [query] means, for when a company calls: every word typed is in the
 * job's title (either language) or company, in any order, case and accents ignored, as the
 * web's. A blank [query] keeps them all.
 */
fun searchSaved(jobs: List<SavedJob>, query: String): List<SavedJob> {
    val typed = plainWords(query)
    // Only signs typed ("?!") match nothing; only spaces are no search.
    if (typed.isEmpty()) return if (query.isBlank()) jobs else emptyList()
    return jobs.filter { job ->
        // An older server sends no search text: the title and company as shown.
        val text = job.search.ifEmpty { "${job.title} ${job.company.orEmpty()}" }
        val words = plainWords(text).joinToString(" ")
        typed.all { it in words }
    }
}
