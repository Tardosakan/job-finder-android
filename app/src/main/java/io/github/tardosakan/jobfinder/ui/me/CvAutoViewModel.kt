package io.github.tardosakan.jobfinder.ui.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * A Yes | No of Settings → CVs for jobs (the automatic CV, the automatic approval).
 *
 * @property on Yes or No; `null` until it has loaded (or when it can't).
 * @property notSaved the last choice didn't reach the server and was put back.
 * @property unreachable the choice couldn't be loaded (no server set, or no answer).
 */
data class CvAutoUiState(
    val on: Boolean? = null,
    val notSaved: Boolean = false,
    val unreachable: Boolean = false
)

/**
 * A Yes | No kept on the server (the web's Settings shows the same). Works as Pay: a tap
 * shows at once, the save runs behind it, a failure puts back what the server has. [read]
 * and [write] reach the server; [what] names the setting in the error log.
 */
abstract class ServerSwitchViewModel(
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog,
    private val what: String,
    private val read: suspend FeedRepository.() -> Boolean,
    private val write: suspend FeedRepository.(Boolean) -> Boolean
) : ViewModel() {
    private val state = MutableStateFlow(CvAutoUiState(unreachable = repository == null))
    val uiState: StateFlow<CvAutoUiState> = state.asStateFlow()

    // One save at a time, in tap order; only the last tap's answer reaches the screen.
    private val saves = Mutex()
    private var latest = 0
    private var onServer: Boolean? = null

    init {
        load()
    }

    /** Reads the choice from the server (Settings opening: it may have changed on the web). */
    fun load() {
        val repository = repository ?: return
        viewModelScope.launch {
            attempt("Couldn't load $what", onFail = {
                state.value = CvAutoUiState(unreachable = true)
            }) {
                val on = repository.read()
                onServer = on
                state.value = CvAutoUiState(on)
            }
        }
    }

    /** Shows [on] at once and saves it. The same choice again does nothing. */
    fun choose(on: Boolean) {
        val repository = repository ?: return
        if (on == state.value.on) return
        state.value = CvAutoUiState(on)
        val ticket = ++latest
        viewModelScope.launch {
            saves.withLock {
                attempt("Couldn't save $what", onFail = {
                    if (ticket == latest) state.value = CvAutoUiState(onServer, notSaved = true)
                }) {
                    val saved = repository.write(on)
                    onServer = saved
                    if (ticket == latest) state.value = CvAutoUiState(saved)
                }
            }
        }
    }

    private suspend fun attempt(message: String, onFail: () -> Unit, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: IOException) {
            errorLog.log(message, e)
            onFail()
        } catch (e: HttpException) {
            errorLog.log(message, e)
            onFail()
        } catch (e: SerializationException) {
            errorLog.log(message, e)
            onFail()
        }
    }
}

/** Settings → CVs for jobs: whether a job marked Interested gets a CV at once. */
@HiltViewModel
class CvAutoViewModel @Inject constructor(
    repository: FeedRepository?,
    errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ServerSwitchViewModel(
    repository,
    errorLog,
    "the CV setting",
    read = { cvAfterLike() },
    write = { setCvAfterLike(it) }
)

/**
 * Settings → CVs for jobs: whether the server approves a new CV by itself when it has no red
 * mark (a CV with a red mark still waits for the user).
 */
@HiltViewModel
class AutoApproveViewModel @Inject constructor(
    repository: FeedRepository?,
    errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ServerSwitchViewModel(
    repository,
    errorLog,
    "the auto-approve setting",
    read = { autoApproveCv() },
    write = { setAutoApproveCv(it) }
)
