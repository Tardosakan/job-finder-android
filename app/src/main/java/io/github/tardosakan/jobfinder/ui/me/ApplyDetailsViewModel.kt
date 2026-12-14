package io.github.tardosakan.jobfinder.ui.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.model.ApplyDetails
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/** The server takes at most this many characters in each apply detail. */
const val APPLY_DETAIL_MAX = 200

/** Which apply detail a text box holds. */
enum class ApplyDetail { SALARY, START, SIGN_OFF }

/**
 * Settings → Apply details.
 *
 * @property details what the boxes hold now (typed, maybe not saved yet).
 * @property loaded the server's values arrived: the boxes and Save show.
 * @property saving a save is running: Save waits.
 * @property saved the last save went through ("Saved" shows until the next change).
 * @property notSaved the last save failed; the typed text stays for another try.
 * @property unreachable the details couldn't be loaded (no server set, or no answer).
 */
data class ApplyDetailsUiState(
    val details: ApplyDetails = ApplyDetails(),
    val loaded: Boolean = false,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val notSaved: Boolean = false,
    val unreachable: Boolean = false
)

/**
 * The apply details, kept on the server (the web's Settings shows the same): expected
 * salary, earliest start and the line under the name in apply emails. Unlike Pay, a box
 * is typed in, so nothing saves on each key: Save sends all three.
 */
@HiltViewModel
class ApplyDetailsViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    private val state = MutableStateFlow(ApplyDetailsUiState(unreachable = repository == null))
    val uiState: StateFlow<ApplyDetailsUiState> = state.asStateFlow()

    init {
        load()
    }

    /** Reads the details from the server (Settings opening: they may have changed on the web). */
    fun load() {
        if (repository == null) return
        viewModelScope.launch {
            try {
                val details = repository.applyDetails()
                state.value = ApplyDetailsUiState(details, loaded = true)
            } catch (e: IOException) {
                loadFailed(e)
            } catch (e: HttpException) {
                loadFailed(e)
            } catch (e: SerializationException) {
                loadFailed(e)
            }
        }
    }

    private fun loadFailed(e: Exception) {
        errorLog.log("Couldn't load the apply details", e)
        // Typed text stays: only a box never loaded shows "can't reach".
        state.update { if (it.loaded) it else ApplyDetailsUiState(unreachable = true) }
    }

    /** [detail]'s box now holds [text] (cut at [APPLY_DETAIL_MAX], as the server would refuse more). */
    fun type(detail: ApplyDetail, text: String) {
        val cut = text.take(APPLY_DETAIL_MAX)
        state.update {
            val details = when (detail) {
                ApplyDetail.SALARY -> it.details.copy(salary = cut)
                ApplyDetail.START -> it.details.copy(start = cut)
                ApplyDetail.SIGN_OFF -> it.details.copy(signOff = cut)
            }
            it.copy(details = details, saved = false, notSaved = false)
        }
    }

    /** Sends all three (trimmed); the boxes then hold what the server has. */
    fun save() {
        val repository = repository ?: return
        val now = state.value
        if (!now.loaded || now.saving) return
        state.update { it.copy(saving = true, saved = false, notSaved = false) }
        val sent = now.details.let {
            ApplyDetails(it.salary.trim(), it.start.trim(), it.signOff.trim())
        }
        viewModelScope.launch {
            try {
                val saved = repository.setApplyDetails(sent)
                state.update { it.copy(details = saved, saving = false, saved = true) }
            } catch (e: IOException) {
                saveFailed(e)
            } catch (e: HttpException) {
                saveFailed(e)
            } catch (e: SerializationException) {
                saveFailed(e)
            }
        }
    }

    private fun saveFailed(e: Exception) {
        errorLog.log("Couldn't save the apply details", e)
        state.update { it.copy(saving = false, notSaved = true) }
    }
}
