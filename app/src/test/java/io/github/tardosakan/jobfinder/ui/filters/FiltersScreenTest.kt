package io.github.tardosakan.jobfinder.ui.filters

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.FilterLine
import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.ui.plural
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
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

    private fun showFilters(filters: Filters) {
        compose.setScreen {
            FiltersScreen(
                state = FiltersUiState.Ready(filters),
                run = null,
                onRefresh = {},
                onBack = {},
                onMe = {}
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
}
