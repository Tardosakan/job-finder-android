package io.github.tardosakan.jobfinder.ui.searches

import io.github.tardosakan.jobfinder.data.network.JobListItemDto
import java.text.Normalizer

/** At most this many suggestions show under the box (as the web's). */
const val MAX_SUGGESTIONS = 8

private val WORD = Regex("[0-9a-z+#]+")
private val MARKS = Regex("\\p{M}+")

/** As the server's `jobs._words`: lower case, no accents, plain words ("Hálózati" → "halozati"). */
internal fun plainWords(text: String): List<String> {
    val bare = MARKS.replace(Normalizer.normalize(text, Normalizer.Form.NFKD), "").lowercase()
    return WORD.findAll(bare).map { it.value }.toList()
}

/**
 * The jobs a typed [query] may mean, as the server's `jobs.suggest`: a name (Hungarian,
 * English or a close one), or a word of a name, starting with it, case and accents
 * ignored; whole-name starts first. Jobs in [skip] (already picked) are left out.
 */
fun suggest(
    jobs: List<JobListItemDto>,
    query: String,
    skip: Set<String> = emptySet(),
    limit: Int = MAX_SUGGESTIONS
): List<JobListItemDto> {
    val typed = plainWords(query).joinToString(" ")
    if (typed.isEmpty()) return emptyList()
    val first = mutableListOf<JobListItemDto>()
    val later = mutableListOf<JobListItemDto>()
    for (job in jobs) {
        if (job.id in skip) continue
        val names = (listOf(job.hu, job.en) + job.also).map { plainWords(it).joinToString(" ") }
        when {
            names.any { it.startsWith(typed) } -> first += job
            names.any { name -> name.split(" ").any { it.startsWith(typed) } } -> later += job
        }
    }
    return (first + later).take(limit)
}
