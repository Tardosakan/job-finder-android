package io.github.tardosakan.jobfinder.ui.searches

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.network.SearchDto
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SearchesScreenTest {
    @get:Rule val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(state: SearchesUiState) {
        compose.setScreen {
            SearchesScreen(
                state = state,
                onKeyword = { calls += "keyword $it" },
                onPages = { calls += "pages $it" },
                onAdd = { calls += "add" },
                onRemove = { calls += "remove $it" },
                onBack = { calls += "back" }
            )
        }
    }

    private val two =
        SearchesUiState(
            loading = false,
            searches = listOf(SearchDto(1, "rendszergazda", 2), SearchDto(2, "tesztelő", 1))
        )

    @Test
    fun showsTheSearchesAndTheForm() {
        show(two)
        compose.onNodeWithText(text(R.string.searches_title)).assertIsDisplayed()
        compose.onNodeWithText("rendszergazda").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.searches_keyword)).assertIsDisplayed()
        compose.onNodeWithText("2").performScrollTo().assertIsSelected()
    }

    @Test
    fun aChipRemovesItsSearch() {
        show(two)
        compose.onNodeWithContentDescription(text(R.string.searches_remove, "tesztelő"))
            .performClick()
        assertEquals(listOf("remove 2"), calls)
    }

    @Test
    fun typingAndAddCallBack() {
        show(two.copy(keyword = "x"))
        compose.onNodeWithText("x").performTextInput("y")
        compose.onNodeWithText(text(R.string.searches_add)).performScrollTo().performClick()
        assertEquals("add", calls.last())
    }

    @Test
    fun emptyShowsTheEmptyLine() {
        show(SearchesUiState(loading = false))
        compose.onNodeWithText(text(R.string.searches_empty)).assertIsDisplayed()
    }

    @Test
    fun aRefusalShowsTheServersWords() {
        show(two.copy(problem = "At most 5 searches: remove one first."))
        compose.onNodeWithText("At most 5 searches: remove one first.").performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun anAddShowsTheNextRunLine() {
        show(two.copy(added = true))
        compose.onNodeWithText(text(R.string.searches_next_run)).performScrollTo()
            .assertIsDisplayed()
    }
}
