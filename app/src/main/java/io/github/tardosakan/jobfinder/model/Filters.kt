package io.github.tardosakan.jobfinder.model

/** "My level" on the Filters form: one naming scale; [wire] is the server's word. */
enum class Level(val wire: String) {
    ENTRY("entry"),
    JUNIOR("junior"),
    MEDIOR("medior"),
    SENIOR("senior");

    /** Entry and Junior show the "Hide jobs that ask for N+ years" line. */
    val asksYears: Boolean get() = this == ENTRY || this == JUNIOR

    companion object {
        /** The level for the server's [word]; `null` for none or a word this app doesn't know. */
        fun of(word: String?): Level? = entries.firstOrNull { it.wire == word }
    }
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
 * @property maxYears "Hide jobs that ask for N+ years"; only with Entry or Junior.
 */
data class FilterForm(
    val places: List<String> = emptyList(),
    val remoteOk: Boolean = false,
    val jobTypes: List<String> = emptyList(),
    val level: Level? = null,
    val maxYears: Int? = null,
    val languages: List<String> = emptyList(),
    val hideTitles: List<String> = emptyList()
)

/**
 * The Filters screen: how many jobs the filters hide now, the form and where it is.
 *
 * @property hiddenNow jobs hidden right now (one can be hidden by several rules).
 */
data class Filters(val hiddenNow: Int, val state: FilterState, val form: FilterForm)
