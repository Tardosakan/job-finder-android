package io.github.tardosakan.jobfinder.ui.cv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.problemText
import io.github.tardosakan.jobfinder.model.CvField
import io.github.tardosakan.jobfinder.model.FieldValue
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/** How often the Master CV loads again while the worker reads or translates it. */
internal const val MASTER_POLL_MS = 5_000L

/**
 * The Master CV screen's state: loads both CVs, edits, removes, approves, uploads. Every
 * change is sent, then the CV loads again (the server's view is the truth: its checks and
 * flags change with each edit). While the worker has a request open, it loads every
 * [MASTER_POLL_MS].
 *
 * @param repository `null`: no usable server address.
 */
@HiltViewModel
class MasterCvViewModel @Inject constructor(
    private val repository: CvRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    // A visit after the first starts with the last CVs (no spinner) while they load afresh.
    private val state = MutableStateFlow(
        when (val last = repository?.lastMaster) {
            null -> if (repository ==
                null
            ) {
                MasterCvUiState(loading = false, noServer = true)
            } else {
                MasterCvUiState()
            }

            else -> MasterCvUiState(
                loading = false,
                cvs = last.cvs,
                requests = last.requests,
                language = last.cvs.firstOrNull()?.language
            )
        }
    )
    val uiState: StateFlow<MasterCvUiState> = state.asStateFlow()

    private var polling: Job? = null

    init {
        refresh()
    }

    /** Loads both CVs again; keeps the chosen tab when that CV is still there. */
    fun refresh() {
        val repository = repository ?: return
        viewModelScope.launch {
            try {
                val loaded = repository.master()
                state.update { now ->
                    val languages = loaded.cvs.map { it.language }
                    now.copy(
                        loading = false,
                        cvs = loaded.cvs,
                        requests = loaded.requests,
                        language =
                            now.language?.takeIf { it in languages } ?: languages.firstOrNull(),
                        problem = null
                    )
                }
                pollWhileWorking()
            } catch (e: IOException) {
                failed(e, null)
            } catch (e: HttpException) {
                failed(e, problemText(e))
            } catch (e: SerializationException) {
                failed(e, null)
            }
        }
    }

    private fun pollWhileWorking() {
        polling?.cancel()
        if (!state.value.working) return
        polling = viewModelScope.launch {
            delay(MASTER_POLL_MS)
            refresh()
        }
    }

    fun selectLanguage(language: String) = state.update {
        it.copy(language = language, open = null)
    }

    /** Opens section [name], or closes it when it is the open one. */
    fun toggle(name: String) = state.update { it.copy(open = if (it.open == name) null else name) }

    fun edit(field: CvField) = state.update { it.copy(editing = field, editError = null) }

    fun dismissEdit() = state.update { it.copy(editing = null, editError = null) }

    /** Saves the editor's [value]; a refusal keeps the editor open with the server's words. */
    fun save(value: FieldValue) {
        val now = state.value
        val field = now.editing ?: return
        val cv = now.shown ?: return
        val repository = repository ?: return
        state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                repository.editMaster(cv.id, field.path, value)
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

    /** Removes item [path] (a job, a skill) from the shown CV. */
    fun remove(path: String) = change { id -> repository?.removeFromMaster(id, path) }

    /** Approves the shown CV (a draft); the server then translates it if needed. */
    fun approve() = change { id -> repository?.approveMaster(id) }

    /** Sends a new CV PDF to be read; [pdf] is not kept. */
    fun upload(filename: String, pdf: ByteArray) {
        val repository = repository ?: return
        viewModelScope.launch {
            try {
                repository.importCv(filename, pdf)
                refresh()
            } catch (e: HttpException) {
                failed(e, problemText(e))
            } catch (e: IOException) {
                failed(e, null)
            }
        }
    }

    private fun change(send: suspend (Long) -> Unit) {
        val cv = state.value.shown ?: return
        viewModelScope.launch {
            try {
                send(cv.id)
                refresh()
            } catch (e: HttpException) {
                failed(e, problemText(e))
            } catch (e: IOException) {
                failed(e, null)
            }
        }
    }

    /** [words] is the server's own reason; `null`: the screen says it couldn't reach it. */
    private fun failed(e: Exception, words: String?) {
        errorLog.log("Master CV failed", e)
        state.update { it.copy(loading = false, problem = words ?: "") }
    }
}
