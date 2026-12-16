package io.github.tardosakan.jobfinder.ui.cv

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
import io.github.tardosakan.jobfinder.model.TailoredCv
import io.github.tardosakan.jobfinder.model.Zone
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CheckCvScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun mark(zone: Zone) = Mark(
        "experience[0].bullets",
        zone,
        "SIEM ${zone.name}",
        "",
        listOf("New words: SIEM"),
        false
    )

    // A made-up draft: one job whose tasks carry [marks].
    private fun cv(
        status: String = "draft",
        marks: List<Mark> = emptyList(),
        problems: List<String> = emptyList()
    ) = TailoredCv(
        9,
        2,
        status,
        "Junior SOC Analyst",
        "Minta Kft.",
        "https://example.com/ad/2",
        canApprove = problems.isEmpty(),
        problems = problems,
        sections = listOf(
            CvSection(
                "experience",
                "Experience",
                true,
                null,
                listOf(
                    CvItem(
                        "experience[0]",
                        "Helpdesk",
                        "Példa Zrt.",
                        true,
                        listOf(
                            CvField(
                                "experience[0].bullets",
                                "Tasks",
                                FieldKind.LINES,
                                FieldValue.Lines(listOf("Ran the SIEM")),
                                marks = marks
                            )
                        )
                    )
                )
            )
        ),
        other = emptyList()
    )

    private val calls = mutableListOf<String>()

    private fun show(cv: TailoredCv) {
        compose.setScreen {
            CheckCvScreen(
                state = CheckCvUiState(loading = false, cv = cv, open = "experience"),
                onBack = { calls += "back" },
                onToggle = {},
                onEdit = { calls += "edit ${it.path}" },
                onSave = {},
                onDismissEdit = {},
                onRemove = { calls += "remove $it" },
                onConfirm = { calls += "confirm $it" },
                onApprove = { calls += "approve" },
                onOpenAd = { calls += "ad $it" },
                onOpenPdf = { calls += "pdf" },
                onRetry = {}
            )
        }
    }

    @Test
    fun redMarkNamesItsWords() {
        show(cv(marks = listOf(mark(Zone.RED).copy(detail = "Splunk, 2019", notes = emptyList()))))

        compose.onNodeWithText("Splunk, 2019").assertExists()
    }

    @Test
    fun problemsListedAtTop() {
        show(cv(problems = listOf("The CV is 3 pages; at most 2.")))

        compose.onNodeWithText("The CV is 3 pages; at most 2.").assertExists()
        compose.onNodeWithText(text(R.string.cv_approve)).assertIsNotEnabled()
    }

    @Test
    fun yellowMarkHasConfirm() {
        show(cv(marks = listOf(mark(Zone.YELLOW))))

        compose.onNodeWithText("New words: SIEM").assertExists()
        compose.onNodeWithText(text(R.string.check_confirm)).performClick()

        assertEquals(listOf("confirm experience[0].bullets"), calls)
    }

    @Test
    fun redMarkHasNoConfirm() {
        show(cv(marks = listOf(mark(Zone.RED))))

        compose.onNodeWithText("SIEM RED", substring = true).assertExists()
        compose.onNodeWithText(text(R.string.check_confirm)).assertDoesNotExist()
    }

    @Test
    fun readOnlyWhenApproved() {
        show(cv(status = "approved"))

        compose.onNodeWithText(text(R.string.cv_approve)).assertDoesNotExist()
        compose.onNodeWithText("• Ran the SIEM").performClick()
        compose.onNodeWithText(text(R.string.check_open_pdf)).assertExists()
        assertEquals(emptyList<String>(), calls) // the tap edited nothing
    }

    @Test
    fun openAdCallsOnOpen() {
        show(cv())

        compose.onNodeWithText(text(R.string.check_open_ad)).performClick()

        assertEquals(listOf("ad https://example.com/ad/2"), calls)
    }

    @Test
    fun draftFieldTapEdits() {
        show(cv())

        compose.onNodeWithText("• Ran the SIEM").performClick()

        assertEquals(listOf("edit experience[0].bullets"), calls)
    }
}
