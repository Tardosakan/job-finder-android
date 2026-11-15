package io.github.tardosakan.jobfinder.ui.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.model.PayPeriod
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
 * Settings → Pay.
 *
 * @property pay the chosen period; `null` until it has loaded (or when it can't).
 * @property notSaved the last choice didn't reach the server and was put back.
 * @property unreachable the choice couldn't be loaded (no server set, or no answer).
 */
data class PayUiState(
    val pay: PayPeriod? = null,
    val notSaved: Boolean = false,
    val unreachable: Boolean = false
)

/**
 * The pay choice, kept on the server (so the web shows the same one). A tap shows at once;
 * the save runs behind it and a failure puts the old choice back.
 */
@HiltViewModel
class PayViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    private val state = MutableStateFlow(PayUiState(unreachable = repository == null))
    val uiState: StateFlow<PayUiState> = state.asStateFlow()

    // Saves go one at a time, in tap order, so the server ends on the last tap; only the
    // last tap's answer reaches the screen (an earlier one arriving late changes nothing).
    private val saves = Mutex()
    private var latest = 0
    private var onServer: PayPeriod? = null // what the server last said it has

    init {
        load()
    }

    /** Reads the choice from the server (Settings opening: it may have changed on the web). */
    fun load() {
        if (repository == null) return
        viewModelScope.launch {
            attempt("Couldn't load the pay choice", onFail = {
                state.value = PayUiState(unreachable = true)
            }) {
                val pay = repository.payPeriod()
                onServer = pay
                state.value = PayUiState(pay)
            }
        }
    }

    /**
     * Shows [pay] at once and saves it; [onSaved] runs once the server has the last tap's
     * choice (the Feed reloads its salaries then). A failed last save goes back to what the
     * server has. The same choice again does nothing.
     */
    fun choose(pay: PayPeriod, onSaved: () -> Unit) {
        if (repository == null || pay == state.value.pay) return
        state.value = PayUiState(pay)
        val ticket = ++latest
        viewModelScope.launch {
            saves.withLock {
                attempt("Couldn't save the pay choice", onFail = {
                    if (ticket == latest) state.value = PayUiState(onServer, notSaved = true)
                }) {
                    val saved = repository.setPayPeriod(pay)
                    onServer = saved
                    if (ticket == latest) {
                        state.value = PayUiState(saved)
                        onSaved()
                    }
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
