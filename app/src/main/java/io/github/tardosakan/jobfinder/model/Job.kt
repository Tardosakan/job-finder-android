package io.github.tardosakan.jobfinder.model

/**
 * One job in the Feed list, as the web app's List row shows it.
 *
 * @property id the posting's id in the server's database.
 * @property title the ad's title, as written (often Hungarian).
 * @property meta the server's "company · place · work mode" line; `""` when the ad names none.
 * @property score the ranking score; signed for display with `signed()`.
 * @property salary the short salary text ("650 000 – 800 000 Ft"); `null` when the ad names none.
 * @property company the card's company line; `null` when the ad names none.
 * @property posted "Today", "2 days ago"; `null` when the ad's date is unknown.
 * @property facts the card's tags: place, work mode, hours.
 * @property tasks the first few key tasks; empty until the server's AI has read the ad.
 * @property requirements the same rows on every card: experience, languages, education.
 * @property salaryLines the card foot's salary: the figure, then what it is.
 * @property distanceKm straight-line km from home; `null`: no home, remote, or no town found.
 * @property distanceBand the km circle's colour; `null` leaves its spot empty.
 */
data class Job(
    val id: Long,
    val title: String,
    val meta: String,
    val score: Int,
    val salary: String?,
    val company: String? = null,
    val posted: String? = null,
    val facts: List<Fact> = emptyList(),
    val tasks: List<String> = emptyList(),
    val requirements: List<Requirement> = emptyList(),
    val salaryLines: List<String> = emptyList(),
    val distanceKm: Int? = null,
    val distanceBand: DistanceBand? = null
)
