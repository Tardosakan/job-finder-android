package io.github.tardosakan.jobfinder.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.DistanceBand
import io.github.tardosakan.jobfinder.ui.theme.JobFinderType

/**
 * The km from home in a circle, always in front of a List row, coloured by [band]: the
 * web's `.row-km`. A remote job shows a house; no km leaves an empty spot, so the titles
 * still line up.
 */
@Composable
fun KmCircle(km: Int?, band: DistanceBand?, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (background, content) = when (band) {
        DistanceBand.NEAR -> colors.primary to colors.onPrimary
        DistanceBand.MID -> colors.primaryContainer to colors.onPrimaryContainer
        DistanceBand.FAR -> colors.surfaceContainerHigh to colors.onSurface
        DistanceBand.REMOTE -> colors.surfaceContainerHigh to colors.onSurfaceVariant
        null -> Color.Transparent to colors.onSurface
    }
    Box(
        modifier = modifier.size(44.dp).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center
    ) {
        if (band == DistanceBand.REMOTE) {
            Icon(
                painterResource(R.drawable.ic_home_work),
                contentDescription = stringResource(R.string.feed_remote),
                modifier = Modifier.size(22.dp),
                tint = content
            )
        } else if (km != null) {
            val label = stringResource(R.string.feed_km, km)
            // Read out as one "7 km", not "7" then "km".
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clearAndSetSemantics { contentDescription = label }
            ) {
                Text(
                    text = "$km",
                    color = content,
                    style = JobFinderType.score(15.sp).copy(lineHeight = 16.sp)
                )
                Text(
                    text = stringResource(R.string.feed_km_unit),
                    color = content,
                    fontSize = 10.sp,
                    lineHeight = 12.sp
                )
            }
        }
    }
}
