package io.github.tardosakan.jobfinder.ui.add

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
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
class AddJobScreenTest {
    @get:Rule val compose = createComposeRule()

    /** What the screen reported, in order: "save", "paste …", "close". */
    private val calls = mutableListOf<String>()

    private fun show(state: AddJobUiState) {
        compose.setScreen {
            AddJobScreen(
                state = state,
                onText = { calls += "text $it" },
                onLink = { calls += "link $it" },
                onPaste = { calls += "paste $it" },
                onSave = { calls += "save" },
                onClose = { calls += "close" }
            )
        }
    }

    @Test
    fun saveWaitsForAPaste() {
        show(AddJobUiState())

        compose.onNodeWithText(text(R.string.add_save)).assertIsNotEnabled()
    }

    @Test
    fun saveSendsWhenThereIsAnAd() {
        show(AddJobUiState(text = "a".repeat(700)))

        compose.onNodeWithText(text(R.string.add_save)).assertIsEnabled().performClick()

        assertEquals(listOf("save"), calls)
    }

    @Test
    fun saveWaitsWhileSaving() {
        show(AddJobUiState(text = "a".repeat(700), saving = true))

        compose.onNodeWithText(text(R.string.add_save)).assertIsNotEnabled()
    }

    @Test
    fun shortPasteSaysSo() {
        show(AddJobUiState(text = "Python fejlesztő"))

        compose.onNodeWithText(text(R.string.add_short)).assertExists()
        compose.onNodeWithText(text(R.string.add_save)).assertIsEnabled()
    }

    @Test
    fun tooLongSaysSoAndWaits() {
        show(AddJobUiState(text = "a".repeat(30_001)))

        compose.onNodeWithText(text(R.string.add_too_long)).assertExists()
        compose.onNodeWithText(text(R.string.add_save)).assertIsNotEnabled()
    }

    @Test
    fun theServersWordsShow() {
        show(
            AddJobUiState(
                text = "a".repeat(700),
                error = "The link must start with http:// or https://."
            )
        )

        compose.onNodeWithText("The link must start with http:// or https://.").assertExists()
    }

    @Test
    fun pasteFillsTheBox() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("ad", "Backend developer, Példa Kft."))
        show(AddJobUiState())

        compose.onNodeWithText(text(R.string.add_paste)).performClick()
        compose.waitForIdle()

        assertEquals(listOf("paste Backend developer, Példa Kft."), calls)
    }

    @Test
    fun pasteOfANonTextClipAddsNothing() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newRawUri("", Uri.parse("content://x/1")))
        show(AddJobUiState())

        compose.onNodeWithText(text(R.string.add_paste)).performClick()
        compose.waitForIdle()

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun pasteOfAnIntentClipAddsNothing() {
        // coerceToText would turn it into "intent:#Intent;…" text.
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newIntent("", Intent(Intent.ACTION_VIEW)))
        show(AddJobUiState())

        compose.onNodeWithText(text(R.string.add_paste)).performClick()
        compose.waitForIdle()

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun closeCloses() {
        show(AddJobUiState())

        compose.onNodeWithText(text(R.string.add_title)).assertExists()
        compose.onNode(androidx.compose.ui.test.hasContentDescription(text(R.string.add_close)))
            .performClick()

        assertEquals(listOf("close"), calls)
    }

    @Test
    fun closeWaitsWhileSaving() {
        show(AddJobUiState(text = "a".repeat(700), saving = true))

        compose.onNode(androidx.compose.ui.test.hasContentDescription(text(R.string.add_close)))
            .assertIsNotEnabled()
    }
}
