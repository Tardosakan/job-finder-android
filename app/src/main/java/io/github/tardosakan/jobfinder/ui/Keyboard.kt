package io.github.tardosakan.jobfinder.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.Modifier

/**
 * Keeps a screen's content above the keyboard. The app draws edge to edge, so Android no
 * longer shrinks the window for the keyboard (`adjustResize` does nothing then): a screen
 * with text boxes must make the room itself, or the keyboard covers the box being typed in
 * and the buttons under it.
 *
 * Put it on the scrolling container, after the Scaffold's [contentPadding] and before
 * `verticalScroll` (or on a LazyColumn): the container itself gets shorter, so the box
 * that has the focus scrolls into the part that is still visible. [contentPadding] counts
 * as used, so the space under the navigation bar isn't added twice.
 */
fun Modifier.aboveKeyboard(contentPadding: PaddingValues): Modifier =
    consumeWindowInsets(contentPadding).imePadding()
