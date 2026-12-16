package io.github.tardosakan.jobfinder.model

/**
 * "My level" on the Filters form: one naming scale; [wire] is the server's word.
 * [ENTRY_JUNIOR] is Entry and Junior both picked; it has no button of its own.
 */
enum class Level(val wire: String) {
    ENTRY("entry"),
    JUNIOR("junior"),
    ENTRY_JUNIOR("entry_junior"),
    MEDIOR("medior"),
    SENIOR("senior");

    /** Entry, Junior or both show the "Hide jobs that ask for N+ years" line. */
    val asksYears: Boolean get() = this == ENTRY || this == JUNIOR || this == ENTRY_JUNIOR

    /** Whether the [button] shows pressed when this is the level: Entry+Junior presses both. */
    fun presses(button: Level): Boolean =
        button == this || (this == ENTRY_JUNIOR && (button == ENTRY || button == JUNIOR))

    companion object {
        /** The four level buttons, in order (Entry and Junior together has none). */
        val buttons: List<Level> = listOf(ENTRY, JUNIOR, MEDIOR, SENIOR)

        /** The level for the server's [word]; `null` for none or a word this app doesn't know. */
        fun of(word: String?): Level? = entries.firstOrNull { it.wire == word }
    }
}

/**
 * The level after a tap on the [tapped] button when [current] is picked. The picked one
 * unpicks; Medior and Senior stand alone; Entry and Junior go together: tapping one adds it
 * to the other, or takes it out of the pair.
 */
fun levelAfterTap(current: Level?, tapped: Level): Level? = when {
    tapped == current -> null
    tapped != Level.ENTRY && tapped != Level.JUNIOR -> tapped
    current == Level.ENTRY_JUNIOR -> if (tapped == Level.ENTRY) Level.JUNIOR else Level.ENTRY
    current == Level.ENTRY || current == Level.JUNIOR -> Level.ENTRY_JUNIOR
    else -> tapped
}

/** Where the form is: nothing set, filled in from the CV (not yet checked), or checked. */
enum class FilterState {
    EMPTY,
    FILLED,
    CONFIRMED;

    companion object {
        /** The state for the server's [word]; a word this app doesn't know reads as checked. */
        fun of(word: String): FilterState = when (word) {
            "empty" -> EMPTY
            "filled" -> FILLED
            else -> CONFIRMED
        }
    }
}

/**
 * The person's filters: the five sections of the Filters screen (the server's `FormOut`).
 *
 * @property places towns and counties ("Pest megye") as one list of chips.
 * @property languages English lowercase names ("english"), as the server keeps them.
 * @property studentWords with [hideStudents], a title or company with one of them is hidden too.
 * @property maxYears "Hide jobs that ask for N+ years"; only with Entry, Junior or both.
 */
data class FilterForm(
    val places: List<String> = emptyList(),
    val remoteOk: Boolean = false,
    val level: Level? = null,
    val maxYears: Int? = null,
    val languages: List<String> = emptyList(),
    val hideTitles: List<String> = emptyList(),
    val hideStudents: Boolean = false,
    val studentWords: List<String> = emptyList()
)

/**
 * The Filters screen: how many jobs the filters hide now, the form and where it is.
 *
 * @property hiddenNow jobs hidden right now (one can be hidden by several rules).
 * @property draftNote how the fill-in from the CV is going, in the server's words; `null`: no news.
 * @property languageLabels how each of the form's languages reads ("english" → "angol").
 */
data class Filters(
    val hiddenNow: Int,
    val state: FilterState,
    val form: FilterForm,
    val draftNote: String? = null,
    val languageLabels: Map<String, String> = emptyMap()
)
