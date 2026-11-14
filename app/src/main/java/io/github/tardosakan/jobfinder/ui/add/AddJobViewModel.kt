package io.github.tardosakan.jobfinder.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.problemText
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * The longest paste kept in the saved state (Android holds about 1 MB there; a bigger paste
 * would crash the app when it goes to the background). Twice what the server takes: a
 * longer paste can't be saved anyway.
 */
internal const val MAX_SAVED_CHARS = MAX_PASTE_CHARS * 2

/**
 * The Add form: holds the paste and the link (in [savedState], so turning the phone keeps
 * them) and sends them. Once the server said yes, [done] turns true and the screen closes;
 * Saved loads again and shows the new job on top.
 *
 * @param repository `null`: no usable server address; Save then only says it failed.
 * @param errorLog told about each failure that is a fault (the app writes it to Logcat).
 */
@HiltViewModel
class AddJobViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val savedState: SavedStateHandle,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    private val state = MutableStateFlow(
        AddJobUiState(
            text = savedState[TEXT] ?: "",
            link = savedState[LINK] ?: ""
        )
    )
    val uiState: StateFlow<AddJobUiState> = state.asStateFlow()

    private val added = MutableStateFlow(false)

    /** True once the job was added: the screen closes. */
    val done: StateFlow<Boolean> = added.asStateFlow()

    /** The paste box changed (typing clears the last error). */
    fun text(value: String) {
        savedState[TEXT] = value.takeIf { it.length <= MAX_SAVED_CHARS }
        state.update { it.copy(text = value, error = null, errorRes = null) }
    }

    /** The link box changed. */
    fun link(value: String) {
        savedState[LINK] = value
        state.update { it.copy(link = value, error = null, errorRes = null) }
    }

    /** Paste: [clip] goes at the end of what is in the box, on a line of its own. */
    fun paste(clip: String) {
        val now = state.value.text
        text(if (now.isBlank()) clip else now.trimEnd() + "\n" + clip)
    }

    /** Sends the paste; does nothing while one is on its way or when nothing can be saved. */
    fun save() {
        val now = state.value
        if (!now.canSave) return
        state.update { it.copy(saving = true, error = null, errorRes = null) }
        viewModelScope.launch {
            try {
                checkNotNull(repository) { "no server address" }
                    .addJob(now.text.trim(), now.link.trim())
                added.value = true
            } catch (e: HttpException) {
                failed(e, if (e.code() == 422) problemText(e) else null)
            } catch (e: IOException) {
                failed(e, null)
            } catch (e: SerializationException) {
                failed(e, null)
            } catch (e: CancellationException) {
                throw e // the form went away: not a fault (it is an IllegalStateException)
            } catch (e: IllegalStateException) {
                failed(e, null)
            }
        }
    }

    private fun failed(e: Exception, words: String?) {
        errorLog.log("Couldn't add a job", e)
        state.update {
            it.copy(
                saving = false,
                error = words,
                errorRes = if (words == null) R.string.add_failed else null
            )
        }
    }

    private companion object {
        const val TEXT = "text"
        const val LINK = "link"
    }
}
