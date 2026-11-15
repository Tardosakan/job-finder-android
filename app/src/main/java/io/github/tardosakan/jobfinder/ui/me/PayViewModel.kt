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

    init {
        if (repository != null) {
            viewModelScope.launch {
                attempt("Couldn't load the pay choice", onFail = {
                    state.value = PayUiState(unreachable = true)
                }) {
                    state.value = PayUiState(repository.payPeriod())
                }
            }
        }
    }

    /**
     * Shows [pay] at once and saves it; [onSaved] runs once the server has it (the Feed
     * reloads its salaries then). The same choice again does nothing.
     */
    fun choose(pay: PayPeriod, onSaved: () -> Unit) {
        val before = state.value.pay
        if (repository == null || pay == before) return
        state.value = PayUiState(pay)
        viewModelScope.launch {
            attempt("Couldn't save the pay choice", onFail = {
                state.value = PayUiState(before, notSaved = true)
            }) {
                state.value = PayUiState(repository.setPayPeriod(pay))
                onSaved()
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
