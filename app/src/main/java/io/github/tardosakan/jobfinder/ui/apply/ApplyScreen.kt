package io.github.tardosakan.jobfinder.ui.apply

import android.content.ClipData
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.ApplyKit
import io.github.tardosakan.jobfinder.model.ApplyRoute
import io.github.tardosakan.jobfinder.model.KitField
import io.github.tardosakan.jobfinder.ui.ChoiceSwitch
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.feed.Problem
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How long a Copy button says "Copied". */
internal const val COPIED_MS = 2_000L

/**
 * The Apply screen of one job for [state]: the top bar ("Apply", the job's [title] under it;
 * Back: [onBack]); the route as Email | Quick apply | Form (a tap gives the route to
 * [onRoute]; "Let the app pick" gives it `null`, only when the route was picked by hand)
 * with a line on what it means; the route's main button ([onApply]: Write the email, or
 * Open the apply page) and for Form "Download CV" ([onDownload]); Your answers, each with
 * a Copy button (to the clipboard, here: no ViewModel needed); last, Mark applied
 * ([onMarkApplied]). Without an approved CV a line says to approve it first, and the
 * buttons wait. "Did you apply?" shows while [ApplyUiState.askApplied]: Yes marks it
 * applied, Not yet calls [onNotYet]. The notice shows as a snackbar; [onNoticeShown] hears
 * when it went. A failed load offers Try again ([onRetry]).
 */
@Composable
fun ApplyScreen(
    state: ApplyUiState,
    title: String,
    onBack: () -> Unit,
    onRoute: (ApplyRoute?) -> Unit,
    onApply: () -> Unit,
    onDownload: () -> Unit,
    onMarkApplied: () -> Unit,
    onNotYet: () -> Unit,
    onNoticeShown: (ApplyNotice) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbar = remember { SnackbarHostState() }
    val notice = state.notice
    // Looked up here: stringResource only works while drawing, not inside the effect.
    val noticeText = notice?.let { stringResource(applyNoticeRes(it)) }
    LaunchedEffect(notice) {
        if (notice == null || noticeText == null) return@LaunchedEffect
        snackbar.showSnackbar(noticeText)
        onNoticeShown(notice)
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title = stringResource(R.string.apply_title),
                sub = title.ifBlank { null },
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { contentPadding ->
        val kit = state.kit
        if (kit == null) {
            NoKit(state.problem, onRetry, Modifier.padding(contentPadding))
            return@Scaffold
        }
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(contentPadding)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RoutePart(kit, state.busy, onRoute)
            MainAction(kit, state.busy, onApply, onDownload)
            if (kit.fields.isNotEmpty()) Answers(kit.fields)
            OutlinedButton(
                onClick = onMarkApplied,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text(stringResource(R.string.saved_mark_applied))
            }
        }
    }
    if (state.askApplied) {
        AlertDialog(
            onDismissRequest = onNotYet,
            text = { Text(stringResource(R.string.apply_did_you_apply)) },
            confirmButton = {
                TextButton(onClick = onMarkApplied) { Text(stringResource(R.string.apply_yes)) }
            },
            dismissButton = {
                TextButton(onClick = onNotYet) { Text(stringResource(R.string.apply_not_yet)) }
            }
        )
    }
}

/** While the kit loads: a spinner; when it can't: why, and Try again (not for no server). */
@Composable
private fun NoKit(problem: Problem?, onRetry: () -> Unit, modifier: Modifier) {
    Box(modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        when (problem) {
            null -> CircularProgressIndicator()

            Problem.NoServer -> Text(stringResource(R.string.feed_no_server))

            Problem.LoadFailed -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.apply_load_failed))
                TextButton(onClick = onRetry) { Text(stringResource(R.string.saved_try_again)) }
            }
        }
    }
}

