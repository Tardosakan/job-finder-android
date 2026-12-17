package io.github.tardosakan.jobfinder.navigation

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.files.PICKER_AUTHORITY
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
import io.github.tardosakan.jobfinder.ui.me.MeRoute
import io.github.tardosakan.jobfinder.ui.me.PayViewModel
import io.github.tardosakan.jobfinder.ui.me.SettingsRoute
import io.github.tardosakan.jobfinder.ui.saved.SavedRoute
import io.github.tardosakan.jobfinder.ui.saved.SavedViewModel
import io.github.tardosakan.jobfinder.ui.searches.SearchesRoute
import io.github.tardosakan.jobfinder.ui.searches.SearchesViewModel
import io.github.tardosakan.jobfinder.ui.status.StatusViewModel

/**
 * The app's screens and how to move between them. The back stack is a list of keys the
 * app owns: tapping a row adds a [JobKey], the Feed's Saved button puts [SavedKey] on the
 * Feed, Back removes the top one, and [NavDisplay] shows whatever is on top. Each screen
 * draws its own top bar (as the web: no bottom tab bar).
 *
 * Hilt makes each screen's ViewModel (`hiltViewModel()`), in the store of the place it is
 * asked for: here for the Feed and the run status (shared by several screens), inside an
 * entry for Saved and a job's detail.
 *
 * @param errorLog where a link that can't be opened is noted (the ViewModels log their own).
 * @param settings the kept choices, made in the Activity (it needs the theme first): Me
 *   shows and changes them.
 */
