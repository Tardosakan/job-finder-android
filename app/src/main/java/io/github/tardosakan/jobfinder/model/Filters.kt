package io.github.tardosakan.jobfinder.model

/**
 * One rule on the Filters screen, its texts made by the server.
 *
 * @property effect what it does: "Hides", "+3", "−1 per 30 days".
 * @property hides how much a hide rule hides: "Hides 9 jobs", or "Would hide 4 jobs" when it
 *   is off; `null` for a rule that only moves jobs up or down.
 */
data class FilterLine(val label: String, val effect: String, val hides: String? = null)

/**
 * The read-only Filters screen: the profile's rules, as the web's Filters page.
 *
 * @property hiddenNow jobs hidden right now (one can be hidden by several rules).
 * @property families the job families switched on, shown as tags.
 * @property jobTypes the job-type rules that are on.
 * @property rules every other rule that is on, in the profile's order.
 * @property off the rules switched off, of any kind.
 */
data class Filters(
    val hiddenNow: Int,
    val families: List<String>,
    val jobTypes: List<FilterLine>,
    val rules: List<FilterLine>,
    val off: List<FilterLine>
) {
    /** No rules at all (no profile, or none imported yet): the "No rules yet" text. */
    val isEmpty: Boolean get() = jobTypes.isEmpty() && rules.isEmpty() && off.isEmpty()
}
