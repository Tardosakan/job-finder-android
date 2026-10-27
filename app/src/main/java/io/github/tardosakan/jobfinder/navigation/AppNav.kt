package io.github.tardosakan.jobfinder.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.detail.JobDetailRoute
import io.github.tardosakan.jobfinder.ui.detail.JobDetailViewModel
import io.github.tardosakan.jobfinder.ui.feed.FeedRoute
import io.github.tardosakan.jobfinder.ui.feed.FeedViewModel
import io.github.tardosakan.jobfinder.ui.feed.canDecide
import io.github.tardosakan.jobfinder.ui.saved.SavedRoute
import io.github.tardosakan.jobfinder.ui.saved.SavedViewModel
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
 */
@Composable
fun AppNav(errorLog: ErrorLog) {
    // Saved when the phone turns or Android stops the app in the background.
    val backStack = rememberNavBackStack(FeedKey)
    // Out here, not in the Feed's entry: the detail decides jobs through it too. The
    // Activity keeps it (also across a turn of the phone); the Feed is never popped anyway,
    // so it lives as long as before.
    val feed: FeedViewModel = hiltViewModel()
    // Out here too: the Feed, Saved and Me show the same run.
    val status: StatusViewModel = hiltViewModel()
    val uriHandler = LocalUriHandler.current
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
                        status,
                        onJobClick = { backStack.openJob(it) },
                        onSaved = { backStack.openSaved() },
                        onFilters = { backStack.openFilters() },
                        onMe = { backStack.openMe() }
                    )
                }
                entry<SavedKey> {
                    // Made in this entry's store: it goes when Saved is left, so each visit
                    // loads afresh.
                    val saved: SavedViewModel = hiltViewModel()
                    SavedRoute(
                        saved,
                        status,
                        onBack = { backStack.close(SavedKey) },
                        onMe = { backStack.openMe() },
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
                        onBack = { backStack.close(key) },
                        // Only the tap that closes the detail decides: a fast second tap
                        // would get "already decided" and hide the Undo.
                        onDecide = { swipe ->
                            if (backStack.close(key)) feed.decide(key.id, swipe)
                        }
                    )
                }
                // Until step 10b's Task 5 draws them: the bar and Back only.
                entry<FiltersKey> {
                    Placeholder(R.string.filters_title, onBack = { backStack.close(FiltersKey) })
                }
                entry<MeKey> {
                    Placeholder(R.string.me_title, onBack = { backStack.close(MeKey) })
                }
            }
    )
}

/** An empty screen with its top bar, until Task 5 of step 10b draws Filters and Me. */
@Composable
private fun Placeholder(title: Int, onBack: () -> Unit) {
    Scaffold(topBar = { TopBar(stringResource(title), onBack = onBack) }) { padding ->
        Box(Modifier.padding(padding))
    }
}
