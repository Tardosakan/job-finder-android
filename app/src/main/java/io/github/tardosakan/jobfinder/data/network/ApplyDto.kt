package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `GET /api/decisions/{id}/apply`'s answer, and `POST …/route`'s (job-finder: `web/apply.py`,
 * `ApplyKitOut`): everything Apply needs for one liked job.
 *
 * @property route `"email"`, `"quick"` or `"form"`; see `ApplyRoute`.
 * @property chosen the route was picked by hand (then "Let the app pick" shows).
 * @property url the apply page; "" when the server knows none.
 * @property body the email's text; "" while the CV isn't approved.
 * @property pdfUrl the PDF's path on the server; the app fetches it by [tailoredId] instead.
 * @property fields the answers to copy, only the filled ones, labels in the account's language.
 */
@Serializable
data class ApplyKitDto(
    @SerialName("decision_id") val decisionId: Long,
    val route: String = "form",
    val chosen: Boolean = false,
    val url: String = "",
    val email: String? = null,
    val subject: String = "",
    val body: String = "",
    @SerialName("tailored_id") val tailoredId: Long? = null,
    @SerialName("pdf_name") val pdfName: String? = null,
    @SerialName("pdf_url") val pdfUrl: String? = null,
    val fields: List<KitFieldDto> = emptyList()
)

/**
 * One answer of the kit (`KitFieldOut`): [key] is `name`, `email`, `phone`, `salary`,
 * `start`, `start_date`, … [note] says where a worked-out value comes from; "" for none
 * (and from an older server). The salary also has [headline] (the net, shown big) and
 * [reference] (the KSH figure); "" otherwise and from an older server.
 */
@Serializable
data class KitFieldDto(
    val key: String,
    val label: String,
    val value: String,
    val note: String = "",
    val headline: String = "",
    val reference: String = ""
)

/**
 * `POST /api/decisions/{id}/route`'s body. [route] `null` lets the app pick again; it is
 * sent as `"route": null` (the server needs the key), which `apiJson` does for a field with
 * no default.
 */
@Serializable
data class RouteInDto(val route: String?)

/**
 * The apply details to save (only these fields: the server leaves the others alone).
 * [startMode] and [salaryMode] are the server's words; [startDate] is `"YYYY-MM-DD"`, and
 * `null` leaves the saved day as it is.
 */
@Serializable
data class ApplyDetailsInDto(
    @SerialName("apply_salary") val salary: String,
    @SerialName("apply_start") val start: String,
    @SerialName("apply_sign_off") val signOff: String,
    @SerialName("apply_salary_mode") val salaryMode: String,
    @SerialName("apply_start_mode") val startMode: String,
    @SerialName("apply_start_weeks") val startWeeks: Int,
    @SerialName("apply_start_date") val startDate: String?
)
