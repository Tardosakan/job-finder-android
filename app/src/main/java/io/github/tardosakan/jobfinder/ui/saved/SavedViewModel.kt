package io.github.tardosakan.jobfinder.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.Reading
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.ui.feed.Problem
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

/**
 * Loads the Saved list and holds what the screen shows ([uiState]); the same shape as
 * `FeedViewModel`. One is made per visit to the Saved tab, so each visit loads afresh (a
 * job just liked in the Feed is there).
 *
 * Mark applied is not optimistic, unlike the Feed's decisions: the row's button waits
 * ([SavedUiState.Ready.marking]) and the row changes when the server answers with the date.
 *
 * @param repository `null`: no usable server address; the state stays [Problem.NoServer].
 * @param errorLog told about each failure that is a fault (the app writes it to Logcat).
 */
@HiltViewModel
class SavedViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    // A visit after the first starts with the last list (no spinner) while it loads afresh.
    private val state =
        MutableStateFlow(
            when (val last = repository?.lastSaved) {
                null -> if (repository ==
                    null
                ) {
                    SavedUiState.Error(Problem.NoServer)
                } else {
                    SavedUiState.Loading
                }

                else -> SavedUiState.Ready(last)
            }
        )
    val uiState: StateFlow<SavedUiState> = state.asStateFlow()

    private var loading: Job? = null

    // A load was asked for while one ran (the add, an edit, a poll): it comes after that one,
    // which may have started before the change.
    private var loadAgain = false

    // ... and one of those asks was a pull: its spinner shows until the load after this one.
    private var loadAgainLoud = false
    private var polling: Job? = null

    // Jobs removed during this visit: a load that started before the removal still
    // has them, and a removed job never comes back (the server deleted it).
    private val removed = mutableSetOf<Long>()

    init {
        refresh(quiet = true)
    }

    /**
     * Loads the list again (pull to refresh); does nothing with no server. Asked while a load
     * runs, one load follows it (however many times it was asked): quiet unless a pull asked,
     * whose spinner then shows at once and stays until that load's own answer (a failure of
     * the running one says nothing). A [quiet] load (the poll, after "Make CV") shows no
     * spinner.
     */
    fun refresh(quiet: Boolean = false) {
        if (repository == null) return
        if (loading?.isActive == true) {
            loadAgain = true
            if (!quiet) {
                loadAgainLoud = true
                editReady { it.copy(refreshing = true, refreshFailed = false) }
            }
            return
        }
        state.update {
            if (it is SavedUiState.Ready) {
                if (quiet) it else it.copy(refreshing = true, refreshFailed = false)
            } else {
                SavedUiState.Loading
            }
        }
        loading = viewModelScope.launch {
            try {
                val jobs = repository.saved().filterNot { it.decisionId in removed }
                // A mark still running and a notice not shown yet both stay.
                state.update {
                    val ready = it as? SavedUiState.Ready
                    SavedUiState.Ready(
                        jobs,
                        refreshing = loadAgainLoud,
                        marking = ready?.marking.orEmpty(),
                        notice = ready?.notice
                    )
                }
                pollWhileMaking(jobs)
            } catch (e: IOException) {
                loadFailed(e)
            } catch (e: HttpException) {
                loadFailed(e)
            } catch (e: SerializationException) {
                loadFailed(e)
            } finally {
                loading = null
                if (loadAgain) {
                    val quiet = !loadAgainLoud
                    loadAgain = false
                    loadAgainLoud = false
                    refresh(quiet = quiet)
                }
            }
        }
    }

    /**
     * While a CV is being made or drawn, or an added job is being read, loads again after
     * [SAVED_POLL_MS] (the icon or the reading line changes).
     */
    private fun pollWhileMaking(jobs: List<SavedJob>) {
        polling?.cancel()
        val busy = jobs.any {
            it.cv.stage == CvStage.MAKING ||
                it.cv.stage == CvStage.RENDERING ||
                it.reading == Reading.READING
        }
        if (!busy) return
        polling = viewModelScope.launch {
            delay(SAVED_POLL_MS)
            refresh(quiet = true)
        }
    }

    /**
     * Asks for a CV for saved decision [decisionId] ("Make CV", "Try again"), then loads the
     * list again, which shows it being made. A refusal (409: one is already being made, the
     * job was applied to) or a failure says so in the snackbar.
     */
    fun makeCv(decisionId: Long) {
        if (repository == null) return
        viewModelScope.launch {
            try {
                repository.makeCv(decisionId)
                refresh(quiet = true)
            } catch (e: IOException) {
                makeCvFailed(e)
            } catch (e: HttpException) {
                makeCvFailed(e)
            }
        }
    }

    private fun makeCvFailed(e: Exception) {
        errorLog.log("Couldn't ask for a CV", e)
        editReady { it.copy(notice = SavedNotice.MakeCvFailed) }
    }

    private fun loadFailed(e: Exception) {
        errorLog.log("Couldn't load or mark Saved", e)
        state.update {
            if (it is SavedUiState.Ready) {
                // A pull waiting for the next load keeps its spinner: its answer comes next.
                if (loadAgainLoud) it else it.copy(refreshing = false, refreshFailed = true)
            } else {
                SavedUiState.Error(Problem.LoadFailed)
            }
        }
    }

    /**
     * Marks the job of decision [decisionId] applied. Its button waits meanwhile; a second
     * tap then does nothing. A 404 or 409 means it is no longer saved: the row goes.
     */
    fun markApplied(decisionId: Long) {
        val ready = state.value as? SavedUiState.Ready ?: return
        if (repository == null || decisionId in ready.marking) return
        editReady { it.copy(marking = it.marking + decisionId) }
        viewModelScope.launch {
            try {
                val applied = repository.markApplied(decisionId)
                // By id, on whatever list is there now: a refresh may have changed it.
                editReady { it.copy(jobs = it.jobs.markedApplied(decisionId, applied)) }
            } catch (e: IOException) {
                markFailed(e)
            } catch (e: HttpException) {
                if (e.code() == 404 || e.code() == 409) {
                    editReady {
                        it.copy(
                            jobs = it.jobs.filterNot { job -> job.decisionId == decisionId },
                            notice = SavedNotice.NotSaved
                        )
                    }
                } else {
                    markFailed(e)
                }
            } catch (e: SerializationException) {
                markFailed(e)
            } finally {
                editReady { it.copy(marking = it.marking - decisionId) }
            }
        }
    }

    private fun markFailed(e: Exception) {
        errorLog.log("Couldn't load or mark Saved", e)
        editReady { it.copy(notice = SavedNotice.MarkFailed) }
    }

    /** Has the worker read added job [decisionId] again ("Try again"), then loads again. */
    fun readAgain(decisionId: Long) = addedAction(decisionId, busyIsFine = true) {
        it.readAgain(decisionId)
    }

    /** Sets added job [decisionId]'s [title] and [company] (the ⋮ menu's Edit). */
    fun editHeading(decisionId: Long, title: String, company: String) =
        addedAction(decisionId) { it.setHeading(decisionId, title.trim(), company.trim()) }

    /**
     * Removes saved job [decisionId], found or added (the ⋮ menu's Remove, after its
     * confirm). Its row goes once the server said yes; a 409 (applied meanwhile) says so and
     * keeps it.
     */
    fun remove(decisionId: Long) = addedAction(decisionId) {
        it.removeSaved(decisionId)
        removed += decisionId
        editReady { ready ->
            ready.copy(
                jobs = ready.jobs.filterNot { job ->
                    job.decisionId ==
                        decisionId
                }
            )
        }
    }

    /**
     * Runs [action] for saved job [decisionId] (an added job's, or Remove), then loads again quietly. A 404 (gone
     * meanwhile) takes the row out with [SavedNotice.NotSaved]; a 409 is
     * [SavedNotice.RemoveApplied] (Remove: applied meanwhile), or with [busyIsFine] (Try
     * again: already being read) only a reload; anything else [SavedNotice.ActionFailed].
     */
    private fun addedAction(
        decisionId: Long,
        busyIsFine: Boolean = false,
        action: suspend (FeedRepository) -> Unit
    ) {
        if (repository == null) return
        viewModelScope.launch {
            try {
                action(repository)
                refresh(quiet = true)
            } catch (e: IOException) {
                actionFailed(e, SavedNotice.ActionFailed)
            } catch (e: HttpException) {
                when (e.code()) {
                    404 -> editReady {
                        it.copy(
                            jobs = it.jobs.filterNot { job -> job.decisionId == decisionId },
                            notice = SavedNotice.NotSaved
                        )
                    }

                    409 -> if (busyIsFine) {
                        refresh(quiet = true)
                    } else {
                        actionFailed(e, SavedNotice.RemoveApplied)
                    }

                    else -> actionFailed(e, SavedNotice.ActionFailed)
                }
            }
        }
    }

    private fun actionFailed(e: Exception, notice: SavedNotice) {
        errorLog.log("Couldn't change an added job", e)
        editReady { it.copy(notice = notice) }
    }

    /** The screen showed [notice]; it goes, unless a newer one came meanwhile. */
    fun noticeShown(notice: SavedNotice) {
        editReady { if (it.notice == notice) it.copy(notice = null) else it }
    }

    /** Changes the state only while it is Ready (the only state with rows to mark). */
    private fun editReady(change: (SavedUiState.Ready) -> SavedUiState.Ready) {
        state.update { if (it is SavedUiState.Ready) change(it) else it }
    }
}

/** How often Saved loads again while a CV is being made: the worker takes a minute or so. */
internal const val SAVED_POLL_MS = 10_000L
