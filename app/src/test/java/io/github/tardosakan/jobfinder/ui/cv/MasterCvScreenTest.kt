package io.github.tardosakan.jobfinder.ui.cv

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
import io.github.tardosakan.jobfinder.model.MasterCv
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MasterCvScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun cv(id: Long, language: String, status: String) = MasterCv(
        id,
        language,
        status,
        listOf(
            CvSection(
                "skills",
                "Skills $language",
                true,
                null,
                listOf(
                    CvItem(
                        "skills[0]",
                        "",
                        "",
                        true,
                        listOf(
                            CvField(
                                "skills[0].name",
                                "Name",
                                FieldKind.TEXT,
                                FieldValue.Text("Linux")
                            )
                        )
                    )
                )
            )
        )
    )

    private val calls = mutableListOf<String>()

    private fun show(state: MasterCvUiState) {
        compose.setScreen {
            MasterCvScreen(
                state = state,
                onBack = { calls += "back" },
                onLanguage = { calls += "language $it" },
                onToggle = { calls += "toggle $it" },
                onEdit = { calls += "edit ${it.path}" },
                onSave = {},
                onDismissEdit = {},
                onRemove = { calls += "remove $it" },
                onApprove = { calls += "approve" },
                onUpload = { calls += "upload" },
                onRetry = {}
            )
        }
    }

    private val both = listOf(cv(3, "hu", "approved"), cv(5, "en", "draft"))

    @Test
    fun languageTabsSwitchCv() {
        show(MasterCvUiState(loading = false, cvs = both, language = "hu"))

        compose.onNodeWithText("Skills hu").assertExists()
        compose.onNodeWithText("EN").performClick()

        assertEquals(listOf("language en"), calls)
    }

    @Test
    fun approveOnlyForDraft() {
        show(MasterCvUiState(loading = false, cvs = both, language = "hu"))
        compose.onNodeWithText(text(R.string.cv_approve)).assertDoesNotExist()
    }

    @Test
    fun approveSendsForADraft() {
        show(MasterCvUiState(loading = false, cvs = both, language = "en"))

        compose.onNodeWithText(text(R.string.cv_approve)).performClick()

        assertEquals(listOf("approve"), calls)
    }

    @Test
    fun uploadButtonWhenNoCv() {
        show(MasterCvUiState(loading = false))

        compose.onNodeWithText(text(R.string.cv_none)).assertExists()
        compose.onNodeWithText(text(R.string.cv_upload)).performClick()

        assertEquals(listOf("upload"), calls)
    }

    @Test
    fun backCallsOnBack() {
        show(MasterCvUiState(loading = false, cvs = both, language = "hu"))

        compose.onNodeWithContentDescription(text(R.string.detail_back)).performClick()

        assertEquals(listOf("back"), calls)
    }

    @Test
    fun anOpenFieldTapEdits() {
        show(MasterCvUiState(loading = false, cvs = both, language = "hu", open = "skills"))

        compose.onNodeWithText("Linux").performClick()

        assertEquals(listOf("edit skills[0].name"), calls)
    }
}
