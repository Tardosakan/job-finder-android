package io.github.tardosakan.jobfinder

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.baseUrl
import io.github.tardosakan.jobfinder.data.network.createFeedApi
import io.github.tardosakan.jobfinder.navigation.AppNav
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import java.time.LocalTime

private const val TAG = "JobFinder"

/** The app's one Activity; Hilt can hand it objects (it is an entry point into the graph). */
@AndroidEntryPoint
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
                AppNav(
                    repository,
                    header = text,
                    logError = { message, e -> Log.w(TAG, message, e) }
                )
            }
        }
    }
}
