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
 * Settings → Language.
 *
 * @property language "hu" or "en": the one the app shows.
 * @property notSaved the last choice didn't reach the server (the app still shows it).
 */
data class LanguageUiState(val language: String, val notSaved: Boolean = false)

/**
 * The app's language, which is the account's (the web shows the same): [load] applies the
 * account's when it differs (at the app's start and when Settings opens); a tap applies at
 * once and saves behind it. Saves go in tap order, so the server ends on the last tap.
 */
@HiltViewModel
class LanguageViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val appLanguage: AppLanguage,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    private val state = MutableStateFlow(LanguageUiState(appLanguage.current()))
    val uiState: StateFlow<LanguageUiState> = state.asStateFlow()

    private val saves = Mutex()
    private var latest = 0

    /** Reads the account's language and switches the app to it when it differs. */
    fun load() {
        if (repository == null) return
        viewModelScope.launch {
            attempt("Couldn't load the language", onFail = {}) {
                val account = repository.language()?.takeIf { it in APP_LANGUAGES }
                    ?: return@attempt
                if (account != appLanguage.current()) appLanguage.apply(account)
                state.value = LanguageUiState(account)
            }
        }
    }

    /** Switches the app to [tag] at once and saves it to the account. */
    fun choose(tag: String) {
        if (tag == state.value.language && !state.value.notSaved) return
        appLanguage.apply(tag)
        state.value = LanguageUiState(tag)
        if (repository == null) return
        val ticket = ++latest
        viewModelScope.launch {
            saves.withLock {
                attempt("Couldn't save the language", onFail = {
                    if (ticket == latest) state.value = LanguageUiState(tag, notSaved = true)
                }) {
                    repository.setLanguage(tag)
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
