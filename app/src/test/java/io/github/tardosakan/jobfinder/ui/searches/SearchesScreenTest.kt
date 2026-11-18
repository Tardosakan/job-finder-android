package io.github.tardosakan.jobfinder.ui.searches

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.network.JobDto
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
class SearchesScreenTest {
    @get:Rule val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(state: SearchesUiState) {
        compose.setScreen {
            SearchesScreen(
                state = state,
                onTyped = { calls += "typed $it" },
                onPick = { calls += "pick $it" },
                onPickFirst = { calls += "first" },
                onRemove = { calls += "remove $it" },
                onBack = { calls += "back" }
            )
        }
    }

    private val two =
        SearchesUiState(
            loading = false,
            jobs = listOf(
                JobDto("helpdesk", "helpdesk", "it"),
                JobDto("accountant", "accountant", "finance")
            )
        )

    @Test
    fun showsTheJobsAndTheBoxWithoutAPagesSwitch() {
        show(two)
        compose.onNodeWithText(text(R.string.searches_title)).assertIsDisplayed()
        compose.onNodeWithText("helpdesk").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.searches_keyword)).assertIsDisplayed()
        compose.onNodeWithText("Pages").assertDoesNotExist()
    }

    @Test
    fun aChipRemovesItsJob() {
        show(two)
        compose.onNodeWithContentDescription(text(R.string.searches_remove, "accountant"))
            .performClick()
        assertEquals(listOf("remove accountant"), calls)
    }

    @Test
    fun suggestionsShowUnderTheBoxAndATapPicks() {
        show(two.copy(typed = "rendsz", suggestions = LIST.take(1)))
        compose.onNodeWithText("system administrator").performScrollTo().performClick()
        assertEquals("pick system-administrator", calls.last())
        // The other language's name below it.
        compose.onNodeWithText("rendszergazda").assertIsDisplayed()
    }

    @Test
    fun typingCallsBack() {
        show(two.copy(typed = "x"))
        compose.onNodeWithText("x").performTextInput("y")
        assertTrue(calls.last().startsWith("typed "))
    }

    @Test
    fun noMatchSaysSo() {
        show(two.copy(typed = "xyzzy"))
        compose.onNodeWithText(text(R.string.searches_no_match)).performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun emptyShowsTheEmptyLine() {
        show(SearchesUiState(loading = false))
        compose.onNodeWithText(text(R.string.searches_empty)).assertIsDisplayed()
    }

    @Test
    fun aRefusalShowsTheServersWords() {
        show(two.copy(problem = "At most 15 jobs: remove one first."))
        compose.onNodeWithText("At most 15 jobs: remove one first.").performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun aPickShowsTheNextRunLine() {
        show(two.copy(added = true))
        compose.onNodeWithText(text(R.string.searches_next_run)).performScrollTo()
            .assertIsDisplayed()
    }
}
