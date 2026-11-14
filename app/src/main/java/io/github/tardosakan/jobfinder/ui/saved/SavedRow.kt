package io.github.tardosakan.jobfinder.ui.saved

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.CvState
import io.github.tardosakan.jobfinder.model.Reading
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * One row of the Saved list: the title and the meta line, the CV's icon in the corner, then
 * where the job stands. A tap on the title or meta: [onOpen]. The stage line is outside that
 * tap area: a tap on a waiting (disabled) button, or on the "Applied" text it turned into,
 * must not open the ad. An open job offers "Mark applied" ([onMarkApplied]; while [marking],
 * it waits, disabled) and its CV's button: "Make CV" or "Try again" ([onMakeCv]), "Check CV"
 * or "View CV" ([onCheckCv] with the CV's id).
 *
 * A job added by hand has an "Added" tag, "Added job" until its title is known, and a ⋮
 * menu: Edit ([onEditHeading] with the typed title and company, from [HeadingDialog]) and
 * Remove ([onRemove], after a confirm; not for an applied job). While it is read it says
 * "Reading the ad…" in place of the CV button; after a failed read, "Couldn't read the ad"
 * and Try again ([onReadAgain]).
 */
@Composable
fun SavedRow(
    job: SavedJob,
    marking: Boolean,
    onOpen: () -> Unit,
    onMarkApplied: () -> Unit,
    onMakeCv: () -> Unit,
    onCheckCv: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onReadAgain: () -> Unit = {},
    onEditHeading: (String, String) -> Unit = { _, _ -> },
    onRemove: () -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = job.title.ifBlank { stringResource(R.string.saved_added_job) },
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (job.added) AddedTag()
                    if (job.meta.isNotEmpty()) {
                        Text(
                            text = job.meta,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            CvIcon(job.cv)
            if (job.added) AddedMenu(job, onEditHeading, onRemove)
        }
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StageLine(job, marking, onMarkApplied)
            when {
                job.reading == Reading.READING -> ReadingLine()
                job.stage == Stage.OPEN -> CvButton(job.cv, onMakeCv, onCheckCv)
            }
        }
        if (job.reading == Reading.FAILED) {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.saved_unread),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                TextButton(onClick = onReadAgain) {
                    Text(stringResource(R.string.saved_read_again))
                }
            }
        }
    }
}

/** The small "Added" tag before an added job's meta line. */
@Composable
private fun AddedTag() {
    Text(
        text = stringResource(R.string.saved_added),
        modifier =
            Modifier
                .background(
                    MaterialTheme.colorScheme.secondaryContainer,
                    RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 6.dp),
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        style = MaterialTheme.typography.labelSmall
    )
}

/** "Reading the ad…" with a clock, while the worker reads an added job. */
@Composable
private fun ReadingLine() {
    Row(
        modifier = Modifier.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(R.drawable.ic_schedule),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.saved_reading),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

/**
 * An added job's ⋮ button and its menu: Edit (opens [HeadingDialog]) and Remove (asks
 * first; not offered once the job was applied to: the server would refuse).
 */
@Composable
private fun AddedMenu(
    job: SavedJob,
    onEditHeading: (String, String) -> Unit,
    onRemove: () -> Unit
) {
    var open by remember { mutableStateOf(false) }
    // Saveable: turning the phone keeps a dialog open (each row keyed by its decision id).
    var editing by rememberSaveable { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(24.dp)) {
            Icon(
                painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.saved_more)
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.saved_edit)) },
                onClick = {
                    open = false
                    editing = true
                }
            )
            if (job.stage != Stage.APPLIED) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.saved_remove)) },
                    onClick = {
                        open = false
                        confirming = true
                    }
                )
            }
        }
    }
    if (editing) {
        HeadingDialog(
            title = job.title,
            company = job.company,
            onSave = { title, company ->
                editing = false
                onEditHeading(title, company)
            },
            onDismiss = { editing = false }
        )
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            text = { Text(stringResource(R.string.saved_remove_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        onRemove()
                    }
                ) { Text(stringResource(R.string.saved_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) {
                    Text(stringResource(R.string.saved_cancel))
                }
            }
        )
    }
}

/** The CV's stage as a small icon with its words for TalkBack; nothing before a CV is asked for. */
@Composable
private fun CvIcon(cv: CvState) {
    val (icon, tint) = when (cv.stage) {
        CvStage.MAKING, CvStage.RENDERING ->
            R.drawable.ic_schedule to MaterialTheme.colorScheme.onSurfaceVariant

        CvStage.READY -> R.drawable.ic_cv_ready to MaterialTheme.colorScheme.primary

        CvStage.APPROVED -> R.drawable.ic_check_circle to MaterialTheme.colorScheme.primary

        CvStage.FAILED -> R.drawable.ic_error to MaterialTheme.colorScheme.error

        CvStage.NONE, CvStage.SENT -> return
    }
    val description = when (cv.stage) {
        CvStage.READY -> stringResource(R.string.saved_cv_ready)

        CvStage.APPROVED -> stringResource(R.string.saved_cv_approved)

        CvStage.FAILED -> cv.text?.let { stringResource(R.string.saved_cv_failed_why, it) }
            ?: stringResource(R.string.saved_cv_failed)

        else -> stringResource(R.string.saved_cv_making)
    }
    Icon(
        painterResource(icon),
        contentDescription = description,
        modifier = Modifier.size(24.dp),
        tint = tint
    )
}

