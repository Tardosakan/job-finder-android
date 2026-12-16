package io.github.tardosakan.jobfinder.ui.filters

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.FilterForm
import io.github.tardosakan.jobfinder.model.FilterState
import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.model.Level
import io.github.tardosakan.jobfinder.ui.isHeading
import io.github.tardosakan.jobfinder.ui.plural
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FiltersScreenTest {
    @get:Rule val compose = createComposeRule()

    // A made-up form, something in each section.
    private val form =
        FilterForm(
            places = listOf("Szeged", "Pest megye"),
            remoteOk = true,
            level = Level.JUNIOR,
            maxYears = 3,
            languages = listOf("english"),
            hideTitles = listOf("diákmunka")
        )

    private val calls = mutableListOf<String>()

    private fun show(
        form: FilterForm = this.form,
        state: FilterState = FilterState.CONFIRMED,
        saveFailed: SaveFailed? = null,
        hidden: Int = 12
    ) {
        compose.setScreen {
            FiltersScreen(
                state = FiltersUiState.Ready(Filters(hidden, state, form), saveFailed = saveFailed),
                onRefresh = {},
                onBack = {},
                onAddChip = { list, text -> calls += "add $list $text" },
                onRemoveChip = { list, text -> calls += "remove $list $text" },
                onRemoteOk = { calls += "remote $it" },
                onHideStudents = { calls += "students $it" },
                onLevel = { calls += "level $it" },
                onMaxYears = { calls += "years $it" },
                onLooksRight = { calls += "looks right" }
            )
        }
    }

    /** Scrolls the list to [text], as a user would, then checks that it shows. */
    private fun seen(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        compose.onNodeWithText(text).assertIsDisplayed()
    }

    /** Types [typed] into the field labelled [label] and presses the keyboard's Done. */
    private fun type(label: Int, typed: String) {
        val field = hasSetTextAction() and hasText(text(label))
        compose.onNode(hasScrollAction()).performScrollToNode(field)
        compose.onNode(field).performTextInput(typed)
        compose.onNode(field).performImeAction()
    }

    @Test
    fun languagesAndTheDraftNoteAreInTheServersWords() {
        val filters = Filters(
            0,
            FilterState.EMPTY,
            form,
            draftNote = "A szűrők kitöltése folyamatban…",
            languageLabels = mapOf("english" to "angol")
        )
        compose.setScreen {
            FiltersScreen(FiltersUiState.Ready(filters), onRefresh = {}, onBack = {})
        }

        seen("A szűrők kitöltése folyamatban…")
        seen("angol")
    }

    @Test
    fun theFiveSectionsInOrderWithoutJobTypes() {
        show()

        seen(plural(R.plurals.filters_hidden_now, 12))
        val headings =
            listOf(
                R.string.filters_where,
                R.string.filters_level,
                R.string.filters_languages,
                R.string.filters_hide_titles,
                R.string.filters_students
            ).map { text(it) }
        // Scrolled down to each: the one before is above it, or already scrolled away.
        for ((earlier, later) in headings.zipWithNext()) {
            seen(later)
            // Each section's title is a heading for TalkBack.
            compose.onNodeWithText(later).assert(isHeading)
            val laterY = compose.onNodeWithText(later).fetchSemanticsNode().positionInRoot.y
            val above = compose.onAllNodesWithText(earlier).fetchSemanticsNodes()
            assertTrue(earlier, above.all { it.positionInRoot.y < laterY })
        }
        // Job types left Filters for My searches (the one job list).
        compose.onNodeWithText("Job types").assertDoesNotExist()
    }

    @Test
    fun noMoreThanOneRuleLineWhenNothingIsHidden() {
        show(hidden = 0)
        seen(plural(R.plurals.filters_hidden_now, 0))
        compose.onNodeWithText(text(R.string.filters_several)).assertDoesNotExist()
    }

    @Test
    fun showsTheForm() {
        show()

        seen("Szeged")
        seen("Pest megye")
        compose.onNodeWithText(text(R.string.filters_remote_ok)).assertIsDisplayed()
        seen("English") // the server's "english", as a chip says it
        seen("diákmunka")
        seen(text(R.string.filters_next_run))
    }

    @Test
    fun remoteAndTheLevelShowWhatIsSet() {
        show()

        compose.onNodeWithText(text(R.string.filters_remote_ok)).assertIsOn()
        seen(text(R.string.filters_level_junior))
        compose.onNodeWithText(text(R.string.filters_level_junior)).assertIsSelected()
    }

    @Test
    fun theYearsLineOnlyWithEntryOrJunior() {
        show()
        seen(text(R.string.filters_max_years))
    }

    @Test
    fun entryAndJuniorTogetherPressBothAndShowTheYears() {
        show(form.copy(level = Level.ENTRY_JUNIOR))
        seen(text(R.string.filters_level_junior))
        compose.onNodeWithText(text(R.string.filters_level_entry)).assertIsSelected()
        compose.onNodeWithText(text(R.string.filters_level_junior)).assertIsSelected()
        compose.onNodeWithText(text(R.string.filters_level_medior)).assertIsNotSelected()
        seen(text(R.string.filters_max_years))
    }

    @Test
    fun noYearsLineWithMedior() {
        show(form.copy(level = Level.MEDIOR, maxYears = null))
        seen(text(R.string.filters_level_medior))
        compose.onNodeWithText(text(R.string.filters_max_years)).assertDoesNotExist()
    }

    @Test
    fun noYearsLineWithoutALevel() {
        show(FilterForm())
        seen(text(R.string.filters_level_entry))
        compose.onNodeWithText(text(R.string.filters_max_years)).assertDoesNotExist()
    }

    @Test
    fun theBannerAndLooksRightOnlyWhenFilledFromTheCv() {
        show(state = FilterState.FILLED)

        compose.onNodeWithText(text(R.string.filters_filled)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.filters_looks_right)).performClick()
        assertEquals(listOf("looks right"), calls)
    }

    @Test
    fun noBannerOnceChecked() {
        show()
        compose.onNodeWithText(text(R.string.filters_filled)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.filters_looks_right)).assertDoesNotExist()
    }

    @Test
    fun anEmptyAccountShowsEverySectionEmpty() {
        show(FilterForm(), state = FilterState.EMPTY)

        compose.onNodeWithText(text(R.string.filters_filled)).assertDoesNotExist()
        seen(text(R.string.filters_new_place))
        seen(text(R.string.filters_level_senior))
        seen(text(R.string.filters_new_language))
        seen(text(R.string.filters_new_title_word))
        compose.onNodeWithText("Szeged").assertDoesNotExist()
    }

    @Test
    fun aChipIsRemovedWithItsCross() {
        show()

        compose
            .onNodeWithContentDescription(text(R.string.filters_remove, "Pest megye"))
            .performClick()
        assertEquals(listOf("remove PLACES Pest megye"), calls)
    }

    @Test
    fun aLanguageGoesBackAsTheServersWord() {
        show()

        seen("English")
        compose
            .onNodeWithContentDescription(text(R.string.filters_remove, "English"))
            .performClick()
        assertEquals(listOf("remove LANGUAGES english"), calls)
    }

    @Test
    fun eachFieldAddsToItsOwnList() {
        show()

        type(R.string.filters_new_place, "Makó")
        type(R.string.filters_new_title_word, "raktár")
        assertEquals(listOf("add PLACES Makó", "add HIDE_TITLES raktár"), calls)
    }

    @Test
    fun remoteAndALevelAreTaps() {
        show()

        compose.onNodeWithText(text(R.string.filters_remote_ok)).performClick()
        seen(text(R.string.filters_level_senior))
        compose.onNodeWithText(text(R.string.filters_level_senior)).performClick()
        assertEquals(listOf("remote false", "level SENIOR"), calls)
    }

    @Test
    fun studentWordsShowOnlyWhileTheSwitchIsOn() {
        show(form.copy(studentWords = listOf("intern")))

        seen(text(R.string.filters_hide_students))
        compose.onNodeWithText("intern").assertDoesNotExist()
        compose.onNodeWithText(text(R.string.filters_hide_students)).performClick()
        assertEquals(listOf("students true"), calls)
    }

    @Test
    fun studentWordsAreAddedAndRemoved() {
        show(form.copy(hideStudents = true, studentWords = listOf("intern")))

        seen("intern")
        compose
            .onNodeWithContentDescription(text(R.string.filters_remove, "intern"))
            .performClick()
        type(R.string.filters_new_student_word, "stage")
        assertEquals(listOf("remove STUDENT_WORDS intern", "add STUDENT_WORDS stage"), calls)
    }

    @Test
    fun theYearsAreSetWithDone() {
        show()

        val field = hasSetTextAction() and hasText(text(R.string.filters_max_years_field))
        compose.onNode(hasScrollAction()).performScrollToNode(field)
        compose.onNode(field).performTextReplacement("5")
        compose.onNode(field).performImeAction()
        assertEquals(listOf("years 5"), calls)
    }

    @Test
    fun aRefusalShowsTheServersWords() {
        val words = "Check the filters: unknown place: 'Debrecenn'."
        show(saveFailed = SaveFailed(FormSection.WHERE, words))
        seen(words)
    }

    @Test
    fun aFailedSaveSaysSo() {
        show(saveFailed = SaveFailed(FormSection.HIDE_TITLES))
        seen(text(R.string.filters_save_failed))
    }

    @Test
    fun noMeButtonOnFilters() {
        show()

        compose.onNodeWithContentDescription(text(R.string.me_title)).assertDoesNotExist()
    }

    @Test
    fun anAddedWordShowsRightAboveTheBoxAndTheBoxStaysInView() {
        // The author, 2026-11-19: the box stays where it can be seen, the newest word right
        // above it; when the words don't fit, the oldest go out of view at the top.
        val long = (1..8).map { "a long title word number $it" }
        compose.setScreen {
            var words by remember { mutableStateOf(long) }
            FiltersScreen(
                state =
                    FiltersUiState.Ready(
                        Filters(12, FilterState.CONFIRMED, form.copy(hideTitles = words))
                    ),
                onRefresh = {},
                onBack = {},
                onAddChip = { _, text -> words = words + text },
                onRemoveChip = { _, _ -> },
                onRemoteOk = {},
                onLevel = {},
                onMaxYears = {},
                onLooksRight = {}
            )
        }
        val field = hasSetTextAction() and hasText(text(R.string.filters_new_title_word))
        compose.onNode(hasScrollAction()).performScrollToNode(field)
        // The box at the bottom edge of the list, as a box low on the screen is when tapped.
        val room = compose.onNode(hasScrollAction()).getBoundsInRoot().bottom -
            compose.onNode(field).getBoundsInRoot().bottom
        compose.onNode(hasScrollAction()).performTouchInput {
            val down = with(density) { room.toPx() } - 4f
            swipe(center, center + Offset(0f, down), durationMillis = 2000)
        }
        compose.waitForIdle()
        val placed = compose.onNode(field).getBoundsInRoot().bottom
        val edge = compose.onNode(hasScrollAction()).getBoundsInRoot().bottom
        assertTrue("set-up: the box at the bottom edge ($placed of $edge)", edge - placed < 24.dp)
        compose.onNode(field).performClick() // the focus, as a tap
        // Typed where the box is now, without scrolling to it first (a person doesn't).
        repeat(3) {
            compose.onNode(field).performTextInput("another long title word ${it + 1}")
            compose.onNode(field).performImeAction()
            compose.waitForIdle()
        }

        val list = compose.onNode(hasScrollAction()).getBoundsInRoot()
        val box = compose.onNode(field).getBoundsInRoot()
        assertTrue("the box ends inside the list", box.bottom <= list.bottom)
        assertTrue("the box starts inside the list", box.top >= list.top)
        compose.onNodeWithText("another long title word 3").assertIsDisplayed()
    }
}
