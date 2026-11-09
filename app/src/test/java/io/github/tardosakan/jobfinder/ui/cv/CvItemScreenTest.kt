package io.github.tardosakan.jobfinder.ui.cv

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.CvField
import io.github.tardosakan.jobfinder.model.FieldKind
import io.github.tardosakan.jobfinder.model.FieldValue
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CvItemScreenTest {
    @get:Rule val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private val job = CvItemUiState(
        title = "Experience",
        fields = listOf(
            CvField(
                "experience[0].title",
                "Job title",
                FieldKind.TEXT,
                FieldValue.Text("Helpdesk")
            ),
            CvField(
                "experience[0].tasks",
                "Tasks",
                FieldKind.LINES,
                FieldValue.Lines(listOf("Tickets"))
            ),
            CvField(
                "experience[0].current",
                "I work here now",
                FieldKind.CHECK,
                FieldValue.Check(true)
            )
        ),
        texts = mapOf("experience[0].title" to "Helpdesk", "experience[0].tasks" to "Tickets"),
        checks = mapOf("experience[0].current" to true),
        canRemove = true
    )

    private fun show(state: CvItemUiState) {
        compose.setScreen {
            CvItemScreen(
                state = state,
                onText = { path, value -> calls += "text $path $value" },
                onCheck = { path, on -> calls += "check $path $on" },
                onSave = { calls += "save" },
                onCancel = { calls += "cancel" },
                onRemove = { calls += "remove" }
            )
        }
    }

    @Test
    fun everyFieldShowsAndTypingSendsIt() {
        show(job)

        compose.onNodeWithText("Job title").assertExists()
        compose.onNodeWithText("I work here now").assertExists()
        compose.onNodeWithText("Helpdesk").performTextReplacement("Sysadmin")

        assertEquals(listOf("text experience[0].title Sysadmin"), calls)
    }

    @Test
    fun saveAndCancel() {
        show(job)

        compose.onNodeWithText(text(R.string.cv_save)).performClick()
        compose.onNodeWithText(text(R.string.cv_cancel)).performClick()

        assertEquals(listOf("save", "cancel"), calls)
    }

    @Test
    fun removeAsksFirst() {
        show(job)

        compose.onNodeWithText(text(R.string.cv_remove)).performClick()
        assertEquals(emptyList<String>(), calls)
        compose.onNodeWithText(text(R.string.cv_remove_ask)).assertExists()
        compose.onNodeWithText(text(R.string.cv_remove_confirm)).performClick()

        assertEquals(listOf("remove"), calls)
    }

    @Test
    fun aNewItemHasNoRemove() {
        show(job.copy(canRemove = false))
        compose.onNodeWithText(text(R.string.cv_remove)).assertDoesNotExist()
    }

    @Test
    fun theServersRefusalShows() {
        show(job.copy(error = "Job title: this can't be empty."))
        compose.onNodeWithText("Job title: this can't be empty.").assertExists()
    }

    @Test
    fun contactShowsBirthDateAndLicence() {
        // The server sends these two contact fields since the CV layout B work; the page
        // draws whatever fields it gets, so they need no code of their own.
        show(
            CvItemUiState(
                title = "Contact",
                fields = listOf(
                    CvField(
                        "contact.birth_date",
                        "Birth date (YYYY-MM-DD)",
                        FieldKind.TEXT,
                        FieldValue.Text("")
                    ),
                    CvField(
                        "contact.driving_licence",
                        "Driving licence",
                        FieldKind.TEXT,
                        FieldValue.Text("B")
                    )
                ),
                texts = mapOf("contact.birth_date" to "", "contact.driving_licence" to "B"),
                checks = emptyMap(),
                canRemove = false
            )
        )

        compose.onNodeWithText("Birth date (YYYY-MM-DD)").assertExists()
        compose.onNodeWithText("B").performTextReplacement("B, C")

        assertEquals(listOf("text contact.driving_licence B, C"), calls)
    }
}
