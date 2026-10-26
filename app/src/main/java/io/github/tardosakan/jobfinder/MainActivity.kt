package io.github.tardosakan.jobfinder

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.baseUrl
import io.github.tardosakan.jobfinder.data.network.createFeedApi
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.ui.feed.FeedScreen
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import java.io.IOException
import java.time.LocalTime
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

private const val TAG = "JobFinder"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = greeting(null, LocalTime.now().hour)
        Log.d(TAG, text)
        // Built by hand for now: step 4 moves this into a ViewModel, step 8 into Hilt.
        val repository = baseUrl(BuildConfig.SERVER_URL)?.let { FeedRepository(createFeedApi(it)) }
        enableEdgeToEdge()
        setContent {
            JobFinderTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    LiveFeed(repository, header = text, contentPadding = innerPadding)
                }
            }
        }
    }
}

/**
 * The Feed from the server: "Loading jobs…", then the jobs or one error line.
 * [repository] `null`: no usable server address in `local.properties`.
 * Step 4 replaces this with a ViewModel and proper Loading / Error states.
 */
@Composable
private fun LiveFeed(repository: FeedRepository?, header: String, contentPadding: PaddingValues) {
    // null while loading; produceState runs the block once, in a coroutine, while on screen.
    val load = produceState<Result<List<Job>>?>(initialValue = null, repository) {
        if (repository != null) value = loadFeed(repository)
    }.value
    val message = when {
        repository == null -> stringResource(R.string.feed_no_server)
        load == null -> stringResource(R.string.feed_loading)
        load.isFailure -> stringResource(R.string.feed_error)
        else -> null
    }
    FeedScreen(
        jobs = load?.getOrNull().orEmpty(),
        header = header,
        message = message,
        contentPadding = contentPadding
    )
}

/**
 * The feed, or the reason it couldn't be loaded (written to Logcat). Only these three are
 * caught: a CancellationException (leaving the screen) must go on, or the coroutine
 * would never stop.
 */
private suspend fun loadFeed(repository: FeedRepository): Result<List<Job>> = try {
    Result.success(repository.feed())
} catch (e: IOException) {
    failed(e) // no network, Tailscale off, the Asus down
} catch (e: HttpException) {
    failed(e) // the server answered with an error (403, 422, 500…)
} catch (e: SerializationException) {
    failed(e) // the JSON isn't what the app expects
}

private fun failed(e: Exception): Result<List<Job>> {
    Log.w(TAG, "Couldn't load the feed", e)
    return Result.failure(e)
}
