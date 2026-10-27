package io.github.tardosakan.jobfinder

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.tardosakan.jobfinder.model.ThemeChoice
import io.github.tardosakan.jobfinder.navigation.AppNav
import io.github.tardosakan.jobfinder.ui.SettingsViewModel
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import java.time.LocalTime
import javax.inject.Inject

private const val TAG = "JobFinder"

/** The app's one Activity; Hilt can hand it objects (it is an entry point into the graph). */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    // Filled in by Hilt in onCreate (lateinit: no value until then).
    @Inject lateinit var errorLog: ErrorLog

    // In the Activity's store (by viewModels(), Hilt makes it): kept when the phone turns.
    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = greeting(null, LocalTime.now().hour)
        Log.d(TAG, text)
        enableEdgeToEdge()
        setContent {
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            // Nothing until the settings are read (a few milliseconds): the window's own
            // background shows, then the chosen theme, never the other one first.
            settings?.let { current ->
                val dark = current.theme?.let { it == ThemeChoice.DARK } ?: isSystemInDarkTheme()
                JobFinderTheme(darkTheme = dark) {
                    AppNav(errorLog = errorLog)
                }
            }
        }
    }
}
