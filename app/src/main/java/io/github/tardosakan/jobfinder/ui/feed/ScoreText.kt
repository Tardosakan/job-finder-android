package io.github.tardosakan.jobfinder.ui.feed

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * A row's score: signed ("+3", "−2"), coloured by its sign, right-aligned in a fixed width so
 * the titles beside it line up. The Feed's rows and the Saved rows both use it.
 */
@Composable
fun ScoreText(score: Int, modifier: Modifier = Modifier) {
    Text(
        text = signed(score),
        modifier = modifier.width(48.dp),
        color = scoreColor(signOf(score)),
        textAlign = TextAlign.End,
        style = MaterialTheme.typography.titleMedium
    )
}

/** The template's theme colours until step 10 brings the design system's. */
@Composable
internal fun scoreColor(sign: ScoreSign): Color = when (sign) {
    ScoreSign.UP -> MaterialTheme.colorScheme.primary
    ScoreSign.ZERO -> MaterialTheme.colorScheme.onSurfaceVariant
    ScoreSign.DOWN -> MaterialTheme.colorScheme.tertiary
}
