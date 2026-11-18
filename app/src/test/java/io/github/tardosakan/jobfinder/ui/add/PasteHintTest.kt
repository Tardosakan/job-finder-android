package io.github.tardosakan.jobfinder.ui.add

import org.junit.Assert.assertEquals
import org.junit.Test

/** What the Add form says under the box: [pasteHint]. Made-up text, never a real ad. */
class PasteHintTest {
    @Test
    fun emptyIsEmpty() {
        assertEquals(PasteHint.Empty, pasteHint(""))
    }

    @Test
    fun onlySpacesIsEmpty() {
        assertEquals(PasteHint.Empty, pasteHint("  \n\t "))
    }

    @Test
    fun aShortAd() {
        assertEquals(PasteHint.Short(16), pasteHint("Python fejlesztő"))
    }

    @Test
    fun spacesDontCountForShort() {
        // 599 letters with a space after each: 1,197 characters, but only 599 count.
        val text = "a ".repeat(599).trim()
        assertEquals(PasteHint.Short(text.length), pasteHint(text))
    }

    @Test
    fun exactly600IsEnough() {
        assertEquals(PasteHint.Count(600), pasteHint("a".repeat(600)))
    }

    @Test
    fun trimmedBeforeCounting() {
        assertEquals(PasteHint.Count(600), pasteHint("\n" + "a".repeat(600) + "\n"))
    }

    @Test
    fun overTheCap() {
        assertEquals(PasteHint.TooLong(30_001), pasteHint("a".repeat(30_001)))
    }

    @Test
    fun atTheCap() {
        assertEquals(PasteHint.Count(30_000), pasteHint("a".repeat(30_000)))
    }

    @Test
    fun anEmojiIsOneCharacterAsOnTheServer() {
        // 20,000 emoji: 20,000 characters for the server (Python), 40,000 for String.length.
        val ad = "Rendszergazda " + "\uD83D\uDE00".repeat(20_000)
        assertEquals(PasteHint.Count(20_014), pasteHint(ad))
    }
}
