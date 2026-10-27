package io.github.tardosakan.jobfinder.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

// The web's tokens in Material's slots (docs/plan-android-step-10a.md, Task 2's table).
// Pass is the tertiary colour; secondary is unused (the web has none) and follows primary.
private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkPrimary,
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkPrimaryContainer,
    onSecondaryContainer = DarkOnPrimaryContainer,
    tertiary = DarkPass,
    onTertiary = DarkPassContainer,
    tertiaryContainer = DarkPassContainer,
    onTertiaryContainer = DarkOnPassContainer,
    error = DarkError,
    onError = DarkErrorContainer,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkSurface,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkInkMuted,
    surfaceContainerLowest = DarkSurface,
    surfaceContainerLow = DarkSurfaceCard,
    surfaceContainer = DarkSurfaceBar,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkHairline,
    scrim = DarkScrim,
    // The snackbar, turned around: ink behind, surface for its text, the other primary (Undo).
    inverseSurface = DarkInk,
    inverseOnSurface = DarkSurface,
    inversePrimary = LightPrimary
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightPrimary,
    onSecondary = LightOnPrimary,
    secondaryContainer = LightPrimaryContainer,
    onSecondaryContainer = LightOnPrimaryContainer,
    tertiary = LightPass,
    onTertiary = LightPassContainer,
    tertiaryContainer = LightPassContainer,
    onTertiaryContainer = LightOnPassContainer,
    error = LightError,
    onError = LightErrorContainer,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightSurface,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightInkMuted,
    surfaceContainerLowest = LightSurfaceCard,
    surfaceContainerLow = LightSurfaceCard,
    surfaceContainer = LightSurfaceBar,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHigh,
    outline = LightOutline,
    outlineVariant = LightHairline,
    scrim = LightScrim,
    // The snackbar, turned around: ink behind, surface for its text, the other primary (Undo).
    inverseSurface = LightInk,
    inverseOnSurface = LightSurface,
    inversePrimary = DarkPrimary
)

/**
 * The app's look: the web app's colours and type. Light or dark follows the phone's
 * setting (step 10b adds a choice). No dynamic colour: the app keeps the web's colours,
 * not the wallpaper's.
 */
@Composable
fun JobFinderTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkJobFinderColors else LightJobFinderColors
    CompositionLocalProvider(LocalJobFinderColors provides colors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography,
            content = content
        )
    }
}

/** The app's own theme values beside `MaterialTheme`'s. */
object JobFinderTheme {
    /** The colours Material has no slot for, for the current theme. */
    val colors: JobFinderColors
        @Composable @ReadOnlyComposable
        get() = LocalJobFinderColors.current
}
