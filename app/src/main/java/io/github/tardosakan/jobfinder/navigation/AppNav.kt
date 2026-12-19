package io.github.tardosakan.jobfinder.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.ui.SettingsViewModel
import io.github.tardosakan.jobfinder.ui.feed.FeedViewModel
import io.github.tardosakan.jobfinder.ui.me.MeRoute
import io.github.tardosakan.jobfinder.ui.status.StatusViewModel

/**
 * The app's screens and how to move between them. The back stack is a list of keys the
 * app owns: tapping a row adds a [JobKey], the Feed's Saved button puts [SavedKey] on the
 * Feed, Back removes the top one, and [NavDisplay] shows whatever is on top. Each screen
 * draws its own top bar (as the web: no bottom tab bar). The screens themselves are in
 * `Entries.kt` ([jobEntries], [cvEntries], [choiceEntries]).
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
    // Out here as well, so a save outlives Settings (see SettingsModels).
    val models = settingsModels()
    // A new language: the server's own words (salaries, ages, reasons, the run) follow it.
    val reloadWords = {
        feed.refresh(quiet = true)
        status.refresh()
    }
    LaunchedEffect(Unit) { models.language.load(reloadWords) }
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
    val openPdf = pdfOpener(errorLog)
    val openUrl = urlOpener(errorLog)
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
                            jobEntries(backStack, feed, status, openUrl, onMe = { meOpen = true })
                            cvEntries(backStack, openUrl, openPdf)
                            choiceEntries(backStack, settings, models, feed, reloadWords)
                        }
                )
                MeMenu(
                    open = meOpen,
                    onClose = { meOpen = false },
                    settings = settings,
                    status = status,
                    backStack = backStack
                )
                // Over the screens: no tap reaches the Feed while Saved grows.
                TapGuard()
            }
        }
    }
}

/**
 * Me, over the Feed; its items close it as their screen opens on the Feed. Back closes the
 * menu first (its handler is composed after NavDisplay, so it comes first).
 */
@Composable
private fun BoxScope.MeMenu(
    open: Boolean,
    onClose: () -> Unit,
    settings: SettingsViewModel,
    status: StatusViewModel,
    backStack: MutableList<NavKey>
) {
    SideMenu(
        open = open,
        onClose = onClose,
        closeLabel = stringResource(R.string.me_close)
    ) {
        val fromMe: (() -> Unit) -> () -> Unit = { go ->
            {
                onClose()
                go()
            }
        }
        MeRoute(
            settings,
            status,
            onBack = onClose,
            onFilters = fromMe { backStack.openFilters() },
            onSearches = fromMe { backStack.openFromMe(SearchesKey) },
            onMasterCv = fromMe { backStack.openFromMe(MasterCvKey) },
            onPhoto = fromMe { backStack.openFromMe(PhotoKey) },
            onSettings = fromMe { backStack.openFromMe(SettingsKey) }
        )
    }
    BackHandler(enabled = open, onBack = onClose)
}
