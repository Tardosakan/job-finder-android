package io.github.tardosakan.jobfinder.model

import java.time.LocalDate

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

/**
 * One answer to copy into a form: [label] is already in the account's language. [note] says
 * where a worked-out value comes from; [headline] is shown big in place of the value (the
 * salary's net), [reference] under the note (the salary's KSH figure); "" for none.
 */
data class KitField(
    val key: String,
    val label: String,
    val value: String,
    val note: String = "",
    val headline: String = "",
    val reference: String = ""
)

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

/**
 * How the kit's expected salary is worked out.
 *
 * @property wire the server's word for it.
 */
enum class SalaryMode(val wire: String) {
    /** Per job, from the ad's range or similar ads; the typed figure when there's too little data. */
    SUGGEST("suggest"),

    /** Always the typed figure. */
    FIXED("fixed");

    companion object {
        /** The mode for the server's [wire]; one the app doesn't know (or none) is [SUGGEST]. */
        fun of(wire: String?): SalaryMode = entries.find { it.wire == wire } ?: SUGGEST
    }
}

/**
 * How the kit's earliest start is worked out (per job, in the ad's language).
 *
 * @property wire the server's word for it.
 */
enum class StartMode(val wire: String) {
    /** At once (the next working day). */
    NOW("now"),

    /** After [ApplyDetails.startWeeks] weeks of notice. */
    NOTICE("notice"),

    /** From [ApplyDetails.startDate]. */
    DATE("date"),

    /** The typed [ApplyDetails.start], as it is. */
    TEXT("text");

    companion object {
        /** The mode for the server's [wire]; one the app doesn't know (or none) is [TEXT]. */
        fun of(wire: String?): StartMode = entries.find { it.wire == wire } ?: TEXT
    }
}

/** The most weeks of notice the server takes. */
const val MAX_NOTICE_WEEKS = 26

/** The weeks of notice when none were set. */
const val DEFAULT_NOTICE_WEEKS = 2

/**
 * Settings → Apply details: filled once, used in every apply email and kit.
 *
 * @property salary the typed figure: always used in [SalaryMode.FIXED], the fallback in [SalaryMode.SUGGEST].
 * @property start the typed words for [StartMode.TEXT].
 * @property startWeeks the weeks of notice for [StartMode.NOTICE], 0..[MAX_NOTICE_WEEKS].
 * @property startDate the first day for [StartMode.DATE]; `null` when none was picked.
 */
data class ApplyDetails(
    val salary: String = "",
    val start: String = "",
    val signOff: String = "",
    val salaryMode: SalaryMode = SalaryMode.SUGGEST,
    val startMode: StartMode = StartMode.TEXT,
    val startWeeks: Int = DEFAULT_NOTICE_WEEKS,
    val startDate: LocalDate? = null
)
