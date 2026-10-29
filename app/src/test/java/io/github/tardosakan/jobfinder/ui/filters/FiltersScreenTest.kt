package io.github.tardosakan.jobfinder.ui.filters

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.FilterLine
import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.ui.plural
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FiltersScreenTest {
    @get:Rule val compose = createComposeRule()

    // Made-up rules, one in each section.
    private val jobType = FilterLine("Not software development", "Hides", "Hides 9 jobs")
    private val rule = FilterLine("Python in the title", "+5")
    private val off = FilterLine("Senior in the title", "Hides", "Would hide 4 jobs")
    private val filters =
        Filters(
            hiddenNow = 12,
            families = listOf("Software development"),
            jobTypes = listOf(jobType),
            rules = listOf(rule),
            off = listOf(off)
        )

    private val added = mutableListOf<String>()
    private val removed = mutableListOf<String>()

    private fun showFilters(filters: Filters, saveFailed: Boolean = false) {
        compose.setScreen {
            FiltersScreen(
                state = FiltersUiState.Ready(filters, saveFailed = saveFailed),
                run = null,
                onRefresh = {},
                onBack = {},
                onMe = {},
                onAddFamily = { added += it },
                onRemoveFamily = { removed += it }
            )
        }
    }

    /** Scrolls the list to [text], as a user would, then checks that it shows. */
    private fun seen(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        compose.onNodeWithText(text).assertIsDisplayed()
    }

    @Test
    fun showsTheHiddenCountAndEveryRule() {
        showFilters(filters)

        seen(plural(R.plurals.filters_hidden_now, 12))
        seen(jobType.label)
        seen(jobType.hides!!)
        seen(rule.label)
        seen(rule.effect)
        seen(off.label)
        seen(off.hides!!)
    }

    @Test
    fun noRulesSaysSo() {
        showFilters(Filters(0, emptyList(), emptyList(), emptyList(), emptyList()))

        compose.onNodeWithText(text(R.string.filters_empty)).assertIsDisplayed()
    }

    @Test
    fun aJobTypeIsRemovedWithItsCross() {
        showFilters(filters.copy(families = listOf("Software development", "Testing")))

        compose
            .onNodeWithContentDescription(text(R.string.filters_remove, "Testing"))
            .performClick()
        assertEquals(listOf("Testing"), removed)
    }

    @Test
    fun theLastJobTypeHasNoCross() {
        showFilters(filters)

        seen("Software development")
        compose
            .onNodeWithContentDescription(text(R.string.filters_remove, "Software development"))
            .assertDoesNotExist()
    }

    @Test
    fun addSendsTheTypedNameAndEmptiesTheField() {
        showFilters(filters)

        val add = hasText(text(R.string.filters_add)) and hasClickAction()
        compose.onNode(hasScrollAction()).performScrollToNode(add)
        compose.onNode(add).assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextInput("Testing")
        compose.onNode(add).assertIsEnabled().performClick()
        assertEquals(listOf("Testing"), added)
        compose.onNode(add).assertIsNotEnabled()
    }

    @Test
    fun saysWhenTheChangeAppliesAndWhenASaveFailed() {
        showFilters(filters, saveFailed = true)

        seen(text(R.string.filters_next_run))
        seen(text(R.string.filters_save_failed))
    }
}
