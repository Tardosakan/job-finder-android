package io.github.tardosakan.jobfinder.ui.status

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * The run's [line] under a top bar, as the web's `.run-status`: a quiet muted line with an
 * icon, or for a run still going a plain banner. [StatusLine.Problem] shows nothing here
 * (Me shows it).
 */
@Composable
fun StatusBar(line: StatusLine, modifier: Modifier = Modifier) {
    val padded = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
    when (line) {
        StatusLine.NoRun -> QuietLine(
            R.drawable.ic_schedule,
            stringResource(R.string.status_no_run),
            padded
        )

        is StatusLine.NoneNew ->
            QuietLine(
                R.drawable.ic_check_circle,
                stringResource(R.string.status_none_new, line.time),
                padded
            )

        is StatusLine.NewJobs ->
            QuietLine(
                R.drawable.ic_check_circle,
                pluralStringResource(R.plurals.status_ok, line.new, line.time, line.new),
                padded
            )

        StatusLine.Going -> GoingBanner(padded)

        StatusLine.Problem -> Unit
    }
}

@Composable
private fun QuietLine(icon: Int, text: String, modifier: Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** "Today's run is still going": in the flow, so it pushes the cards down, never covers them. */
@Composable
private fun GoingBanner(modifier: Modifier) {
    Row(
        modifier =
            modifier
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painterResource(R.drawable.ic_schedule),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 1.dp).size(20.dp)
        )
        Column {
            Text(
                stringResource(R.string.status_going),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                stringResource(R.string.status_going_next),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun PreviewLines() {
    JobFinderTheme {
        Surface {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                StatusBar(StatusLine.NoRun)
                StatusBar(StatusLine.NoneNew("Today 07:00"))
                StatusBar(StatusLine.NewJobs("Yesterday 07:01", 9))
                StatusBar(StatusLine.Going)
            }
        }
    }
}

@Preview(name = "Status lines")
@Composable
private fun StatusBarPreview() {
    PreviewLines()
}

@Preview(name = "Status lines, dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StatusBarDarkPreview() {
    PreviewLines()
}
