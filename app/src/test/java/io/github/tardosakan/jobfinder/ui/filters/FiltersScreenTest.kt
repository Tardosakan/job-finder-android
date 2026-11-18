package io.github.tardosakan.jobfinder.ui.filters

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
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
    fun theFourSectionsInOrderWithoutJobTypes() {
        show()

        seen(plural(R.plurals.filters_hidden_now, 12))
        val headings =
            listOf(
                R.string.filters_where,
                R.string.filters_level,
                R.string.filters_languages,
                R.string.filters_hide_titles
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
}
