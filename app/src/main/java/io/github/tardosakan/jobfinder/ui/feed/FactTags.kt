package io.github.tardosakan.jobfinder.ui.feed

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.Fact
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * The card's fact tags, as the web's `.jf-fact`: rounded tags that wrap onto more lines, each
 * with its icon; a [Fact.warn] tag on the warning colour. A tag whose icon the app doesn't
 * know shows without one.
 */
@Composable
fun FactTags(facts: List<Fact>, modifier: Modifier = Modifier) {
    // FlowRow: like a Row, but what doesn't fit goes on the next line.
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        facts.forEach { FactTag(it) }
    }
}

@Composable
private fun FactTag(fact: Fact) {
    val warn = JobFinderTheme.colors
    val plain = MaterialTheme.colorScheme
    val container = if (fact.warn) warn.warningContainer else plain.surfaceContainerHigh
    val content = if (fact.warn) warn.onWarningContainer else plain.onSurface
    val icon = factIcon(fact.icon)
    Row(
        modifier =
            Modifier
                .heightIn(min = 32.dp)
                .background(container, RoundedCornerShape(8.dp))
                .padding(start = if (icon == null) 12.dp else 8.dp, end = 12.dp)
                .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (fact.warn) content else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(text = fact.text, color = content, style = MaterialTheme.typography.bodyMedium)
    }
}

/** The drawable for the server's icon [name] (display.Fact.icon), or `null` for one it doesn't know. */
@DrawableRes
private fun factIcon(name: String): Int? = when (name) {
    "location_on" -> R.drawable.ic_location_on
    "home_work" -> R.drawable.ic_home_work
    "schedule" -> R.drawable.ic_schedule
    "public" -> R.drawable.ic_public
    "check" -> R.drawable.ic_check
    else -> null
}
