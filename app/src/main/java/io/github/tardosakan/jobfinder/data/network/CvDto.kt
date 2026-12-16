package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

// The CV routes' JSON (job-finder: `web/cv.py` and `web/tailored.py`). Only the fields the
// app shows; the server sends more (ignored).

/** `GET /api/cv/view` (`CvViewOut`): the open requests and each CV's sections. */
@Serializable
data class CvViewDto(val state: CvStateDto, val cvs: List<CvShownDto>)

/** The requests part of `CvStateOut`, and [notes]: why edits stay in one language. */
@Serializable
data class CvStateDto(val requests: List<RequestDto>, val notes: List<String> = emptyList())

/**
 * One request to the worker (`RequestOut`).
 *
 * @property kind `"cv_import"`, `"cv_translate"`, …
 * @property status `"queued"`, `"running"`, `"done"`, `"failed"`, `"refused"`.
 * @property message what the page says about it, in the server's words.
 * @property retry a failed update of the other language that Retry can send again.
 */
@Serializable
data class RequestDto(
    val id: Long,
    val kind: String,
    val status: String,
    val open: Boolean,
    val message: String,
    val retry: Boolean = false
)

/** One master CV (`CvShownOut`): `"hu"` or `"en"`, `"draft"` or `"approved"`. */
@Serializable
data class CvShownDto(
    val id: Long,
    val language: String,
    val status: String,
    val sections: List<CvSectionDto>
)

/**
 * A section of either view; the master CV's has [removable], [flag] and, for a list
 * section, [blank]: the empty fields "+ Add" fills in.
 */
@Serializable
data class CvSectionDto(
    val name: String,
    val title: String,
    val items: List<CvItemDto>,
    val removable: Boolean = false,
    val flag: String? = null,
    val blank: CvItemDto? = null
)

/**
 * An item: one job, one school…; the master view names it with [title] and [subtitle], the
 * tailored view with [head], [sub] and adds [marks].
 */
@Serializable
data class CvItemDto(
    val path: String,
    val fields: List<CvFieldDto>,
    val title: String = "",
    val subtitle: String = "",
    val head: String = "",
    val sub: String = "",
    val marks: List<MarkDto> = emptyList(),
    val removable: Boolean = false
)

/**
 * One field. [value] is a string, a list of strings, a boolean or null, by [kind]
 * (`"text"`, `"area"`, `"lines"`, `"check"`, `"choice"`). [choiceLabels] are [choices] in the
 * account's language; empty from a server before 2026-12-16.
 */
@Serializable
data class CvFieldDto(
    val path: String,
    val label: String,
    val kind: String,
    val value: JsonElement = JsonNull,
    val choices: List<String> = emptyList(),
    @SerialName("choice_labels") val choiceLabels: List<String> = emptyList(),
    val flag: String? = null,
    val marks: List<MarkDto> = emptyList()
)

/** A 🟡 or 🔴 mark on a tailored CV (`MarkViewOut`). */
@Serializable
data class MarkDto(
    val path: String,
    val zone: String,
    val text: String,
    val detail: String,
    val kind: String,
    val notes: List<String>,
    val confirmed: Boolean
)

/** `GET /api/tailored/{id}/view` (`TailoredViewOut`). */
@Serializable
data class TailoredViewDto(
    val out: TailoredOutDto,
    val sections: List<CvSectionDto>,
    val other: List<MarkDto>
)

/** What the check screen needs of `TailoredOut`. */
@Serializable
data class TailoredOutDto(
    val id: Long,
    @SerialName("decision_id") val decisionId: Long,
    val status: String,
    val title: String,
    val company: String?,
    val url: String,
    @SerialName("can_approve") val canApprove: Boolean,
    @SerialName("problem_texts") val problemTexts: List<String>
)

/** `POST /api/cv/import`'s body: the PDF in base64. */
@Serializable
data class ImportInDto(val filename: String, @SerialName("pdf_base64") val pdfBase64: String)

/** An edit: the field's path and its new value (a string, or a list for "lines"). */
@Serializable
data class FieldInDto(val path: String, val value: JsonElement)

/** `POST /api/cv/{id}/item`'s body: one item's changed fields, by field name. */
@Serializable
data class ItemInDto(val item: String, val values: Map<String, JsonElement>)

/** `POST /api/cv/{id}/add`'s body: a new item for [section], by field name. */
@Serializable
data class AddInDto(val section: String, val values: Map<String, JsonElement>)

/** A path: the item to remove, the mark to confirm. */
@Serializable
data class PathInDto(val path: String)

/** `POST /api/me/photo`'s body: the JPEG in base64. */
@Serializable
data class PhotoInDto(val data: String)

/** The photo routes' answer: when it changed; `null` once removed. */
@Serializable
data class PhotoOutDto(@SerialName("photo_at") val photoAt: String?)
