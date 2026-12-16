package io.github.tardosakan.jobfinder.model

/** How a field is edited: one line, a text box, one entry per line, a switch, a choice. */
enum class FieldKind { TEXT, AREA, LINES, CHECK, CHOICE }

/** A field's value, by its kind. */
sealed interface FieldValue {
    data class Text(val text: String) : FieldValue

    data class Lines(val lines: List<String>) : FieldValue

    data class Check(val on: Boolean) : FieldValue

    /** Nothing set (a choice left empty). */
    data object Empty : FieldValue
}

/** 🔴 blocks approval until fixed; 🟡 needs a confirm. */
enum class Zone { RED, YELLOW }

/**
 * A mark on a tailored CV: what the checks found against the master CV.
 *
 * @property text the words marked; [notes] what to check ("was: …", "new: …").
 */
data class Mark(
    val path: String,
    val zone: Zone,
    val text: String,
    val detail: String,
    val notes: List<String>,
    val confirmed: Boolean
)

/**
 * One field of a CV, as the server labels it.
 *
 * @property choices for [FieldKind.CHOICE]: "" (none) first.
 * @property choiceLabels [choices] as the person reads them, one for one; may be empty.
 * @property flag the master CV's highlight (unsure, dates that don't add up); `null`: none.
 */
data class CvField(
    val path: String,
    val label: String,
    val kind: FieldKind,
    val value: FieldValue,
    val choices: List<String> = emptyList(),
    val flag: String? = null,
    val marks: List<Mark> = emptyList(),
    val choiceLabels: List<String> = emptyList()
) {
    /** How [choice] reads ("advanced" → "Haladó"); the choice itself without a label. */
    fun choiceText(choice: String): String =
        choiceLabels.getOrNull(choices.indexOf(choice)) ?: choice
}

/** One item of a section (a job, a school, a skill); [head] and [sub] name it. */
data class CvItem(
    val path: String,
    val head: String,
    val sub: String,
    val removable: Boolean,
    val fields: List<CvField>,
    val marks: List<Mark> = emptyList()
)

/**
 * One section (Experience, Skills…), in the CV's order.
 *
 * @property blank a master list section's empty fields, for "+ Add"; `null`: none.
 */
data class CvSection(
    val name: String,
    val title: String,
    val removable: Boolean,
    val flag: String?,
    val items: List<CvItem>,
    val blank: CvItem? = null
)

/**
 * A request to the worker (reading or translating the CV), in the server's words;
 * [retry]: a failed update of the other language that Retry can send again.
 */
data class CvRequest(
    val id: Long,
    val kind: String,
    val status: String,
    val open: Boolean,
    val message: String,
    val retry: Boolean = false
)

/** One master CV: `"hu"` or `"en"`, `"draft"` or `"approved"`. */
data class MasterCv(
    val id: Long,
    val language: String,
    val status: String,
    val sections: List<CvSection>
)

/** Both master CVs, what the worker is doing with them, and why edits stay in one language. */
data class MasterCvState(
    val cvs: List<MasterCv>,
    val requests: List<CvRequest>,
    val notes: List<String> = emptyList()
)

/**
 * A tailored CV on its check screen.
 *
 * @property status `"draft"`, `"rendering"`, `"approved"` or `"sent"`.
 * @property problems what still blocks approval, in the server's words.
 * @property other the marks that sit on no field.
 */
data class TailoredCv(
    val id: Long,
    val decisionId: Long,
    val status: String,
    val title: String,
    val company: String?,
    val url: String,
    val canApprove: Boolean,
    val problems: List<String>,
    val sections: List<CvSection>,
    val other: List<Mark>
)
