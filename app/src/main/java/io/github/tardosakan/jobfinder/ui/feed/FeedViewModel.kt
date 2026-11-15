package io.github.tardosakan.jobfinder.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.model.Swipe
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job as CoroutineJob // Job is also the app's job ad
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * Loads the Feed and holds what the screen shows ([uiState]). Android keeps one per screen,
 * also across a turn of the phone, so the jobs are loaded once, here in `init`, not by the
 * screen.
 *
 * @param repository `null`: no usable server address; the state stays [Problem.NoServer].
 * @param errorLog told about each failed load (the app writes it to Logcat; tests collect it).
 */
@HiltViewModel
class FeedViewModel @Inject constructor(
    private val repository: FeedRepository?,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    // Changed only in here; the screen gets the read-only view below.
    private val state = MutableStateFlow(initialState(repository))
    val uiState: StateFlow<FeedUiState> = state.asStateFlow()

    private var loading: CoroutineJob? = null

    /** The latest saved decision, for Undo: its id, and the row to put back where it was. */
    private data class Decided(val decisionId: Long, val job: Job?, val index: Int)

    private var last: Decided? = null
        set(value) {
            field = value
            undoable.value = value != null
        }
    private var undoing: CoroutineJob? = null

    // Apart from the state: the cards' Undo button follows it, the rows don't.
    private val undoable = MutableStateFlow(false)

    /** Whether there is a saved decision that [undo] can take back. */
    val canUndo: StateFlow<Boolean> = undoable.asStateFlow()

    // Above init: the first load reads it inside the constructor (Main.immediate).
    private var sort = FeedSort.SCORE

    init {
        refresh()
    }

    /**
     * Loads the feed again (pull to refresh); does nothing while a load runs or with no server.
     * [quiet] (a new pay choice: only the salary text changes): no spinner, a failure
     * leaves the jobs as they were without a word, and a load already running starts again
     * (it may have read the old choice).
     */
    fun refresh(quiet: Boolean = false) {
        if (repository == null) return
        if (loading?.isActive == true) {
            if (!quiet) return
            loading?.cancel()
        }
        if (!quiet) state.update { startedState(it) }
        loading = viewModelScope.launch {
            // Only these three: a CancellationException (the ViewModel is gone) must go on.
            try {
                val feed = repository.feed(sort.api)
                // A notice not shown yet stays: else the refresh would close its snackbar.
                state.update {
                    FeedUiState.Ready(
                        feed.jobs,
                        notice = (it as? FeedUiState.Ready)?.notice,
                        more = feed.more,
                        hidden = feed.hidden,
                        runInProgress = feed.runInProgress
                    )
                }
            } catch (e: IOException) {
                failed(e, quiet) // no network, Tailscale off, the Asus down
            } catch (e: HttpException) {
                failed(e, quiet) // the server answered with an error (403, 500…)
            } catch (e: SerializationException) {
                failed(e, quiet) // the JSON isn't what the app expects
            }
        }
    }

    /**
     * Loads the feed in [sort] order (List's chips; the Cards ask for [FeedSort.SCORE]); the
     * rows stay on screen meanwhile. A load in the old order is dropped. The same sort: nothing.
     */
    fun setSort(sort: FeedSort) {
        if (sort == this.sort) return
        this.sort = sort
        loading?.cancel()
        refresh()
    }

    private fun failed(e: Exception, quiet: Boolean = false) {
        errorLog.log("Couldn't load or save the feed", e)
        if (!quiet) state.update { failedState(it) }
    }

    /**
     * Decides job [id]: its row goes at once, then the server is told. Success remembers it
     * for [undo]; a 404 or 409 leaves the row gone (the server says it's no longer to
     * decide); any other failure puts the row back. Each ends in a [Notice].
     */
    fun decide(id: Long, swipe: Swipe) {
        val ready = state.value as? FeedUiState.Ready ?: return
        if (repository == null) return
        val index = ready.jobs.indexOfFirst { it.id == id }
        val job = ready.jobs.getOrNull(index) // null: not in the list, nothing to put back
        editReady { it.copy(jobs = it.jobs.without(id)) }
        viewModelScope.launch {
            try {
                val decisionId = repository.decide(id, swipe)
                last = Decided(decisionId, job, index)
                val notice = if (swipe == Swipe.LIKE) Notice.Liked else Notice.Passed
                // Again: a refresh while the save ran may have brought the row back.
                editReady { it.copy(jobs = it.jobs.without(id), notice = notice) }
            } catch (e: IOException) {
                saveFailed(e, job, index)
            } catch (e: HttpException) {
                when (e.code()) {
                    404 -> editReady { it.copy(notice = Notice.Gone) }
                    409 -> editReady { it.copy(notice = Notice.Refused) }
                    else -> saveFailed(e, job, index)
                }
            } catch (e: SerializationException) {
                saveFailed(e, job, index)
            }
        }
    }

    private fun saveFailed(e: Exception, job: Job?, index: Int) {
        errorLog.log("Couldn't load or save the feed", e)
        editReady {
            val jobs = if (job == null) it.jobs else it.jobs.putBack(job, index)
            it.copy(jobs = jobs, notice = Notice.SaveFailed)
        }
    }

    /** Undoes the latest decision and puts its row back; nothing to undo, or one running: ignored. */
    fun undo() {
        val decision = last ?: return
        if (repository == null || undoing?.isActive == true) return
        undoing = viewModelScope.launch {
            try {
                repository.undo(decision.decisionId)
                // A newer decision saved meanwhile keeps its Undo and its snackbar.
                val newest = last == decision
                if (newest) last = null
                editReady {
                    val job = decision.job
                    val jobs = if (job == null) it.jobs else it.jobs.putBack(job, decision.index)
                    it.copy(jobs = jobs, notice = if (newest) null else it.notice)
                }
            } catch (e: IOException) {
                undoFailed(e)
            } catch (e: HttpException) {
                if (e.code() == 409) {
                    // No longer the latest: trying again can't help (a newer one stays).
                    if (last == decision) last = null
                    editReady { it.copy(notice = Notice.UndoRefused) }
                } else {
                    undoFailed(e)
                }
            } catch (e: SerializationException) {
                undoFailed(e)
            }
        }
    }

    private fun undoFailed(e: Exception) {
        errorLog.log("Couldn't load or save the feed", e)
        editReady { it.copy(notice = Notice.UndoFailed) }
    }

    /** The screen showed [notice]; it goes, unless a newer one came meanwhile. */
    fun noticeShown(notice: Notice) {
        editReady { if (it.notice == notice) it.copy(notice = null) else it }
    }

    /** Changes the state only while it is Ready (the only state with rows to decide). */
    private fun editReady(change: (FeedUiState.Ready) -> FeedUiState.Ready) {
        state.update { if (it is FeedUiState.Ready) change(it) else it }
    }
}

/** Before the first load: [FeedUiState.Loading], or [Problem.NoServer] with no repository. */
private fun initialState(repository: FeedRepository?): FeedUiState =
    if (repository == null) FeedUiState.Error(Problem.NoServer) else FeedUiState.Loading

private fun List<Job>.without(id: Long): List<Job> = filterNot { it.id == id }
