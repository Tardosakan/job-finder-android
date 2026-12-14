package io.github.tardosakan.jobfinder.ui.saved

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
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
import io.github.tardosakan.jobfinder.model.ApplyRoute
import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.CvState
import io.github.tardosakan.jobfinder.model.Reading
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * One row of the Saved list, tidied (the author's pick, 2026-11-19): the title, the meta
 * line and one status label at the left, then at most one main button, then ⋮ for the rest.
 * A tap on the text: [onOpen]. The buttons sit outside that tap area, so a tap on a waiting
 * (disabled) button never opens the ad.
 *
 * The status: where the job stands (applied, ad closed, the ad being read or unread) or,
 * for an open job, its CV's stage. The main button is the next step: Check CV ([onCheckCv]
 * with the CV's id), Apply once the CV is approved ([onApply]: the Apply screen), Make CV
 * or Try again ([onMakeCv]), or Try again after a failed read ([onReadAgain]). Under ⋮:
 * Mark applied for every open job ([onMarkApplied]; while [marking], it waits, disabled),
 * View CV, for a job added by hand Edit ([onEditHeading], from [HeadingDialog]), and
 * Remove ([onRemove], after a confirm; not for an applied job). No ⋮ when there is nothing
 * in it.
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
    onRemove: () -> Unit = {},
    onApply: () -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.weight(1f).clickable(onClick = onOpen).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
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
            StatusLabel(job)
        }
        MainButton(job, onApply, onMakeCv, onCheckCv, onReadAgain)
        RowMenu(job, marking, onMarkApplied, onCheckCv, onEditHeading, onRemove)
    }
}

/** The CV is approved (or sent): its next step is applying. */
private fun SavedJob.cvDone(): Boolean = cv.stage == CvStage.APPROVED || cv.stage == CvStage.SENT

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

/** Where [job] stands, in one label: its stage, the ad's reading, or its CV's stage. */
@Composable
private fun StatusLabel(job: SavedJob) {
    val colors = MaterialTheme.colorScheme
    val quiet = colors.surfaceContainerHigh
    when {
        job.stage == Stage.APPLIED ->
            StageChip(job.applied.orEmpty(), quiet, colors.onSurface, R.drawable.ic_check_circle)

        job.reading == Reading.READING ->
            StageChip(
                stringResource(R.string.saved_reading),
                quiet,
                colors.onSurfaceVariant,
                R.drawable.ic_schedule
            )

        job.reading == Reading.FAILED ->
            StageChip(
                stringResource(R.string.saved_unread),
                colors.errorContainer,
                colors.onErrorContainer
            )

        job.stage == Stage.CLOSED ->
            StageChip(
                stringResource(R.string.saved_closed),
                JobFinderTheme.colors.warningContainer,
                JobFinderTheme.colors.onWarningContainer
            )

        else -> when (job.cv.stage) {
            CvStage.NONE -> StageChip(
                stringResource(R.string.saved_cv_none),
                quiet,
                colors.onSurfaceVariant
            )

            CvStage.MAKING, CvStage.RENDERING ->
                StageChip(
                    stringResource(R.string.saved_cv_making),
                    quiet,
                    colors.onSurfaceVariant,
                    R.drawable.ic_schedule
                )

            CvStage.READY ->
                StageChip(
                    stringResource(R.string.saved_cv_ready),
                    colors.primaryContainer,
                    colors.onPrimaryContainer
                )

            CvStage.APPROVED, CvStage.SENT ->
                StageChip(
                    stringResource(R.string.saved_cv_approved),
                    quiet,
                    colors.onSurface,
                    R.drawable.ic_check_circle
                )

            CvStage.FAILED ->
                StageChip(
                    job.cv.text?.let { stringResource(R.string.saved_cv_failed_why, it) }
                        ?: stringResource(R.string.saved_cv_failed),
                    colors.errorContainer,
                    colors.onErrorContainer
                )
        }
    }
}

/** The row's one next step (see [SavedRow]); none while the CV is made or the ad is read. */
@Composable
private fun MainButton(
    job: SavedJob,
    onApply: () -> Unit,
    onMakeCv: () -> Unit,
    onCheckCv: (Long) -> Unit,
    onReadAgain: () -> Unit
) {
    val id = job.cv.tailoredId
    when {
        job.reading == Reading.FAILED -> FilledTonalButton(onClick = onReadAgain) {
            Text(stringResource(R.string.saved_read_again))
        }

        job.reading == Reading.READING || job.stage != Stage.OPEN -> Unit

        job.cv.stage == CvStage.READY && id != null -> Button(onClick = { onCheckCv(id) }) {
            Text(stringResource(R.string.saved_check_cv))
        }

        job.readyToApply() -> Button(onClick = onApply) {
            Text(stringResource(R.string.apply_title))
        }

        job.cv.stage == CvStage.NONE -> FilledTonalButton(onClick = onMakeCv) {
            Text(stringResource(R.string.saved_make_cv))
        }

        job.cv.stage == CvStage.FAILED -> FilledTonalButton(onClick = onMakeCv) {
            Text(stringResource(R.string.saved_try_again))
        }
    }
}

/**
 * The row's ⋮ and its menu: Mark applied (any open job: Apply's own screen asks too, but
 * an application sent another way is marked here), View CV (once
 * approved), for an added job Edit (opens [HeadingDialog]), and Remove for every job not
 * applied (asks first, in words for a found or an added job; once applied the server would
 * refuse). Nothing at all when the menu would be empty.
 */
@Composable
private fun RowMenu(
    job: SavedJob,
    marking: Boolean,
    onMarkApplied: () -> Unit,
    onCheckCv: (Long) -> Unit,
    onEditHeading: (String, String) -> Unit,
    onRemove: () -> Unit
) {
    val mark = job.stage == Stage.OPEN
    val cvId = job.cv.tailoredId.takeIf { job.cvDone() }
    val remove = job.stage != Stage.APPLIED
    var open by remember { mutableStateOf(false) }
    // Saveable: turning the phone keeps a dialog open (each row keyed by its decision id).
    var editing by rememberSaveable { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    if (!mark && cvId == null && !job.added && !remove) return
    Box {
        IconButton(onClick = { open = true }) {
            Icon(
                painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.saved_more)
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (mark) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.saved_mark_applied)) },
                    enabled = !marking,
                    onClick = {
                        open = false
                        onMarkApplied()
                    }
                )
            }
            if (cvId != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.saved_view_cv)) },
                    onClick = {
                        open = false
                        onCheckCv(cvId)
                    }
                )
            }
            if (job.added) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.saved_edit)) },
                    onClick = {
                        open = false
                        editing = true
                    }
                )
            }
            if (remove) {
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
        // A found job leaves Saved (its like becomes a pass); an added one is deleted whole.
        val ask =
            if (job.added) R.string.saved_remove_confirm else R.string.saved_remove_found_confirm
        AlertDialog(
            onDismissRequest = { confirming = false },
            text = { Text(stringResource(ask)) },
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
        6,
        16,
        "Rendszergazda",
        "Minta Kft. · Saved 25 Oct",
        3,
        Stage.OPEN,
        null,
        "https://example.com/16",
        CvState(CvStage.APPROVED, tailoredId = 8),
        route = ApplyRoute.EMAIL
    ),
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