/** The CV's one action, by its stage; none while it is being made or drawn. */
@Composable
private fun CvButton(cv: CvState, onMakeCv: () -> Unit, onCheckCv: (Long) -> Unit) {
    val id = cv.tailoredId
    when {
        cv.stage == CvStage.NONE -> TextButton(onClick = onMakeCv) {
            Text(stringResource(R.string.saved_make_cv))
        }

        cv.stage == CvStage.FAILED -> TextButton(onClick = onMakeCv) {
            Text(stringResource(R.string.saved_try_again))
        }

        cv.stage == CvStage.READY && id != null -> TextButton(onClick = { onCheckCv(id) }) {
            Text(stringResource(R.string.saved_check_cv))
        }

        cv.stage == CvStage.APPROVED && id != null -> TextButton(onClick = { onCheckCv(id) }) {
            Text(stringResource(R.string.saved_view_cv))
        }
    }
}

/** Where [job] stands: an "Applied 21 Oct" or "Ad closed" chip, or the "Mark applied" button. */
@Composable
private fun StageLine(job: SavedJob, marking: Boolean, onMarkApplied: () -> Unit) {
    when (job.stage) {
        Stage.APPLIED -> StageChip(
            text = job.applied.orEmpty(),
            container = MaterialTheme.colorScheme.surfaceContainerHigh,
            content = MaterialTheme.colorScheme.onSurface,
            icon = R.drawable.ic_check_circle
        )

        Stage.CLOSED -> StageChip(
            text = stringResource(R.string.saved_closed),
            container = JobFinderTheme.colors.warningContainer,
            content = JobFinderTheme.colors.onWarningContainer
        )

        // No side padding: the button's text lines up with the title above it.
        Stage.OPEN -> TextButton(
            onClick = onMarkApplied,
            enabled = !marking,
            contentPadding = PaddingValues(horizontal = 0.dp)
        ) {
            Text(stringResource(R.string.saved_mark_applied))
        }
    }
}

/** A stage as the web's `.saved-stage`: a small rounded tag, an [icon] (in primary) before it. */
@Composable
private fun StageChip(
    text: String,
    container: Color,
    content: Color,
    @DrawableRes icon: Int? = null
) {
    Row(
        modifier =
            Modifier
                .padding(top = 6.dp)
                .background(container, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Text(text = text, color = content, style = MaterialTheme.typography.labelMedium)
    }
}

/** Made-up saved jobs for the previews: one per stage, and two added by hand. */
internal val sampleSaved = listOf(
    SavedJob(
        5,
        15,
        "",
        "Saved 13 Nov",
        0,
        Stage.OPEN,
        null,
        "",
        added = true,
        reading = Reading.READING
    ),
    SavedJob(
        4,
        14,
        "Junior Python fejlesztő",
        "Példa Kft. · Saved 13 Nov",
        0,
        Stage.OPEN,
        null,
        "",
        added = true,
        reading = Reading.FAILED
    ),
    SavedJob(
        3,
        13,
        "Linux rendszergazda",
        "Minta Kft. · Saved 24 Oct",
        4,
        Stage.OPEN,
        null,
        "https://example.com/13",
        CvState(CvStage.READY, tailoredId = 7)
    ),
    SavedJob(
        2,
        12,
        "Rendszergazda (éjszakai műszak, Budaörs, hibrid munkavégzés lehetséges)",
        "Saved 22 Oct",
        -1,
        Stage.APPLIED,
        "Applied 23 Oct",
        "https://example.com/12"
    ),
    SavedJob(
        1,
        11,
        "Helpdesk",
        "Példa Zrt. · Saved 20 Oct",
        0,
        Stage.CLOSED,
        null,
        "https://example.com/11"
    )
)

@Composable
private fun PreviewRows(marking: Boolean = false) {
    JobFinderTheme {
        Surface {
            Column {
                sampleSaved.forEach {
                    SavedRow(it, marking, onOpen = {
                    }, onMarkApplied = {}, onMakeCv = {}, onCheckCv = {})
                }
            }
        }
    }
}

@Preview(name = "Stages")
@Composable
private fun SavedRowPreview() {
    PreviewRows()
}

@Preview(name = "Dark, marking", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SavedRowDarkPreview() {
    PreviewRows(marking = true)
}

@Preview(name = "Big font", fontScale = 2f)
@Composable
private fun SavedRowBigFontPreview() {
    PreviewRows()
}
