package io.github.tardosakan.jobfinder

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import io.github.tardosakan.jobfinder.navigation.AppNav
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import java.time.LocalTime
import javax.inject.Inject

private const val TAG = "JobFinder"

/** The app's one Activity; Hilt can hand it objects (it is an entry point into the graph). */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    // Filled in by Hilt in onCreate (lateinit: no value until then).
    @Inject lateinit var errorLog: ErrorLog

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = greeting(null, LocalTime.now().hour)
        Log.d(TAG, text)
        enableEdgeToEdge()
        setContent {
            JobFinderTheme {
                AppNav(header = text, errorLog = errorLog)
            }
        }
    }
}
