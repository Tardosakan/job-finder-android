package io.github.tardosakan.jobfinder.ui.cv

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.CvField
import io.github.tardosakan.jobfinder.model.CvItem
import io.github.tardosakan.jobfinder.model.CvRequest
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
                        "Linux · advanced",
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
                ),
                blank = CvItem("", "", "", false, emptyList())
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
                onEditItem = { section, path -> calls += "edit $section $path" },
                onAdd = { calls += "add $it" },
                onApprove = { calls += "approve" },
                onUpload = { calls += "upload" },
                onRetry = {},
                onRetryMirror = { calls += "retry mirror" }
            )
        }
    }

    private val both = listOf(cv(3, "hu", "approved"), cv(5, "en", "draft"))

    @Test
    fun languageSwitchSwitchesCv() {
        show(MasterCvUiState(loading = false, cvs = both, language = "hu"))

        compose.onNodeWithText("Skills hu").assertExists()
        compose.onNodeWithText(text(R.string.cv_language_en)).performClick()

        assertEquals(listOf("language en"), calls)
    }

    @Test
    fun readyLineGoesOnceEveryCvIsApproved() {
        val read = CvRequest(1, "cv_import", "done", false, "Your CV is read: check it below.")
        val failed = read.copy(id = 2, status = "failed", message = "No text in it")
        val state = MasterCvUiState(cvs = both, requests = listOf(read, failed))

        assertEquals(listOf(read, failed), state.shownRequests)
        val approved = state.copy(cvs = both.map { it.copy(status = "approved") })
        assertEquals(listOf(failed), approved.shownRequests)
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
    fun anOpenSectionShowsShortItemsWithEdit() {
        show(MasterCvUiState(loading = false, cvs = both, language = "hu", open = "skills"))

        compose.onNodeWithText("Linux · advanced").assertExists()
        compose.onNodeWithText("Name").assertDoesNotExist() // no field rows
        compose.onNodeWithText(text(R.string.cv_edit)).performClick()

        assertEquals(listOf("edit skills skills[0]"), calls)
    }

    @Test
    fun addUnderAListSection() {
        show(MasterCvUiState(loading = false, cvs = both, language = "hu", open = "skills"))

        compose.onNodeWithText(text(R.string.cv_add)).performClick()

        assertEquals(listOf("add skills"), calls)
    }

    @Test
    fun aFailedMirrorOffersRetry() {
        val failed =
            CvRequest(7, "cv_mirror", "refused", false, "Over the monthly cap.", retry = true)
        show(
            MasterCvUiState(
                loading = false,
                cvs = both,
                language = "hu",
                requests = listOf(failed)
            )
        )

        compose.onNodeWithText("Over the monthly cap.").assertExists()
        compose.onNodeWithText(text(R.string.cv_mirror_retry)).performClick()

        assertEquals(listOf("retry mirror"), calls)
    }

    @Test
    fun aFailureRetryCantFixHasNoRetry() {
        val failed = CvRequest(7, "cv_mirror", "failed", false, "Take your contact details out.")
        show(
            MasterCvUiState(loading = false, cvs = both, language = "hu", requests = listOf(failed))
        )

        compose.onNodeWithText("Take your contact details out.").assertExists()
        compose.onNodeWithText(text(R.string.cv_mirror_retry)).assertDoesNotExist()
    }

    @Test
    fun aNoteSaysWhyEditsStayInOneLanguage() {
        show(
            MasterCvUiState(
                loading = false,
                cvs = both,
                language = "hu",
                notes = listOf("Approve the English draft first.")
            )
        )

        compose.onNodeWithText("Approve the English draft first.").assertExists()
    }

    @Test
    fun anOpenMirrorHasNoRetry() {
        val open = CvRequest(7, "cv_mirror", "queued", true, "English updating…")
        show(
            MasterCvUiState(loading = false, cvs = both, language = "hu", requests = listOf(open))
        )

        compose.onNodeWithText("English updating…").assertExists()
        compose.onNodeWithText(text(R.string.cv_mirror_retry)).assertDoesNotExist()
    }
}
