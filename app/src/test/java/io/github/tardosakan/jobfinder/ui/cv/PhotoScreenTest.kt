package io.github.tardosakan.jobfinder.ui.cv

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.ui.setScreen
import io.github.tardosakan.jobfinder.ui.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PhotoScreenTest {
    @get:Rule val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(state: PhotoUiState) {
        compose.setScreen {
            PhotoScreen(
                state = state,
                cropping = null,
                onBack = { calls += "back" },
                onChoose = { calls += "choose" },
                onRemove = { calls += "remove" },
                onUse = {},
                onCancelCrop = {}
            )
        }
    }

    @Test
    fun removeOnlyWithPhoto() {
        show(PhotoUiState(loading = false, photo = null))
        compose.onNodeWithText(text(R.string.photo_remove)).assertDoesNotExist()
    }

    @Test
    fun chooseAndRemoveCall() {
        show(PhotoUiState(loading = false, photo = byteArrayOf(1)))

        compose.onNodeWithText(text(R.string.photo_choose)).performClick()
        compose.onNodeWithText(text(R.string.photo_remove)).performClick()

        assertEquals(listOf("choose", "remove"), calls)
    }
}
