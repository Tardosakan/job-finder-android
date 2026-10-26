package io.github.tardosakan.jobfinder.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.ui.detail.JobDetailRoute
import io.github.tardosakan.jobfinder.ui.detail.JobDetailViewModel
import io.github.tardosakan.jobfinder.ui.feed.FeedRoute
import io.github.tardosakan.jobfinder.ui.feed.FeedViewModel

/**
 * The app's screens and how to move between them. The back stack is a list of keys the
 * app owns: tapping a row adds a [JobKey], Back removes the top one, and [NavDisplay] shows
 * whatever is on top.
 *
 * @param repository `null`: no usable server address (the Feed says so).
 * @param contentPadding the system bars' space, for the Feed (the detail has its own bar).
 * @param logError where failed loads go (the app writes them to Logcat).
 */
@Composable
fun AppNav(
    repository: FeedRepository?,
    header: String,
    contentPadding: PaddingValues,
    logError: (String, Exception) -> Unit
) {
    // Saved when the phone turns or Android stops the app in the background.
    val backStack = rememberNavBackStack(FeedKey)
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
                    // The same ViewModel comes back after a turn of the phone and after
                    // Back from a job: the factory runs only the first time.
                    val feed: FeedViewModel =
                        viewModel(
                            factory =
                                FeedViewModel.factory(repository) {
                                    logError("Couldn't load the feed", it)
                                }
                        )
                    FeedRoute(
                        feed,
                        header = header,
                        contentPadding = contentPadding,
                        onJobClick = { backStack.openJob(it) }
                    )
                }
                entry<JobKey> { key ->
                    val detail: JobDetailViewModel =
                        viewModel(
                            factory =
                                JobDetailViewModel.factory(key.id, repository) {
                                    logError("Couldn't load job ${key.id}", it)
                                }
                        )
                    JobDetailRoute(detail, onBack = { backStack.removeLastOrNull() })
                }
            }
    )
}