/** The three routes, the hand-picked one's "Let the app pick", and what the route means. */
@Composable
private fun RoutePart(kit: ApplyKit, busy: Boolean, onRoute: (ApplyRoute?) -> Unit) {
    ChoiceSwitch(
        choices = ApplyRoute.entries,
        selected = kit.route,
        icon = { null },
        label = { stringResource(it.label()) },
        // The same route again changes nothing; a tap while one is saved waits.
        onSelect = { if (it != kit.route && !busy) onRoute(it) },
        modifier = Modifier.fillMaxWidth()
    )
    Text(
        stringResource(kit.route.hint()),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (kit.chosen) {
        TextButton(onClick = { onRoute(null) }, enabled = !busy) {
            Text(stringResource(R.string.apply_let_app_pick))
        }
    }
}

/**
 * The route's main button, and why it waits when it does: no approved CV, no address to
 * email, no apply page. For Form also Download CV; for Quick apply where the CV goes.
 */
@Composable
private fun MainAction(kit: ApplyKit, busy: Boolean, onApply: () -> Unit, onDownload: () -> Unit) {
    val missing = when {
        !kit.hasCv -> R.string.apply_approve_first
        kit.route == ApplyRoute.EMAIL && kit.email == null -> R.string.apply_no_email
        kit.route != ApplyRoute.EMAIL && kit.url.isBlank() -> R.string.apply_no_link
        else -> null
    }
    if (missing != null) {
        Text(
            stringResource(missing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
    }
    Button(
        onClick = onApply,
        enabled = missing == null && !busy,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            stringResource(
                if (kit.route ==
                    ApplyRoute.EMAIL
                ) {
                    R.string.apply_write_email
                } else {
                    R.string.apply_open_page
                }
            )
        )
    }
    if (kit.route == ApplyRoute.QUICK) {
        Text(
            stringResource(R.string.apply_quick_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (kit.route == ApplyRoute.FORM) {
        OutlinedButton(
            onClick = onDownload,
            enabled = kit.hasCv && !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.apply_download_cv))
        }
    }
}

/**
 * Your answers: each field's label, its value and a Copy button. A copied one says
 * "Copied" for [COPIED_MS] (Android 13+ also shows its own clipboard preview).
 */
@Composable
private fun Answers(fields: List<KitField>) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(copied) {
        if (copied == null) return@LaunchedEffect
        delay(COPIED_MS)
        copied = null
    }
    Text(
        stringResource(R.string.apply_answers),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 8.dp).semantics { heading() }
    )
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.surfaceContainerLow,
                    RoundedCornerShape(12.dp)
                )
                .padding(vertical = 4.dp)
    ) {
        fields.forEach { field ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    Text(
                        field.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (field.headline.isNotEmpty()) {
                        Text(field.headline, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        field.value,
                        style =
                            if (field.headline.isNotEmpty()) {
                                MaterialTheme.typography.bodySmall
                            } else {
                                MaterialTheme.typography.bodyMedium
                            }
                    )
                    listOf(field.note, field.reference).filter { it.isNotEmpty() }.forEach {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val copyLabel = stringResource(R.string.apply_copy_field, field.label)
                TextButton(
                    onClick = {
                        scope.launch {
                            clipboard.setClipEntry(
                                ClipEntry(ClipData.newPlainText(field.label, field.value))
                            )
                        }
                        copied = field.key
                    },
                    // TalkBack says which answer: "Copy Phone", not just "Copy".
                    modifier = Modifier.semantics { contentDescription = copyLabel }
                ) {
                    Text(
                        stringResource(
                            if (copied == field.key) R.string.apply_copied else R.string.apply_copy
                        )
                    )
                }
            }
        }
    }
}

@StringRes
fun ApplyRoute.label(): Int = when (this) {
    ApplyRoute.EMAIL -> R.string.apply_route_email
    ApplyRoute.QUICK -> R.string.apply_route_quick
    ApplyRoute.FORM -> R.string.apply_route_form
}

@StringRes
private fun ApplyRoute.hint(): Int = when (this) {
    ApplyRoute.EMAIL -> R.string.apply_hint_email
    ApplyRoute.QUICK -> R.string.apply_hint_quick
    ApplyRoute.FORM -> R.string.apply_hint_form
}

/** The snackbar's text for [notice]. */
@StringRes
fun applyNoticeRes(notice: ApplyNotice): Int = when (notice) {
    ApplyNotice.Downloaded -> R.string.apply_downloaded
    ApplyNotice.CvFailed -> R.string.apply_cv_failed
    ApplyNotice.RouteFailed -> R.string.apply_route_failed
    ApplyNotice.MarkFailed -> R.string.apply_mark_failed
    ApplyNotice.NoApp -> R.string.apply_no_app
}

/** A made-up kit for the previews and tests: a form, chosen by hand, with three answers. */
internal val sampleKit = ApplyKit(
    decisionId = 11,
    route = ApplyRoute.FORM,
    chosen = true,
    url = "https://example.com/apply/11",
    email = null,
    subject = "Rendszergazda – Minta Péter",
    body = "Tisztelt Hölgyem / Uram!",
    tailoredId = 5,
    pdfName = "CV_Minta_Kft_Rendszergazda.pdf",
    fields = listOf(
        KitField("name", "Name", "Minta Péter"),
        KitField("phone", "Phone", "+36 30 123 4567"),
        KitField(
            "salary",
            "Expected salary",
            "700 000 Ft bruttó/hó",
            "Pályakezdő becslés a KSH-átlagból",
            headline = "≈ 470 000 Ft nettó/hó",
            reference = "KSH 2025, rendszergazda: 937 570 Ft (30 év alatt: 711 002 Ft)"
        )
    )
)

@Composable
private fun PreviewApply(state: ApplyUiState) {
    JobFinderTheme {
        Surface {
            ApplyScreen(
                state,
                title = "Rendszergazda",
                onBack = {},
                onRoute = {},
                onApply = {},
                onDownload = {},
                onMarkApplied = {},
                onNotYet = {},
                onNoticeShown = {},
                onRetry = {}
            )
        }
    }
}

@Preview(name = "Form", showSystemUi = true)
@Composable
private fun ApplyScreenPreview() {
    PreviewApply(ApplyUiState(sampleKit))
}

@Preview(name = "Dark, email", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ApplyScreenDarkPreview() {
    PreviewApply(
        ApplyUiState(sampleKit.copy(route = ApplyRoute.EMAIL, email = "hr@example.com"))
    )
}

@Preview(name = "No approved CV", fontScale = 2f)
@Composable
private fun ApplyScreenNoCvPreview() {
    PreviewApply(ApplyUiState(sampleKit.copy(body = "", tailoredId = null, pdfName = null)))
}
