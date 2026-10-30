package io.github.tardosakan.jobfinder.ui.cv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.CvLanguageMemory
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.problemText
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/** How often the Master CV loads again while the worker reads or translates it. */
internal const val MASTER_POLL_MS = 5_000L

/**
 * The Master CV screen's state: loads both CVs, approves, uploads, retries the other
 * language's update. Items are edited on their own page (`CvItemViewModel`); each change
 * made there loads the CV again here (the server's view is the truth: its checks and flags
 * change with each edit). While the worker has a request open, it loads every
 * [MASTER_POLL_MS]. The language shown last comes back on the next visit ([memory]).
 *
 * @param repository `null`: no usable server address.
 */
@HiltViewModel
class MasterCvViewModel @Inject constructor(
    private val repository: CvRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> },
    private val memory: CvLanguageMemory = CvLanguageMemory.None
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

    // The language the last visit showed; it wins over the first CV while it is there.
    private var remembered: String? = null

    init {
        viewModelScope.launch {
            remembered = memory.last()
            state.update { now ->
                val language = remembered?.takeIf { r -> now.cvs.any { it.language == r } }
                if (language != null) now.copy(language = language) else now
            }
            refresh()
        }
        repository?.let { repo ->
            viewModelScope.launch { repo.changes.drop(1).collect { refresh() } }
        }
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
                        notes = loaded.notes,
                        language =
                            now.language?.takeIf { it in languages }
                                ?: remembered?.takeIf { it in languages }
                                ?: languages.firstOrNull(),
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

    fun selectLanguage(language: String) {
        state.update { it.copy(language = language, open = null) }
        viewModelScope.launch { memory.remember(language) }
    }

    /** Opens section [name], or closes it when it is the open one. */
    fun toggle(name: String) = state.update { it.copy(open = if (it.open == name) null else name) }

    /** Sends the other language's failed or refused update again. */
    fun retryMirror() {
        val repository = repository ?: return
        viewModelScope.launch {
            try {
                repository.retryMirror()
                refresh()
            } catch (e: HttpException) {
                failed(e, problemText(e))
            } catch (e: IOException) {
                failed(e, null)
            }
        }
    }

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
