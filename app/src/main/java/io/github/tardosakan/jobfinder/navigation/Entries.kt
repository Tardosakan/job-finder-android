package io.github.tardosakan.jobfinder.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.ui.SettingsViewModel
import io.github.tardosakan.jobfinder.ui.add.AddJobRoute
import io.github.tardosakan.jobfinder.ui.apply.ApplyJobRoute
import io.github.tardosakan.jobfinder.ui.apply.ApplyViewModel
import io.github.tardosakan.jobfinder.ui.cv.CheckCvRoute
import io.github.tardosakan.jobfinder.ui.cv.CheckCvViewModel
import io.github.tardosakan.jobfinder.ui.cv.CvItemRoute
import io.github.tardosakan.jobfinder.ui.cv.CvItemViewModel
import io.github.tardosakan.jobfinder.ui.cv.MasterCvRoute
import io.github.tardosakan.jobfinder.ui.cv.MasterCvViewModel
import io.github.tardosakan.jobfinder.ui.cv.PhotoRoute
import io.github.tardosakan.jobfinder.ui.cv.PhotoViewModel
import io.github.tardosakan.jobfinder.ui.detail.JobDetailRoute
import io.github.tardosakan.jobfinder.ui.detail.JobDetailViewModel
import io.github.tardosakan.jobfinder.ui.detail.KnownTitle
import io.github.tardosakan.jobfinder.ui.feed.FeedRoute
import io.github.tardosakan.jobfinder.ui.feed.FeedUiState
import io.github.tardosakan.jobfinder.ui.feed.FeedViewModel
import io.github.tardosakan.jobfinder.ui.feed.canDecide
import io.github.tardosakan.jobfinder.ui.filters.FiltersRoute
import io.github.tardosakan.jobfinder.ui.filters.FiltersViewModel
import io.github.tardosakan.jobfinder.ui.me.ApplyDetailsViewModel
import io.github.tardosakan.jobfinder.ui.me.AutoApproveViewModel
import io.github.tardosakan.jobfinder.ui.me.CvAutoViewModel
import io.github.tardosakan.jobfinder.ui.me.LanguageViewModel
import io.github.tardosakan.jobfinder.ui.me.PayViewModel
import io.github.tardosakan.jobfinder.ui.me.SettingsRoute
import io.github.tardosakan.jobfinder.ui.saved.SavedRoute
import io.github.tardosakan.jobfinder.ui.saved.SavedViewModel
import io.github.tardosakan.jobfinder.ui.searches.SearchesRoute
import io.github.tardosakan.jobfinder.ui.searches.SearchesViewModel
import io.github.tardosakan.jobfinder.ui.status.StatusViewModel

/**
 * Settings' server choices. Made in [AppNav]'s store, not in Settings' entry, so a save
 * outlives Settings (Back right after a tap would cancel it in the entry's store), and the
 * account's language applies at the start (the web may have changed it).
 */
class SettingsModels(
    val pay: PayViewModel,
    val language: LanguageViewModel,
    val cvAuto: CvAutoViewModel,
    val autoApprove: AutoApproveViewModel,
    val applyDetails: ApplyDetailsViewModel
) {
    /** Reads every choice afresh (Settings opening: they may have changed on the web). */
    fun loadAll(reloadWords: () -> Unit) {
        pay.load()
        cvAuto.load()
        autoApprove.load()
        applyDetails.load()
        language.load(reloadWords)
    }
}

/** [SettingsModels] in the store of the place it is called from (here: [AppNav]'s). */
@Composable
fun settingsModels(): SettingsModels {
    val pay: PayViewModel = hiltViewModel()
    val language: LanguageViewModel = hiltViewModel()
    val cvAuto: CvAutoViewModel = hiltViewModel()
    val autoApprove: AutoApproveViewModel = hiltViewModel()
    val applyDetails: ApplyDetailsViewModel = hiltViewModel()
    return remember(pay, language, cvAuto, autoApprove, applyDetails) {
        SettingsModels(pay, language, cvAuto, autoApprove, applyDetails)
    }
}

/**
 * The Feed, Saved, adding a job and a job's detail. The Feed and Saved carry their own key
 * in the metadata, so the transition specs know who is on top (Saved grows from its icon).
 */
