package io.github.tardosakan.jobfinder.ui.cv

import io.github.tardosakan.jobfinder.model.CvField

/**
 * What an item's edit page shows.
 *
 * @property title the section's name ("Experience").
 * @property fields the item's fields as the server labels them, their saved values inside.
 * @property texts what is typed in each text, lines and choice field now, by path (a lines
 *   field as one text, one entry per line).
 * @property checks each switch's state now, by path.
 * @property canRemove an existing list item: the page offers Remove.
 * @property error the server's refusal in its words; "": it couldn't be reached; `null`: none.
 * @property done saved or removed: the page closes.
 * @property missing the item is not in the last loaded CV (it went meanwhile): the page closes.
 */
data class CvItemUiState(
    val title: String = "",
    val fields: List<CvField> = emptyList(),
    val texts: Map<String, String> = emptyMap(),
    val checks: Map<String, Boolean> = emptyMap(),
    val canRemove: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val done: Boolean = false,
    val missing: Boolean = false
)
