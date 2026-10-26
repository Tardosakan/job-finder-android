package io.github.tardosakan.jobfinder.model

/**
 * One job in the Feed list, as the web app's List row shows it.
 *
 * @property id the posting's id in the server's database.
 * @property title the ad's title, as written (often Hungarian).
 * @property meta the server's "company · place · work mode" line; `""` when the ad names none.
 * @property score the ranking score; signed for display with `signed()`.
 * @property salary the short salary text ("650 000 – 800 000 Ft"); `null` when the ad names none.
 */
data class Job(
    val id: Long,
    val title: String,
    val meta: String,
    val score: Int,
    val salary: String?
)
