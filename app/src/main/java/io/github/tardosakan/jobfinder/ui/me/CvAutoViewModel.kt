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
 * Settings → CVs for jobs: whether a job marked Interested gets a CV at once.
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
 * The automatic CV, kept on the server (the web's Settings shows the same). Works as Pay:
 * a tap shows at once, the save runs behind it, a failure puts back what the server has.
 */
@HiltViewModel
class CvAutoViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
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
        if (repository == null) return
        viewModelScope.launch {
            attempt("Couldn't load the CV setting", onFail = {
                state.value = CvAutoUiState(unreachable = true)
            }) {
                val on = repository.cvAfterLike()
                onServer = on
                state.value = CvAutoUiState(on)
            }
        }
    }

    /** Shows [on] at once and saves it. The same choice again does nothing. */
    fun choose(on: Boolean) {
        if (repository == null || on == state.value.on) return
        state.value = CvAutoUiState(on)
        val ticket = ++latest
        viewModelScope.launch {
            saves.withLock {
                attempt("Couldn't save the CV setting", onFail = {
                    if (ticket == latest) state.value = CvAutoUiState(onServer, notSaved = true)
                }) {
                    val saved = repository.setCvAfterLike(on)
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
