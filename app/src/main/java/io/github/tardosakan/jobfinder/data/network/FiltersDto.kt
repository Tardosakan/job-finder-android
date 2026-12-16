package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `GET /api/filters`'s answer (job-finder: `web/api.py`, `FiltersOut`); see `Filters`. The
 * server also sends the rules as lines (for the web page); the app reads only the form.
 *
 * @property draftNote how the fill-in from the CV is going, while the form is empty.
 * @property languageLabels the form's languages in the account's language ("english" →
 *   "angol"); empty from a server before 2026-12-16.
 */
@Serializable
data class FiltersDto(
    @SerialName("hidden_now") val hiddenNow: Int,
    val state: String,
    val form: FormDto,
    @SerialName("draft_note") val draftNote: String? = null,
    @SerialName("language_labels") val languageLabels: Map<String, String> = emptyMap()
)

/**
 * The whole filter form: `FormOut` in the answer, and as it is, `FormIn`, the body of
 * `POST /api/filters/form`. No field has a default: the JSON writer leaves out a field
 * that equals its default, and the server needs every one (`null` included).
 */
@Serializable
data class FormDto(
    val places: List<String>,
    @SerialName("remote_ok") val remoteOk: Boolean,
    val level: String?,
    @SerialName("max_years") val maxYears: Int?,
    val languages: List<String>,
    @SerialName("hide_titles") val hideTitles: List<String>,
    @SerialName("hide_students") val hideStudents: Boolean,
    @SerialName("student_words") val studentWords: List<String>
)
