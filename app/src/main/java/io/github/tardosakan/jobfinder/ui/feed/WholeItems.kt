package io.github.tardosakan.jobfinder.ui.feed

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/**
 * Shows as many whole [content] children as fit, top to bottom, [gap] apart; the rest are
 * left out (never cut in half). Give it a height limit (e.g. `Modifier.weight(1f, false)`
 * in a Column): it takes only the room the shown children need.
 */
@Composable
fun WholeItems(gap: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        // Measure: each child as tall as it wants (no limit, else a two-line task offered one
        // line's room would report one line and pass as fitting), as wide as we are allowed.
        val placeables =
            measurables.map {
                it.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
            }
        val gapPx = gap.roundToPx()
        val shown =
            if (constraints.hasBoundedHeight) {
                wholeItemsThatFit(placeables.map { it.height }, gapPx, constraints.maxHeight)
            } else {
                placeables.size
            }
        val kept = placeables.take(shown)
        val height = kept.sumOf { it.height } + gapPx * (kept.size - 1).coerceAtLeast(0)
        val width = kept.maxOfOrNull { it.width } ?: 0
        // Place: one under the other.
        layout(
            width.coerceIn(constraints.minWidth, constraints.maxWidth),
            height.coerceIn(constraints.minHeight, constraints.maxHeight)
        ) {
            var y = 0
            kept.forEach {
                it.place(0, y)
                y += it.height + gapPx
            }
        }
    }
}
