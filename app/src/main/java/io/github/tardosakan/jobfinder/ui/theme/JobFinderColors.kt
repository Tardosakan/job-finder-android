package io.github.tardosakan.jobfinder.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The web's colours that Material 3 has no slot for. Read them with
 * `JobFinderTheme.colors`, the way Material's are read with `MaterialTheme.colorScheme`.
 *
 * @property warningContainer behind a warning: "Ad closed", a fact to check, a run warning.
 * @property onWarningContainer text and icons on [warningContainer].
 */
@Immutable
data class JobFinderColors(val warningContainer: Color, val onWarningContainer: Color)

internal val DarkJobFinderColors = JobFinderColors(DarkWarningContainer, DarkOnWarningContainer)

internal val LightJobFinderColors = JobFinderColors(LightWarningContainer, LightOnWarningContainer)

// Set by JobFinderTheme for everything inside it; "static": the theme rarely changes, so
// Compose redraws the whole tree when it does instead of tracking who reads it.
internal val LocalJobFinderColors = staticCompositionLocalOf { DarkJobFinderColors }
