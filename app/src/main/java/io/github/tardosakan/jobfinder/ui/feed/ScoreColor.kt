package io.github.tardosakan.jobfinder.ui.feed

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** As the web's scores: up in primary blue, down in the pass orange, zero muted. */
@Composable
internal fun scoreColor(sign: ScoreSign): Color = when (sign) {
    ScoreSign.UP -> MaterialTheme.colorScheme.primary
    ScoreSign.ZERO -> MaterialTheme.colorScheme.onSurfaceVariant
    ScoreSign.DOWN -> MaterialTheme.colorScheme.tertiary
}
