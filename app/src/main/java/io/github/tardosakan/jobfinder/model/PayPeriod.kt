package io.github.tardosakan.jobfinder.model

/**
 * How the profile wants pay shown (Settings → Pay; the server's `profiles.pay_period`).
 * The server converts every salary into it, so the cards just show its text.
 */
enum class PayPeriod(val wire: String) {
    HOUR("hour"),
    WEEK("week"),
    MONTH("month"),
    YEAR("year");

    companion object {
        /** The period the server sent; an unknown one counts as the default, Month. */
        fun of(wire: String): PayPeriod = entries.firstOrNull { it.wire == wire } ?: MONTH
    }
}
