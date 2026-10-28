package io.github.tardosakan.jobfinder.ui.cv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.problemText
import io.github.tardosakan.jobfinder.model.CvField
import io.github.tardosakan.jobfinder.model.FieldValue
import io.github.tardosakan.jobfinder.model.TailoredCv
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/** How often the check screen loads again while the approved PDF is being drawn. */
internal const val CHECK_POLL_MS = 5_000L

/**
 * What the check screen shows.
 *
 * @property open the open section's name; the first one at first.
 * @property problem why loading or a change failed: the server's words, or "" when it
 *   couldn't be reached; `null` when all is well.
 */
data class CheckCvUiState(
    val loading: Boolean = true,
    val cv: TailoredCv? = null,
    val open: String? = null,
    val editing: CvField? = null,
    val editError: String? = null,
    val saving: Boolean = false,
    val problem: String? = null,
    val noServer: Boolean = false
) {
    /** Only a draft can be changed. */
    val editable: Boolean get() = cv?.status == "draft"
}

/**
 * The check screen of tailored CV [tailoredId]: loads it, sends edits, confirms 🟡 marks,
 * approves. After each change the CV loads again (the server's checks decide what still
 * blocks). While its PDF is being drawn ("rendering"), it loads every [CHECK_POLL_MS].
 */
@HiltViewModel(assistedFactory = CheckCvViewModel.Factory::class)
class CheckCvViewModel @AssistedInject constructor(
    @Assisted private val tailoredId: Long,
    private val repository: CvRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    private val state = MutableStateFlow(
        if (repository ==
            null
        ) {
            CheckCvUiState(loading = false, noServer = true)
        } else {
            CheckCvUiState()
        }
    )
    val uiState: StateFlow<CheckCvUiState> = state.asStateFlow()

    private var polling: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        val repository = repository ?: return
        viewModelScope.launch {
            try {
                val cv = repository.tailored(tailoredId)
                state.update {
                    it.copy(
                        loading = false,
                        cv = cv,
                        open = it.open ?: cv.sections.firstOrNull()?.name,
                        problem = null
                    )
                }
                polling?.cancel()
                if (cv.status == "rendering") {
                    polling = viewModelScope.launch {
                        delay(CHECK_POLL_MS)
                        refresh()
                    }
                }
            } catch (e: HttpException) {
                failed(e, problemText(e) ?: "")
            } catch (e: IOException) {
                failed(e, "")
            } catch (e: SerializationException) {
                failed(e, "")
            }
        }
    }

    fun toggle(name: String) = state.update { it.copy(open = if (it.open == name) null else name) }

    fun edit(field: CvField) {
        if (state.value.editable) state.update { it.copy(editing = field, editError = null) }
    }

    fun dismissEdit() = state.update { it.copy(editing = null, editError = null) }

    /** Saves the editor's [value]; a refusal keeps the editor open with the server's words. */
    fun save(value: FieldValue) {
        val field = state.value.editing ?: return
        val repository = repository ?: return
        state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                repository.editTailored(tailoredId, field.path, value)
                state.update { it.copy(editing = null, editError = null, saving = false) }
                refresh()
            } catch (e: HttpException) {
                errorLog.log("Couldn't save a CV field", e)
                state.update { it.copy(editError = problemText(e) ?: e.message(), saving = false) }
            } catch (e: IOException) {
                errorLog.log("Couldn't save a CV field", e)
                state.update { it.copy(editError = e.message, saving = false) }
            }
        }
    }

    fun remove(path: String) = change { it.removeFromTailored(tailoredId, path) }

    /** Confirms the 🟡 mark on [path]: the author can defend it in an interview. */
    fun confirm(path: String) = change { it.confirm(tailoredId, path) }

    /** Approves the draft, only when nothing blocks it any more. */
    fun approve() {
        if (state.value.cv?.canApprove != true || !state.value.editable) return
        change { it.approveTailored(tailoredId) }
    }

    private fun change(send: suspend (CvRepository) -> Unit) {
        val repository = repository ?: return
        if (!state.value.editable) return
        viewModelScope.launch {
            try {
                send(repository)
                refresh()
            } catch (e: HttpException) {
                failed(e, problemText(e) ?: "")
            } catch (e: IOException) {
                failed(e, "")
            }
        }
    }

    private fun failed(e: Exception, words: String) {
        errorLog.log("Check CV failed", e)
        state.update { it.copy(loading = false, problem = words) }
    }

    @AssistedFactory
    interface Factory {
        fun create(tailoredId: Long): CheckCvViewModel
    }
}
