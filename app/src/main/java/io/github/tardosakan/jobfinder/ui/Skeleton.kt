package io.github.tardosakan.jobfinder.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The tag of a placeholder job (tests count them); screen readers skip them. */
const val SKELETON_TAG = "skeleton"

private const val SWEEP_MS = 1200
private const val SWEEP_WIDTH = 600f

/**
 * A soft light sweeping across the placeholders while something loads. With the phone's
 * animations off (Developer options or Accessibility → Remove animations), Compose doesn't
 * run the sweep: the placeholders stay still.
 */
@Composable
private fun shimmerBrush(): Brush {
    val base = MaterialTheme.colorScheme.surfaceContainerHighest
    val light = MaterialTheme.colorScheme.surfaceContainerLow
    val sweep by
        rememberInfiniteTransition(label = "shimmer").animateFloat(
            initialValue = -SWEEP_WIDTH,
            targetValue = 2 * SWEEP_WIDTH,
            animationSpec = infiniteRepeatable(
                tween(SWEEP_MS, easing = LinearEasing),
                RepeatMode.Restart
            ),
            label = "sweep"
        )
    return Brush.linearGradient(
        colors = listOf(base, light, base),
        start = Offset(sweep, 0f),
        end = Offset(sweep + SWEEP_WIDTH, SWEEP_WIDTH / 4)
    )
}

@Composable
private fun Bar(brush: Brush, widthFraction: Float, height: Dp) {
    Spacer(
        Modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .background(brush, RoundedCornerShape(4.dp))
    )
}

/**
 * A placeholder job while the list loads: a title, a company and a details line, the
 * shape of a real row, so the screen doesn't jump when the jobs arrive.
 */
@Composable
fun SkeletonJob(modifier: Modifier = Modifier) {
    val brush = shimmerBrush()
    Surface(
        modifier = modifier.clearAndSetSemantics { testTag = SKELETON_TAG },
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Bar(brush, 0.7f, 18.dp)
            Bar(brush, 0.45f, 14.dp)
            Bar(brush, 0.3f, 12.dp)
        }
    }
}

/** How many placeholder jobs a loading list shows. */
const val SKELETON_ROWS = 3
