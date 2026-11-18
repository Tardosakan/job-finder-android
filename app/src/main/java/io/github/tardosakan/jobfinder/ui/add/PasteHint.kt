package io.github.tardosakan.jobfinder.ui.add

/** The most the server takes, in characters, after trimming (its `MAX_PASTE_CHARS`). */
const val MAX_PASTE_CHARS = 30_000

/** Under this many non-space characters no CV can be made (the server's `MIN_AD_CHARS`). */
const val MIN_AD_CHARS = 600

/** What the Add form says under the box. */
sealed interface PasteHint {
    /** Nothing pasted yet (or only spaces and newlines): Save waits. */
    data object Empty : PasteHint

    /** A paste long enough for a CV: "1,284 characters". */
    data class Count(val chars: Int) : PasteHint

    /** Too short for a CV, but it can be saved: the "too short for a CV" line. */
    data class Short(val chars: Int) : PasteHint

    /** Over [MAX_PASTE_CHARS]: the "too long" line, and Save waits. */
    data class TooLong(val chars: Int) : PasteHint
}

/**
 * What to say about [text], the paste box's contents:
 *
 * - blank (empty, or only spaces and newlines) → [PasteHint.Empty];
 * - longer than [MAX_PASTE_CHARS] after `trim()` → [PasteHint.TooLong];
 * - fewer than [MIN_AD_CHARS] characters that aren't whitespace → [PasteHint.Short];
 * - otherwise → [PasteHint.Count].
 *
 * `chars` is always the trimmed text's length (spaces inside count), in characters as the
 * server counts them (code points: an emoji is one, not String.length's two).
 */
fun pasteHint(text: String): PasteHint {
    if (text.isBlank()) return PasteHint.Empty
    val trimmed = text.trim()
    val chars = trimmed.codePointCount(0, trimmed.length)
    return when {
        chars > MAX_PASTE_CHARS -> PasteHint.TooLong(chars)

        trimmed.codePoints().filter { !Character.isWhitespace(it) }.count() < MIN_AD_CHARS ->
            PasteHint.Short(chars)

        else -> PasteHint.Count(chars)
    }
}
