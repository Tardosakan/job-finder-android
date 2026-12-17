package io.github.tardosakan.jobfinder.ui.detail

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.sampleJobDetail
import io.github.tardosakan.jobfinder.model.JobDetail
import io.github.tardosakan.jobfinder.model.Swipe
import io.github.tardosakan.jobfinder.navigation.sharedTitle
import io.github.tardosakan.jobfinder.ui.SkeletonJob
import io.github.tardosakan.jobfinder.ui.feed.scoreColor
import io.github.tardosakan.jobfinder.ui.feed.signOf
import io.github.tardosakan.jobfinder.ui.feed.signed
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import io.github.tardosakan.jobfinder.ui.theme.JobFinderType

/**
 * One job's detail for [state], as the web app's detail view: a top bar with Back, then the
 * job's score, facts, salary, tasks, requirements and "Why this score" and a button to the
 * ad, scrolling. [onRetry] loads it again after a failed load. A loaded job has a bar at the
 * bottom when [canDecide]: "Not for me" and "Interested" go to [onDecide]. A job applied to
 * shows what to know when the company calls instead of "Why it's here": the date, "In
 * short", and a button that gives the sent CV's id to [onViewCv].
 */
@OptIn(ExperimentalMaterial3Api::class) // TopAppBar
@Composable
fun JobDetailScreen(
    state: JobDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onDecide: (Swipe) -> Unit,
    modifier: Modifier = Modifier,
    canDecide: Boolean = true,
    onViewCv: (Long) -> Unit = {},
    known: KnownTitle? = null
) {
    // Opens a link in the phone's browser.
    val uriHandler = LocalUriHandler.current
    val job = (state as? JobDetailUiState.Ready)?.job
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { if (job != null) Text(job.site) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.detail_back)
                        )
                    }
                }
            )
        },
        // Only for a job that loaded (no deciding what you can't see), and only while the
        // Feed can take the decision.
        bottomBar = { if (job != null && canDecide) DecisionBar(onDecide) }
    ) { padding ->
        when (state) {
            JobDetailUiState.Loading -> Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // The title the Feed showed, where Head will draw it: it flies here at once.
                if (known != null) {
                    Text(
                        text = known.title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.sharedTitle(known.id)
                    )
                }
                SkeletonJob(Modifier.fillMaxWidth())
                Text(stringResource(R.string.detail_loading))
            }

            is JobDetailUiState.Error -> Centered(padding) {
                when (state.problem) {
                    // Gone: trying again can't help, so no button.
                    DetailProblem.Gone -> Text(stringResource(R.string.detail_gone))

                    DetailProblem.LoadFailed -> {
                        Text(stringResource(R.string.detail_error))
                        Button(onClick = onRetry) { Text(stringResource(R.string.detail_retry)) }
                    }
                }
            }

            is JobDetailUiState.Ready -> JobDetailBody(
                job = state.job,
                contentPadding = padding,
                onOpenAd = { uriHandler.openUri(state.job.url) },
                onViewCv = onViewCv
            )
        }
    }
}

/** "Not for me" and "Interested", side by side, equal width (the web's decision bar). */
@Composable
private fun DecisionBar(onDecide: (Swipe) -> Unit) {
    BottomAppBar {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = { onDecide(Swipe.PASS) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.detail_pass))
            }
            Button(onClick = { onDecide(Swipe.LIKE) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.detail_like))
            }
        }
    }
}

/** A message (and a button) in the middle of the screen, for loading and errors. */
@Composable
private fun Centered(padding: PaddingValues, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        content()
    }
}

/** The job itself, scrolling. No maxLines anywhere: long texts wrap, never cut off. */
@Composable
private fun JobDetailBody(
    job: JobDetail,
    contentPadding: PaddingValues,
    onOpenAd: () -> Unit,
    onViewCv: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Head(job) }
        val inShort = listOfNotNull(job.applied?.company, job.applied?.job)
        if (inShort.isNotEmpty()) {
            section(R.string.detail_in_short)
            items(inShort) { text -> Padded { Text(text) } }
        }
        section(R.string.detail_key_tasks)
        if (job.keyTasks.isEmpty()) {
            item { Note(stringResource(R.string.detail_not_read)) }
        } else {
            items(job.keyTasks) { task -> Padded { Text("• $task") } }
        }
        section(R.string.detail_requirements)
        items(job.requirements) { requirement ->
            Padded {
                Column {
                    Text(
                        text = requirement.label,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(requirement.text)
                }
            }
        }
        if (job.applied == null) {
            section(R.string.detail_why)
            if (job.reasons.isEmpty()) {
                item { Note(stringResource(R.string.detail_no_reasons)) }
            } else {
                // The words only: the weights are the ranking's own business.
                items(job.reasons) { reason ->
                    ReasonLine(reason.text, scoreColor(reason.sign))
                }
            }
        }
        job.applied?.tailoredId?.let { id ->
            item {
                Padded {
                    FilledTonalButton(
                        onClick = { onViewCv(id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.detail_sent_cv))
                    }
                }
            }
        }
        // A job added by hand without a link has no ad to open.
        if (job.url.isNotBlank()) {
            item {
                Padded {
                    OutlinedButton(onClick = onOpenAd, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.detail_open_ad, job.site))
                    }
                }
            }
        }
    }
}

