package io.github.tardosakan.jobfinder.model

/**
 * How Apply sends a job's CV (the server picks it; it can be changed by hand). The order
 * is the apply queue's: the quickest first.
 *
 * @property wire the server's word for it.
 */
enum class ApplyRoute(val wire: String) {
    /** The ad asks for the CV by email: the mail app opens with all of it filled in. */
    EMAIL("email"),

    /** The site's own Apply button (profession.hu): the CV goes to Downloads first. */
    QUICK("quick"),

    /** The employer's own form: the apply page opens, and the answers wait to be copied. */
    FORM("form");

    companion object {
        /** The route for the server's [wire]; one the app doesn't know (or none) is [FORM]: it works for every job. */
        fun of(wire: String?): ApplyRoute = entries.find { it.wire == wire } ?: FORM
    }
}

/** One answer to copy into a form: [label] is already in the account's language. */
data class KitField(val key: String, val label: String, val value: String)

/**
 * Everything Apply needs for one liked job (the server's `ApplyKitOut`).
 *
 * @property chosen [route] was picked by hand.
 * @property url the apply page; "" when the server knows none.
 * @property email where the ad asks the CV to go; `null` when it names no address.
 * @property body the email's text; "" while the CV isn't approved.
 * @property pdfName the PDF's file name (also the name in Downloads); `null` with no approved CV.
 */
data class ApplyKit(
    val decisionId: Long,
    val route: ApplyRoute,
    val chosen: Boolean,
    val url: String,
    val email: String?,
    val subject: String,
    val body: String,
    val tailoredId: Long?,
    val pdfName: String?,
    val fields: List<KitField>
) {
    /** An approved CV to send: without one, Apply waits for the check screen's Approve. */
    val hasCv: Boolean get() = tailoredId != null && pdfName != null && body.isNotEmpty()
}

/** Settings → Apply details: filled once, used in every apply email and kit. */
data class ApplyDetails(val salary: String = "", val start: String = "", val signOff: String = "")
