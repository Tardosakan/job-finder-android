package io.github.tardosakan.jobfinder

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.baseUrl
import io.github.tardosakan.jobfinder.data.network.createFeedApi
import io.github.tardosakan.jobfinder.ui.feed.FeedRoute
import io.github.tardosakan.jobfinder.ui.feed.FeedViewModel
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import java.time.LocalTime

private const val TAG = "JobFinder"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = greeting(null, LocalTime.now().hour)
        Log.d(TAG, text)
        // Built by hand for now: step 8 moves this into Hilt. null: no usable server address.
        val repository = baseUrl(BuildConfig.SERVER_URL)?.let { FeedRepository(createFeedApi(it)) }
        enableEdgeToEdge()
        setContent {
            JobFinderTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // The same ViewModel comes back after a turn of the phone: the factory
                    // runs only the first time.
                    val feed: FeedViewModel =
                        viewModel(
                            factory =
                                FeedViewModel.factory(repository) {
                                    Log.w(TAG, "Couldn't load the feed", it)
                                }
                        )
                    FeedRoute(feed, header = text, contentPadding = innerPadding)
                }
            }
        }
    }
}