/**
 * A job's title the Feed already showed: the detail draws it while the job loads, so the
 * title can fly from the Feed on a first open (sharedTitle()).
 */
data class KnownTitle(val id: Long, val title: String)

/** The title and company, the facts and the salary. */
@Composable
private fun Head(job: JobDetail) {
    Padded {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                // An added job not read yet has no title: the Saved row's words.
                text = job.title.ifBlank { stringResource(R.string.saved_added_job) },
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.sharedTitle(job.id)
            )
            if (job.company != null) {
                Text(text = job.company, style = MaterialTheme.typography.titleSmall)
            }
            job.applied?.let {
                Text(
                    text = it.applied,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            for (fact in job.facts) {
                Text(
                    text = fact.text,
                    // The one fact to check before saying yes (remote, from where?).
                    color = if (fact.warn) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            // The first line is the figure, the rest says what it is.
            job.salary.forEachIndexed { index, line ->
                if (index == 0) {
                    Text(text = line, style = JobFinderType.salary)
                } else {
                    Text(
                        text = line,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

/** A section's heading, as one list item. */
private fun LazyListScope.section(@StringRes title: Int) {
    item {
        Padded {
            Text(
                text = stringResource(title),
                modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

/** A "Why this score" line: the reason on the left, its weight on the right. */
@Composable
private fun ReasonLine(text: String, color: Color) {
    Padded {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // The reason's sign as a coloured dot: up in blue, down in orange.
            Box(Modifier.size(8.dp).background(color, CircleShape))
            Text(text = text, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun Note(text: String) {
    Padded { Text(text = text, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

/** The screen's side margins. */
@Composable
private fun Padded(content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) { content() }
}

@Composable
private fun PreviewDetail(state: JobDetailUiState) {
    JobFinderTheme { JobDetailScreen(state, onBack = {}, onRetry = {}, onDecide = {}) }
}

@Preview(name = "Ready", showSystemUi = true)
@Composable
private fun JobDetailPreview() {
    PreviewDetail(JobDetailUiState.Ready(sampleJobDetail))
}

@Preview(name = "Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun JobDetailDarkPreview() {
    PreviewDetail(JobDetailUiState.Ready(sampleJobDetail))
}

@Preview(name = "Not read", showSystemUi = true)
@Composable
private fun JobDetailNotReadPreview() {
    PreviewDetail(
        JobDetailUiState.Ready(
            sampleJobDetail.copy(
                score = 0,
                keyTasks = emptyList(),
                reasons = emptyList(),
                salary = listOf("Salary not posted")
            )
        )
    )
}

@Preview(name = "Long, big font", showSystemUi = true, fontScale = 2f)
@Composable
private fun JobDetailLongPreview() {
    PreviewDetail(
        JobDetailUiState.Ready(
            sampleJobDetail.copy(
                title = "Gyakornok – szoftverfejlesztés és tesztautomatizálás, részmunkaidőben is",
                company = "Kitalált Nagyon Hosszú Nevű Szolgáltató Korlátolt Felelősségű Társaság"
            )
        )
    )
}

@Preview(name = "Loading")
@Composable
private fun JobDetailLoadingPreview() {
    PreviewDetail(JobDetailUiState.Loading)
}

@Preview(name = "Gone")
@Composable
private fun JobDetailGonePreview() {
    PreviewDetail(JobDetailUiState.Error(DetailProblem.Gone))
}

@Preview(name = "Error")
@Composable
private fun JobDetailErrorPreview() {
    PreviewDetail(JobDetailUiState.Error(DetailProblem.LoadFailed))
}