@Composable
fun AppNav(
    errorLog: ErrorLog,
    settings: SettingsViewModel,
    open: NavKey? = null,
    onOpened: () -> Unit = {}
) {
    // Saved when the phone turns or Android stops the app in the background.
    val backStack = rememberNavBackStack(FeedKey)
    // Out here, not in the Feed's entry: the detail decides jobs through it too. The
    // Activity keeps it (also across a turn of the phone); the Feed is never popped anyway,
    // so it lives as long as before.
    val feed: FeedViewModel = hiltViewModel()
    // Out here too: the Feed, Saved and Me show the same run.
    val status: StatusViewModel = hiltViewModel()
    // Out here as well: a pay save must outlive Settings (Back right after a tap would
    // cancel it in the entry's store, and the Feed would never reload).
    val pay: PayViewModel = hiltViewModel()
    // Out here too: the account's language applies at the start (the web may have changed
    // it), and a save outlives Settings as Pay's does.
    val language: LanguageViewModel = hiltViewModel()
    // Out here as well, so a save outlives Settings as Pay's does.
    val cvAuto: CvAutoViewModel = hiltViewModel()
    // Out here as well, so a save outlives Settings as Pay's does.
    val autoApprove: AutoApproveViewModel = hiltViewModel()
    // Out here as well, so a save outlives Settings as Pay's does.
    val applyDetails: ApplyDetailsViewModel = hiltViewModel()
    // A new language: the server's own words (salaries, ages, reasons, the run) follow it.
    val reloadWords = {
        feed.refresh(quiet = true)
        status.refresh()
    }
    LaunchedEffect(Unit) { language.load(reloadWords) }
    // A notification's tap (after the ViewModels: the Feed's tap reloads both).
    // Me: a side menu over the Feed (as Telegram's), not a screen of its own.
    var meOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open != null) meOpen = false
        val opened = backStack.openFromNotification(open) {
            feed.refresh()
            status.refresh()
        }
        if (opened) onOpened()
    }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    // An approved CV in the phone's PDF viewer, through the file picker's provider: the
    // copy it makes is deleted when the viewer closes it.
    val openPdf: (Long) -> Unit = { id ->
        val uri = DocumentsContract.buildDocumentUri(PICKER_AUTHORITY, id.toString())
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/pdf")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            context.startActivity(view)
        } catch (e: ActivityNotFoundException) {
            errorLog.log("No app opens a PDF", e)
        }
    }
    // An ad in the browser (Saved's rows, the check screen's "Open ad").
    val openUrl: (String) -> Unit = { url ->
        // Throws when no app can open it: nothing to do but note it.
        try {
            uriHandler.openUri(url)
        } catch (e: IllegalArgumentException) {
            errorLog.log("Couldn't open $url", e)
        }
    }
    // Where the Feed's Saved and Me icons are, and whether this change of screen grows.
    val origins = remember { IconOrigins() }
    // A job's title flies from the Feed into its detail and back (sharedTitle()).
    SharedTransitionLayout {
        CompositionLocalProvider(
            LocalIconOrigins provides origins,
            LocalSharedTransitionScope provides this
        ) {
            Box {
                NavDisplay(
                    backStack = backStack,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    onBack = { backStack.removeLastOrNull() },
                    // Saved and Me grow out of their icon on the Feed and shrink back into it (also
                    // with the back gesture); every other screen slides, every way back the same.
                    transitionSpec = {
                        origins.motion = motionFor(initialState.topKey(), targetState.topKey())
                        if (origins.motion == Motion.GROW) growOpen() else forwardSlide()
                    },
                    popTransitionSpec = {
                        origins.motion = motionFor(initialState.topKey(), targetState.topKey())
                        if (origins.motion == Motion.GROW) growClose() else backSlide()
                    },
                    predictivePopTransitionSpec = {
                        origins.motion = motionFor(initialState.topKey(), targetState.topKey())
                        if (origins.motion == Motion.GROW) growClose() else backSlide()
                    },
                    // Each screen on the stack keeps its own saved state (the Feed's scroll spot) and
                    // its own ViewModels, which go when the screen is popped.
                    entryDecorators =
                        listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator()
                        ),
                    entryProvider =
                        entryProvider {
                            // These three carry their own key, so the specs above know who is on top.
                            entry<FeedKey>(metadata = mapOf(TOP_KEY to FeedKey)) {
                                FeedRoute(
                                    feed,
                                    status,
                                    onJobClick = { backStack.openJob(it) },
                                    onSaved = { backStack.openSaved() },
                                    onFilters = { backStack.openFilters() },
                                    onMe = { meOpen = true }
                                )
                            }
                            entry<SavedKey>(metadata = mapOf(TOP_KEY to SavedKey)) {
                                // Made in this entry's store: it goes when Saved is left, so each visit
                                // loads afresh.
                                val saved: SavedViewModel = hiltViewModel()
                                Box(Modifier.fillMaxSize().growsFrom(SavedKey)) {
                                    SavedRoute(
                                        saved,
                                        status,
                                        onBack = { backStack.close(SavedKey) },
                                        onAdd = { backStack.openAddJob() },
                                        onCheckCv = { backStack.openCheckCv(it) },
                                        onApply = { backStack.openApply(it.decisionId, it.title) },
                                        // A job applied to (the company may call) or added by hand (it may
                                        // have no link) opens its detail; another one its ad in the browser.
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
                                // Its own store: the typed paste goes with the form, and turning the
                                // phone keeps it (SavedStateHandle).
                                AddJobRoute(hiltViewModel()) { backStack.close(AddJobKey) }
                            }
                            entry<JobKey> { key ->
                                val feedState by feed.uiState.collectAsStateWithLifecycle()
                                // The id is known only now: Hilt fills in the rest (assisted injection).
                                val detail =
                                    hiltViewModel<JobDetailViewModel, JobDetailViewModel.Factory>(
                                        creationCallback = { it.create(key.id) }
                                    )
                                // The Feed's own title for it, shown while the detail loads.
                                val known =
                                    (feedState as? FeedUiState.Ready)?.jobs
                                        ?.firstOrNull { it.id == key.id }
                                        ?.let { KnownTitle(it.id, it.title) }
                                JobDetailRoute(
                                    detail,
                                    known = known,
                                    canDecide = !key.fromSaved && feedState.canDecide(),
                                    onBack = { backStack.close(key) },
                                    onViewCv = { backStack.openCheckCv(it) },
                                    // Only the tap that closes the detail decides: a fast second tap
                                    // would get "already decided" and hide the Undo.
                                    onDecide = { swipe ->
                                        if (backStack.close(key)) feed.decide(key.id, swipe)
                                    }
                                )
                            }
                            entry<FiltersKey> {
                                // Made in this entry's store, as Saved's: each visit loads afresh.
                                val filters: FiltersViewModel = hiltViewModel()
                                FiltersRoute(filters, onBack = { backStack.close(FiltersKey) })
                            }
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
                                val item =
                                    hiltViewModel<CvItemViewModel, CvItemViewModel.Factory>(
                                        creationCallback = { it.create(key) }
                                    )
                                CvItemRoute(item, onClose = { backStack.close(key) })
                            }
                            entry<CheckCvKey> { key ->
                                val check =
                                    hiltViewModel<CheckCvViewModel, CheckCvViewModel.Factory>(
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
                                val apply =
                                    hiltViewModel<ApplyViewModel, ApplyViewModel.Factory>(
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
                            entry<SearchesKey> {
                                // Made in this entry's store: each visit loads afresh.
                                val searches: SearchesViewModel = hiltViewModel()
                                SearchesRoute(searches, onBack = { backStack.close(SearchesKey) })
                            }
                            entry<PhotoKey> {
                                val photo: PhotoViewModel = hiltViewModel()
                                PhotoRoute(photo, onBack = { backStack.close(PhotoKey) })
                            }
                            entry<SettingsKey> {
                                // Each visit reads the choice afresh: it may have changed on the web.
                                LaunchedEffect(Unit) {
                                    pay.load()
                                    cvAuto.load()
                                    autoApprove.load()
                                    applyDetails.load()
                                    language.load(reloadWords)
                                }
                                SettingsRoute(
                                    settings,
                                    cvAuto,
                                    autoApprove,
                                    pay,
                                    language,
                                    applyDetails,
                                    // A new pay choice: the kept Feed reloads its salaries quietly.
                                    onPayChanged = { feed.refresh(quiet = true) },
                                    onLanguageChanged = reloadWords,
                                    onBack = { backStack.close(SettingsKey) }
                                )
                            }
                        }
                )
                // Me, over the Feed; its items close it as their screen opens on the Feed.
                SideMenu(
                    open = meOpen,
                    onClose = { meOpen = false },
                    closeLabel = stringResource(R.string.me_close)
                ) {
                    val fromMe: (() -> Unit) -> () -> Unit = { go ->
                        {
                            meOpen = false
                            go()
                        }
                    }
                    MeRoute(
                        settings,
                        status,
                        onBack = { meOpen = false },
                        onFilters = fromMe { backStack.openFilters() },
                        onSearches = fromMe { backStack.openFromMe(SearchesKey) },
                        onMasterCv = fromMe { backStack.openFromMe(MasterCvKey) },
                        onPhoto = fromMe { backStack.openFromMe(PhotoKey) },
                        onSettings = fromMe { backStack.openFromMe(SettingsKey) }
                    )
                }
                // Back closes the menu first (composed after NavDisplay, so it comes first).
                BackHandler(enabled = meOpen) { meOpen = false }
                // Over the screens: no tap reaches the Feed while Saved grows.
                TapGuard()
            }
        }
    }
}