fun EntryProviderScope<NavKey>.jobEntries(
    backStack: MutableList<NavKey>,
    feed: FeedViewModel,
    status: StatusViewModel,
    openUrl: (String) -> Unit,
    onMe: () -> Unit
) {
    entry<FeedKey>(metadata = mapOf(TOP_KEY to FeedKey)) {
        FeedRoute(
            feed,
            status,
            onJobClick = { backStack.openJob(it) },
            onSaved = { backStack.openSaved() },
            onFilters = { backStack.openFilters() },
            onMe = onMe
        )
    }
    entry<SavedKey>(metadata = mapOf(TOP_KEY to SavedKey)) {
        // Made in this entry's store: it goes when Saved is left, so each visit loads afresh.
        val saved: SavedViewModel = hiltViewModel()
        Box(Modifier.fillMaxSize().growsFrom(SavedKey)) {
            SavedRoute(
                saved,
                status,
                onBack = { backStack.close(SavedKey) },
                onAdd = { backStack.openAddJob() },
                onCheckCv = { backStack.openCheckCv(it) },
                onApply = { backStack.openApply(it.decisionId, it.title) },
                // A job applied to (the company may call) or added by hand (it may have no
                // link) opens its detail; another one its ad in the browser.
                onOpen = { job ->
                    if (job.added || job.stage == Stage.APPLIED) {
                        backStack.openJob(job.postingId, fromSaved = true)
                    } else {
                        openUrl(job.url)
                    }
                }
            )
        }
    }
    entry<AddJobKey> {
        // Its own store: the typed paste goes with the form, and turning the phone keeps it
        // (SavedStateHandle).
        AddJobRoute(hiltViewModel()) { backStack.close(AddJobKey) }
    }
    entry<JobKey> { key ->
        val feedState by feed.uiState.collectAsStateWithLifecycle()
        // The id is known only now: Hilt fills in the rest (assisted injection).
        val detail = hiltViewModel<JobDetailViewModel, JobDetailViewModel.Factory>(
            creationCallback = { it.create(key.id) }
        )
        // The Feed's own title for it, shown while the detail loads.
        val known = (feedState as? FeedUiState.Ready)?.jobs
            ?.firstOrNull { it.id == key.id }
            ?.let { KnownTitle(it.id, it.title) }
        JobDetailRoute(
            detail,
            known = known,
            canDecide = !key.fromSaved && feedState.canDecide(),
            onBack = { backStack.close(key) },
            onViewCv = { backStack.openCheckCv(it) },
            // Only the tap that closes the detail decides: a fast second tap would get
            // "already decided" and hide the Undo.
            onDecide = { swipe ->
                if (backStack.close(key)) feed.decide(key.id, swipe)
            }
        )
    }
}

/** The Master CV and its items, a tailored CV's check, applying, and the photo. */
fun EntryProviderScope<NavKey>.cvEntries(
    backStack: MutableList<NavKey>,
    openUrl: (String) -> Unit,
    openPdf: (Long) -> Unit
) {
    entry<MasterCvKey> {
        // Made in this entry's store: each visit loads afresh.
        val masterCv: MasterCvViewModel = hiltViewModel()
        MasterCvRoute(
            masterCv,
            onBack = { backStack.close(MasterCvKey) },
            onEditItem = { cvId, section, path ->
                // Only from the Master CV on top: a fast second tap opens none.
                if (backStack.lastOrNull() == MasterCvKey) {
                    backStack.add(CvItemKey(cvId, section, path))
                }
            }
        )
    }
    entry<CvItemKey> { key ->
        val item = hiltViewModel<CvItemViewModel, CvItemViewModel.Factory>(
            creationCallback = { it.create(key) }
        )
        CvItemRoute(item, onClose = { backStack.close(key) })
    }
    entry<CheckCvKey> { key ->
        val check = hiltViewModel<CheckCvViewModel, CheckCvViewModel.Factory>(
            creationCallback = { it.create(key.tailoredId) }
        )
        CheckCvRoute(
            check,
            onBack = { backStack.close(key) },
            onOpenAd = openUrl,
            onOpenPdf = { openPdf(key.tailoredId) }
        )
    }
    entry<ApplyKey> { key ->
        val apply = hiltViewModel<ApplyViewModel, ApplyViewModel.Factory>(
            creationCallback = { it.create(key.decisionId) }
        )
        ApplyJobRoute(
            apply,
            title = key.title,
            onBack = { backStack.close(key) },
            // Saved loads again as it shows: the job is under Applied now.
            onDone = { backStack.close(key) }
        )
    }
    entry<PhotoKey> {
        val photo: PhotoViewModel = hiltViewModel()
        PhotoRoute(photo, onBack = { backStack.close(PhotoKey) })
    }
}

/** Filters, My searches and Settings (opened from Me, or Filters from the Feed). */
fun EntryProviderScope<NavKey>.choiceEntries(
    backStack: MutableList<NavKey>,
    settings: SettingsViewModel,
    models: SettingsModels,
    feed: FeedViewModel,
    reloadWords: () -> Unit
) {
    entry<FiltersKey> {
        // Made in this entry's store, as Saved's: each visit loads afresh.
        val filters: FiltersViewModel = hiltViewModel()
        FiltersRoute(filters, onBack = { backStack.close(FiltersKey) })
    }
    entry<SearchesKey> {
        // Made in this entry's store: each visit loads afresh.
        val searches: SearchesViewModel = hiltViewModel()
        SearchesRoute(searches, onBack = { backStack.close(SearchesKey) })
    }
    entry<SettingsKey> {
        // Each visit reads the choices afresh: they may have changed on the web.
        LaunchedEffect(Unit) { models.loadAll(reloadWords) }
        SettingsRoute(
            settings,
            models.cvAuto,
            models.autoApprove,
            models.pay,
            models.language,
            models.applyDetails,
            // A new pay choice: the kept Feed reloads its salaries quietly.
            onPayChanged = { feed.refresh(quiet = true) },
            onLanguageChanged = reloadWords,
            onBack = { backStack.close(SettingsKey) }
        )
    }
}
