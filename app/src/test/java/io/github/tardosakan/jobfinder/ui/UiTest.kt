package io.github.tardosakan.jobfinder.ui

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.test.core.app.ApplicationProvider
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/** The app's string [id], as the screen shows it (no English typed in tests). */
fun text(@StringRes id: Int, vararg args: Any): String =
    ApplicationProvider.getApplicationContext<Context>().getString(id, *args)

/**
 * The app's plural [id] for [count], as the screen shows it ("3 new jobs"). Its values are
 * [args], or just [count] when there are none.
 */
fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String {
    val values = if (args.isEmpty()) arrayOf<Any>(count) else args
    return ApplicationProvider.getApplicationContext<Context>().resources
        .getQuantityString(id, count, *values)
}

/** Draws [content] as the app does: in the light theme, on its surface. */
fun ComposeContentTestRule.setScreen(content: @Composable () -> Unit) {
    setContent { JobFinderTheme(darkTheme = false) { Surface { content() } } }
}

/** A heading for TalkBack (its "headings" reading control jumps between them). */
val isHeading: SemanticsMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

/** What TalkBack says a node's state is ("Open", "Closed"). */
fun saysState(state: String): SemanticsMatcher =
    SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)
