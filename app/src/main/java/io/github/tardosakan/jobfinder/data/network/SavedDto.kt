package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET /api/saved`'s answer (job-finder: `web/api.py`, `SavedOut`): newest decision first. */
@Serializable
data class SavedDto(val jobs: List<SavedRowDto>)

/**
 * One saved job (the server's `SavedRowOut`); see `SavedJob` for what each field means.
 *
 * @property stage `"open"`, `"closed"` or `"applied"`.
 * @property applied `null` in the JSON until the job is marked applied.
 * @property appliedBy `"email"`, `"hand"`, or `null` (not applied, or an older server).
 * @property added pasted by hand (false from an older server).
 * @property reading an added job being read: `"queued"`, `"working"`, `"failed"`, or `null`.
 * @property search what Applied's search looks in, folded ("" from an older server).
 * @property route how Apply sends it: `"email"`, `"quick"` or `"form"` (an older server: form).
 */
@Serializable
data class SavedRowDto(
    @SerialName("decision_id") val decisionId: Long,
    @SerialName("posting_id") val postingId: Long,
    val title: String,
    val meta: String,
    val score: Int,
    val stage: String,
    val applied: String?,
    val url: String,
    val cv: SavedCvDto = SavedCvDto(),
    @SerialName("applied_by") val appliedBy: String? = null,
    val company: String? = null,
    val added: Boolean = false,
    val reading: String? = null,
    val route: String = "form",
    val search: String = ""
)

/**
 * A saved job's tailored CV (the server's `SavedCv`).
 *
 * @property stage `"none"`, `"queued"`, `"working"`, `"failed"`, `"refused"`, `"draft"`,
 *   `"rendering"`, `"approved"` or `"sent"`.
 * @property text why it failed, for `"failed"` and `"refused"`.
 * @property pdfName the PDF's file name, only for `"approved"`.
 * @property pdfSize the PDF's bytes, likewise (null from a server older than this field).
 * @property approvedAt when it was approved (ISO time), likewise.
 */
@Serializable
data class SavedCvDto(
    val stage: String = "none",
    val text: String? = null,
    @SerialName("tailored_id") val tailoredId: Long? = null,
    @SerialName("pdf_name") val pdfName: String? = null,
    @SerialName("pdf_size") val pdfSize: Long? = null,
    @SerialName("approved_at") val approvedAt: String? = null
)

/**
 * `POST /api/decisions/{id}/applied`'s answer (`AppliedOut`).
 *
 * @property appliedAt the ISO timestamp; a second mark answers the first one's.
 * @property applied the text to show ("Applied 26 Oct"), so the app formats no date.
 */
@Serializable
data class AppliedDto(
    @SerialName("decision_id") val decisionId: Long,
    @SerialName("applied_at") val appliedAt: String,
    val applied: String
)
