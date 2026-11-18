package io.github.tardosakan.jobfinder.ui.cv

import androidx.annotation.PluralsRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.CvItem
import io.github.tardosakan.jobfinder.model.CvSection
import io.github.tardosakan.jobfinder.model.FieldValue
import io.github.tardosakan.jobfinder.model.Zone

/** How long a one-record section's summary line may be. */
private const val SUMMARY_LENGTH = 40

/**
 * A CV's [sections] as cards that open one at a time: [open] is the open section's name
 * (`null`: all closed), a tap on a card's head gives its name to [onToggle]. A closed card
 * shows its title, a short summary and a mark when something inside needs a look: 🔴 a
 * mark that blocks approval, 🟡 one to confirm, ⚠ a field the reading was unsure of. An
 * open card draws each item with [item], then [footer]. The master CV and the check screen
 * both use it.
 */
@Composable
fun CvSections(
    sections: List<CvSection>,
    open: String?,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable (CvSection) -> Unit = {},
    item: @Composable (CvItem) -> Unit
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (section in sections) {
            val isOpen = section.name == open
            Card(Modifier.fillMaxWidth()) {
                val state = stringResource(
                    if (isOpen) R.string.cv_section_opened else R.string.cv_section_closed
                )
                val action = stringResource(
                    if (isOpen) {
                        R.string.cv_section_close_action
                    } else {
                        R.string.cv_section_open_action
                    }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // TalkBack: "Experience, heading, Closed, double-tap to open".
                        .semantics {
                            heading()
                            stateDescription = state
                        }
                        .clickable(onClickLabel = action) { onToggle(section.name) }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(section.title, style = MaterialTheme.typography.titleSmall)
                        if (!isOpen) {
                            Text(
                                sectionSummary(section),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    SectionMark(section)
                    Icon(
                        painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        modifier = Modifier.rotate(if (isOpen) 90f else 0f)
                    )
                }
                AnimatedVisibility(isOpen) {
                    Column(
                        Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        section.items.forEach { item(it) }
                        footer(section)
                    }
                }
            }
        }
    }
}

/** What most needs a look in [section]: red beats yellow beats an unsure field. */
enum class SectionAlert { BLOCKED, CONFIRM, CHECK }

fun sectionAlert(section: CvSection): SectionAlert? {
    val marks = section.items.flatMap { item -> item.marks + item.fields.flatMap { it.marks } }
        .filterNot { it.confirmed && it.zone == Zone.YELLOW }
    return when {
        marks.any { it.zone == Zone.RED } -> SectionAlert.BLOCKED

        marks.any { it.zone == Zone.YELLOW } -> SectionAlert.CONFIRM

        section.flag != null || section.items.any { item -> item.fields.any { it.flag != null } } ->
            SectionAlert.CHECK

        else -> null
    }
}

@Composable
private fun SectionMark(section: CvSection) {
    val alert = sectionAlert(section) ?: return
    val (icon, tint, words) = when (alert) {
        SectionAlert.BLOCKED -> Triple(
            R.drawable.ic_error,
            MaterialTheme.colorScheme.error,
            R.string.cv_section_blocked
        )

        SectionAlert.CONFIRM -> Triple(
            R.drawable.ic_warning,
            MaterialTheme.colorScheme.tertiary,
            R.string.cv_section_confirm
        )

        SectionAlert.CHECK -> Triple(
            R.drawable.ic_warning,
            MaterialTheme.colorScheme.tertiary,
            R.string.cv_section_check
        )
    }
    Icon(painterResource(icon), stringResource(words), Modifier.size(20.dp), tint = tint)
}

/** A closed section's line: "3 jobs", or a one-record section's own text. */
@Composable
fun sectionSummary(section: CvSection): String {
    val res = countRes(section.name)
    val count = section.items.size
    val counted = pluralStringResource(res, count, count)
    return sectionSummaryText(section) { counted }
}

/**
 * [section]'s summary: for a one-record section (contact, goal, summary) its first filled
 * field, cut to [SUMMARY_LENGTH] characters; otherwise [countText] ("3 jobs").
 */
fun sectionSummaryText(section: CvSection, countText: () -> String): String {
    val single = section.items.singleOrNull()?.takeIf { it.path.isEmpty() }
        ?: return countText()
    val text = single.fields.firstNotNullOfOrNull { field ->
        when (val value = field.value) {
            is FieldValue.Text -> value.text.takeIf { it.isNotBlank() }
            is FieldValue.Lines -> value.lines.firstOrNull()
            else -> null
        }
    }.orEmpty().trim()
    return if (text.length > SUMMARY_LENGTH) text.take(SUMMARY_LENGTH - 1) + "…" else text
}

@PluralsRes
private fun countRes(section: String): Int = when (section) {
    "experience" -> R.plurals.cv_count_experience
    "education" -> R.plurals.cv_count_education
    "skills" -> R.plurals.cv_count_skills
    "languages" -> R.plurals.cv_count_languages
    "projects" -> R.plurals.cv_count_projects
    "qualifications" -> R.plurals.cv_count_qualifications
    else -> R.plurals.cv_count_items
}

/** A lines editor's text as its entries: one per line, trimmed, empty lines dropped. */
fun linesOf(text: String): List<String> = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
