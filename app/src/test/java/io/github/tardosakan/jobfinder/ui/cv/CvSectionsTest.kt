package io.github.tardosakan.jobfinder.ui.cv

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.CvField
import io.github.tardosakan.jobfinder.model.CvItem
import io.github.tardosakan.jobfinder.model.CvSection
import io.github.tardosakan.jobfinder.model.FieldKind
import io.github.tardosakan.jobfinder.model.FieldValue
import io.github.tardosakan.jobfinder.model.Mark
import io.github.tardosakan.jobfinder.model.Zone
import io.github.tardosakan.jobfinder.ui.isHeading
import io.github.tardosakan.jobfinder.ui.plural
import io.github.tardosakan.jobfinder.ui.saysState
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CvSectionsTest {
    @get:Rule val compose = createComposeRule()

    private fun field(
        path: String,
        value: String,
        flag: String? = null,
        marks: List<Mark> = emptyList()
    ) = CvField(
        path,
        "Label $path",
        FieldKind.TEXT,
        FieldValue.Text(value),
        flag = flag,
        marks = marks
    )

    private fun mark(zone: Zone) =
        Mark("experience[0].bullets", zone, "SIEM", "", emptyList(), false)

    // A made-up CV: two jobs, one skill.
    private fun sections(jobMarks: List<Mark> = emptyList(), skillFlag: String? = null) = listOf(
        CvSection(
            "experience",
            "Experience",
            removable = true,
            flag = null,
            items = listOf(
                CvItem(
                    "experience[0]",
                    "Helpdesk",
                    "",
                    true,
                    listOf(field("experience[0].title", "Helpdesk", marks = jobMarks))
                ),
                CvItem(
                    "experience[1]",
                    "Intern",
                    "",
                    true,
                    listOf(field("experience[1].title", "Intern"))
                )
            )
        ),
        CvSection(
            "skills",
            "Skills",
            removable = true,
            flag = null,
            items = listOf(
                CvItem(
                    "skills[0]",
                    "",
                    "",
                    true,
                    listOf(field("skills[0].name", "Linux", flag = skillFlag))
                )
            )
        )
    )

    private fun show(sections: List<CvSection>) {
        compose.setScreen {
            var open by remember { mutableStateOf<String?>(null) }
            CvSections(
                sections,
                open = open,
                onToggle = { open = if (open == it) null else it }
            ) { item -> item.fields.forEach { Text(it.label) } }
        }
    }

    @Test
    fun allClosedAtFirst() {
        show(sections())

        compose.onNodeWithText("Experience").assertExists()
        compose.onNodeWithText(plural(R.plurals.cv_count_experience, 2)).assertExists()
        compose.onNodeWithText("Label experience[0].title").assertDoesNotExist()
    }

    @Test
    fun tapOpensOneClosesOther() {
        show(sections())

        compose.onNodeWithText("Experience").performClick()
        compose.onNodeWithText("Label experience[0].title").assertExists()

        compose.onNodeWithText("Skills").performClick()
        compose.onNodeWithText("Label skills[0].name").assertExists()
        compose.onNodeWithText("Label experience[0].title").assertDoesNotExist()
    }

    @Test
    fun flagShowsOnClosedSection() {
        show(sections(skillFlag = "Check the level"))

        compose.onNodeWithContentDescription(text(R.string.cv_section_check)).assertExists()
    }

    @Test
    fun redBeatsYellowOnClosedSection() {
        show(sections(jobMarks = listOf(mark(Zone.YELLOW), mark(Zone.RED))))

        compose.onNodeWithContentDescription(text(R.string.cv_section_blocked)).assertExists()
        compose.onNodeWithContentDescription(text(R.string.cv_section_confirm)).assertDoesNotExist()
    }

    @Test
    fun linesEditorSplitsOnNewlines() {
        assertEquals(listOf("a", "b"), linesOf("a\n\n b "))
    }

    @Test
    fun summaryOfAOneRecordSectionIsItsText() {
        val contact = CvSection(
            "contact",
            "Contact",
            false,
            null,
            listOf(
                CvItem(
                    "",
                    "",
                    "",
                    false,
                    listOf(
                        field(
                            "contact.name",
                            "Teszt Elek " + "x".repeat(60)
                        )
                    )
                )
            )
        )
        val summary = sectionSummaryText(contact, countText = { "" })
        assertEquals(40, summary.length)
        assertEquals("Teszt Elek", summary.take(10))
    }

    @Test
    fun sectionTitleIsAHeadingThatSaysOpenOrClosed() {
        show(sections())

        compose.onNodeWithText("Experience").assert(isHeading)
        compose.onNodeWithText("Experience").assert(saysState(text(R.string.cv_section_closed)))
        compose.onNodeWithText("Experience").performClick()
        compose.onNodeWithText("Experience").assert(saysState(text(R.string.cv_section_opened)))
    }
}
