package io.github.tardosakan.jobfinder.ui.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.model.ApplyDetails
import io.github.tardosakan.jobfinder.model.MAX_NOTICE_WEEKS
import io.github.tardosakan.jobfinder.model.SalaryMode
import io.github.tardosakan.jobfinder.model.StartMode
import java.io.IOException
import java.time.LocalDate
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

/** Which apply detail a text box holds ([WEEKS]: the weeks of notice, digits only). */
enum class ApplyDetail { SALARY, START, SIGN_OFF, WEEKS }

/**
 * Settings → Apply details.
 *
 * @property details what the boxes and choices hold now (typed, maybe not saved yet).
 * @property weeks the weeks-of-notice box's text ([ApplyDetails.startWeeks] keeps the last good number).
 * @property badWeeks Save found [weeks] out of 0..[MAX_NOTICE_WEEKS]: nothing was sent.
 * @property loaded the server's values arrived: the boxes and Save show.
 * @property saving a save is running: Save waits.
 * @property saved the last save went through ("Saved" shows until the next change).
 * @property notSaved the last save failed; the typed text stays for another try.
 * @property unreachable the details couldn't be loaded (no server set, or no answer).
 */
data class ApplyDetailsUiState(
    val details: ApplyDetails = ApplyDetails(),
    val weeks: String = details.startWeeks.toString(),
    val badWeeks: Boolean = false,
    val loaded: Boolean = false,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val notSaved: Boolean = false,
    val unreachable: Boolean = false
)

/**
 * The apply details, kept on the server (the web's Settings shows the same): expected
 * salary, earliest start and the line under the name in apply emails. Unlike Pay, a box
 * is typed in, so nothing saves on each key (nor on a choice): Save sends them all.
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

    /**
     * [detail]'s box now holds [text] (cut at [APPLY_DETAIL_MAX], as the server would refuse
     * more; the weeks keep only digits, two at most).
     */
    fun type(detail: ApplyDetail, text: String) {
        if (detail == ApplyDetail.WEEKS) {
            val digits = text.filter { it.isDigit() }.take(2)
            state.update {
                it.copy(weeks = digits, badWeeks = false, saved = false, notSaved = false)
            }
            return
        }
        val cut = text.take(APPLY_DETAIL_MAX)
        changeDetails {
            when (detail) {
                ApplyDetail.SALARY -> it.copy(salary = cut)
                ApplyDetail.START -> it.copy(start = cut)
                else -> it.copy(signOff = cut)
            }
        }
    }

    /** How the expected salary is worked out. */
    fun chooseSalaryMode(mode: SalaryMode) = changeDetails { it.copy(salaryMode = mode) }

    /** How the earliest start is worked out. */
    fun chooseStartMode(mode: StartMode) = changeDetails { it.copy(startMode = mode) }

    /** The first day picked for [StartMode.DATE]. */
    fun pickDate(day: LocalDate) = changeDetails { it.copy(startDate = day) }

    private fun changeDetails(change: (ApplyDetails) -> ApplyDetails) {
        state.update { it.copy(details = change(it.details), saved = false, notSaved = false) }
    }

    /**
     * Sends them all (the texts trimmed); the boxes then hold what the server has. With
     * [StartMode.NOTICE], weeks out of 0..[MAX_NOTICE_WEEKS] stop it ([ApplyDetailsUiState.badWeeks]);
     * with another mode the hidden box's bad text is ignored (the last good number goes).
     */
    fun save() {
        val repository = repository ?: return
        val now = state.value
        if (!now.loaded || now.saving) return
        val weeks = now.weeks.toIntOrNull()?.takeIf { it in 0..MAX_NOTICE_WEEKS }
        if (weeks == null && now.details.startMode == StartMode.NOTICE) {
            state.update { it.copy(badWeeks = true, saved = false, notSaved = false) }
            return
        }
        state.update { it.copy(saving = true, badWeeks = false, saved = false, notSaved = false) }
        val sent = now.details.let {
            it.copy(
                salary = it.salary.trim(),
                start = it.start.trim(),
                signOff = it.signOff.trim(),
                startWeeks = weeks ?: it.startWeeks
            )
        }
        viewModelScope.launch {
            try {
                val saved = repository.setApplyDetails(sent)
                state.update {
                    it.copy(
                        details = saved,
                        weeks = saved.startWeeks.toString(),
                        saving = false,
                        saved = true
                    )
                }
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
