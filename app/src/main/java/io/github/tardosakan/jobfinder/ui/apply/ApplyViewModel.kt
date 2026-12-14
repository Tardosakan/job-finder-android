package io.github.tardosakan.jobfinder.ui.apply

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.files.ApplyFiles
import io.github.tardosakan.jobfinder.model.ApplyKit
import io.github.tardosakan.jobfinder.model.ApplyRoute
import io.github.tardosakan.jobfinder.ui.feed.Problem
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * The Apply screen of saved decision [decisionId]: loads its kit, changes its route, and
 * gets everything ready for the outside app the route needs. The app never sends anything
 * itself (the plan's rule): it opens the mail app or the apply page, and the last tap is
 * the person's.
 *
 * The PDF is fetched before anything opens: marking the job applied drops it on the server.
 * After an outside app was opened ([launched]), the next return to the app ([resumed])
 * asks "Did you apply?".
 *
 * @param repository `null`: no usable server address ([Problem.NoServer]).
 * @param cvs where the PDF comes from (the same route the check screen's Open PDF uses).
 * @param files where the PDF goes: the mail app's copy, Downloads.
 */
@HiltViewModel(assistedFactory = ApplyViewModel.Factory::class)
class ApplyViewModel @AssistedInject constructor(
    @Assisted private val decisionId: Long,
    private val repository: FeedRepository?,
    private val cvs: CvRepository?,
    private val files: ApplyFiles,
    private val errorLog: ErrorLog = ErrorLog { _, _ -> }
) : ViewModel() {
    private val state = MutableStateFlow(
        if (repository == null) ApplyUiState(problem = Problem.NoServer) else ApplyUiState()
    )
    val uiState: StateFlow<ApplyUiState> = state.asStateFlow()

    // An outside app was opened: the next return to the front asks "Did you apply?".
    private var awayForApply = false

    init {
        refresh()
    }

    /** Loads the kit (again, after a failure: Try again). */
    fun refresh() {
        val repository = repository ?: return
        state.update { it.copy(problem = null) }
        viewModelScope.launch {
            try {
                val kit = repository.applyKit(decisionId)
                state.update { it.copy(kit = kit) }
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
        errorLog.log("Couldn't load the apply kit", e)
        state.update { it.copy(problem = Problem.LoadFailed) }
    }

    /** Picks [route] by hand; `null` lets the app pick again. The kit changes on the answer. */
    fun setRoute(route: ApplyRoute?) {
        val repository = repository ?: return
        if (state.value.busy) return
        state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val kit = repository.setRoute(decisionId, route)
                state.update { it.copy(kit = kit) }
            } catch (e: IOException) {
                notice("Couldn't change the route", e, ApplyNotice.RouteFailed)
            } catch (e: HttpException) {
                notice("Couldn't change the route", e, ApplyNotice.RouteFailed)
            } catch (e: SerializationException) {
                notice("Couldn't change the route", e, ApplyNotice.RouteFailed)
            } finally {
                state.update { it.copy(busy = false) }
            }
        }
    }

    /**
     * The route's main action: Email fetches the PDF and opens the mail app with it; Quick
     * apply saves it to Downloads, then opens the apply page; Form opens the apply page.
     * Nothing without an approved CV.
     */
    fun apply() {
        val kit = state.value.kit ?: return
        if (!kit.hasCv || state.value.busy) return
        when (kit.route) {
            ApplyRoute.EMAIL -> {
                val to = kit.email ?: return
                withPdf(kit) { name, pdf ->
                    val attachment = files.forMail(name, pdf)
                    ApplyLaunch.Email(to, kit.subject, kit.body, attachment)
                }
            }

            ApplyRoute.QUICK -> withPdf(kit) { name, pdf ->
                files.toDownloads(name, pdf)
                if (kit.url.isBlank()) null else ApplyLaunch.Browser(kit.url)
            }

            ApplyRoute.FORM -> if (kit.url.isNotBlank()) {
                state.update { it.copy(launch = ApplyLaunch.Browser(kit.url)) }
            }
        }
    }

    /** Download CV: the PDF into Downloads, then a snackbar says so. */
    fun downloadCv() {
        val kit = state.value.kit ?: return
        if (!kit.hasCv || state.value.busy) return
        withPdf(kit) { name, pdf ->
            files.toDownloads(name, pdf)
            null
        }
    }

    /**
     * Fetches the CV's PDF, then [use]s it (named as the server names it); [use]'s answer is
     * the app to open, `null`: none (the CV went to Downloads).
     */
    private fun withPdf(kit: ApplyKit, use: suspend (String, ByteArray) -> ApplyLaunch?) {
        val cvs = cvs ?: return
        val id = kit.tailoredId ?: return
        val name = kit.pdfName ?: return
        state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val launch = use(name, cvs.pdf(id))
                state.update {
                    if (launch == null) {
                        it.copy(notice = ApplyNotice.Downloaded)
                    } else {
                        it.copy(launch = launch)
                    }
                }
            } catch (e: IOException) {
                notice("Couldn't get the CV ready", e, ApplyNotice.CvFailed)
            } catch (e: HttpException) {
                notice("Couldn't get the CV ready", e, ApplyNotice.CvFailed)
            } catch (e: SecurityException) {
                // Android 8-9 with the storage permission refused.
                notice("Couldn't get the CV ready", e, ApplyNotice.CvFailed)
            } finally {
                state.update { it.copy(busy = false) }
            }
        }
    }

    /** The screen opened the outside app: coming back asks "Did you apply?". */
    fun launched() {
        awayForApply = true
        state.update { it.copy(launch = null) }
    }

    /** No app opens it: nothing was opened, so nothing to ask later. */
    fun launchFailed() {
        state.update { it.copy(launch = null, notice = ApplyNotice.NoApp) }
    }

    /** The app is in front again; after an outside app, "Did you apply?" shows. */
    fun resumed() {
        if (!awayForApply) return
        awayForApply = false
        state.update { it.copy(askApplied = true) }
    }

    /** "Not yet": the question goes, the job stays to apply. */
    fun notYet() {
        state.update { it.copy(askApplied = false) }
    }

    /**
     * Marks the job applied ("Yes, mark applied", or the screen's own button); then the
     * screen goes back to Saved, where it has moved to Applied.
     */
    fun markApplied() {
        val repository = repository ?: return
        if (state.value.busy) return
        state.update { it.copy(busy = true, askApplied = false) }
        viewModelScope.launch {
            try {
                repository.markApplied(decisionId)
                state.update { it.copy(done = true) }
            } catch (e: IOException) {
                notice("Couldn't mark applied", e, ApplyNotice.MarkFailed)
            } catch (e: HttpException) {
                notice("Couldn't mark applied", e, ApplyNotice.MarkFailed)
            } catch (e: SerializationException) {
                notice("Couldn't mark applied", e, ApplyNotice.MarkFailed)
            } finally {
                state.update { it.copy(busy = false) }
            }
        }
    }

    private fun notice(message: String, e: Exception, notice: ApplyNotice) {
        errorLog.log(message, e)
        state.update { it.copy(notice = notice) }
    }

    /** The screen showed [notice]; it goes, unless a newer one came meanwhile. */
    fun noticeShown(notice: ApplyNotice) {
        state.update { if (it.notice == notice) it.copy(notice = null) else it }
    }

    @AssistedFactory
    interface Factory {
        fun create(decisionId: Long): ApplyViewModel
    }
}
