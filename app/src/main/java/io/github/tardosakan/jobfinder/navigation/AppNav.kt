package io.github.tardosakan.jobfinder.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.ui.detail.JobDetailRoute
import io.github.tardosakan.jobfinder.ui.detail.JobDetailViewModel
import io.github.tardosakan.jobfinder.ui.feed.FeedRoute
import io.github.tardosakan.jobfinder.ui.feed.FeedViewModel
import io.github.tardosakan.jobfinder.ui.feed.canDecide
import io.github.tardosakan.jobfinder.ui.saved.SavedRoute
import io.github.tardosakan.jobfinder.ui.saved.SavedViewModel

/**
 * The app's screens and how to move between them. The back stack is a list of keys the
 * app owns: tapping a row adds a [JobKey], a tab sets [SavedKey] on the Feed or takes it
 * off, Back removes the top one, and [NavDisplay] shows whatever is on top. The tab bar
 * shows under the tabs, not under a job's detail (that has its own decision bar).
 *
 * Hilt makes each screen's ViewModel (`hiltViewModel()`), in the store of the place it is
 * asked for: here for the Feed, inside an entry for Saved and a job's detail.
 *
 * @param errorLog where a link that can't be opened is noted (the ViewModels log their own).
 */
@Composable
fun AppNav(header: String, errorLog: ErrorLog) {
    // Saved when the phone turns or Android stops the app in the background.
    val backStack = rememberNavBackStack(FeedKey)
    // Out here, not in the Feed's entry: the detail decides jobs through it too. The
    // Activity keeps it (also across a turn of the phone); the Feed is never popped anyway,
    // so it lives as long as before.
    val feed: FeedViewModel = hiltViewModel()
    val uriHandler = LocalUriHandler.current
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            backStack.currentTab()?.let { tab -> TabBar(tab, onTab = { backStack.openTab(it) }) }
        }
    ) { contentPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            // Each screen on the stack keeps its own saved state (the Feed's scroll spot) and
            // its own ViewModels, which go when the screen is popped.
            entryDecorators =
                listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator()
                ),
            entryProvider =
                entryProvider {
                    entry<FeedKey> {
                        FeedRoute(
                            feed,
                            header = header,
                            contentPadding = contentPadding,
                            onJobClick = { backStack.openJob(it) }
                        )
                    }
                    entry<SavedKey> {
                        // Made in this entry's store: it goes when Saved is left, so each visit
                        // loads afresh.
                        val saved: SavedViewModel = hiltViewModel()
                        SavedRoute(
                            saved,
                            contentPadding = contentPadding,
                            onOpen = { url ->
                                // Throws when no app can open it: nothing to do but note it.
                                try {
                                    uriHandler.openUri(url)
                                } catch (e: IllegalArgumentException) {
                                    errorLog.log("Couldn't open $url", e)
                                }
                            }
                        )
                    }
                    entry<JobKey> { key ->
                        val feedState by feed.uiState.collectAsStateWithLifecycle()
                        // The id is known only now: Hilt fills in the rest (assisted injection).
                        val detail =
                            hiltViewModel<JobDetailViewModel, JobDetailViewModel.Factory>(
                                creationCallback = { it.create(key.id) }
                            )
                        JobDetailRoute(
                            detail,
                            canDecide = feedState.canDecide(),
                            onBack = { backStack.closeJob(key) },
                            // Only the tap that closes the detail decides: a fast second tap
                            // would get "already decided" and hide the Undo.
                            onDecide = { swipe ->
                                if (backStack.closeJob(key)) feed.decide(key.id, swipe)
                            }
                        )
                    }
                }
        )
    }
}
