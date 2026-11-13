package io.github.tardosakan.jobfinder.ui.add

import androidx.annotation.StringRes

/**
 * What the Add form shows.
 *
 * @property text the paste box, as typed or pasted (sent trimmed).
 * @property link the link box ("" for none).
 * @property saving the add is on its way: Save waits, so a second tap adds nothing.
 * @property error the server's own words for a refusal (a 422's `detail`).
 * @property errorRes our words, when the server gave none or couldn't be reached.
 */
data class AddJobUiState(
    val text: String = "",
    val link: String = "",
    val saving: Boolean = false,
    val error: String? = null,
    @StringRes val errorRes: Int? = null
) {
    /** What to say under the box. */
    val hint: PasteHint get() = pasteHint(text)

    /** Save is offered: something to save, not too long, and not already on its way. */
    val canSave: Boolean
        get() = !saving && hint !is PasteHint.Empty && hint !is PasteHint.TooLong
}
