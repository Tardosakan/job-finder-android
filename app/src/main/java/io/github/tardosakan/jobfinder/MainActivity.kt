package io.github.tardosakan.jobfinder

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.AndroidEntryPoint
import io.github.tardosakan.jobfinder.data.CvSeenStore
import io.github.tardosakan.jobfinder.files.pickerCacheDir
import io.github.tardosakan.jobfinder.files.wipePickerCache
import io.github.tardosakan.jobfinder.model.ThemeChoice
import io.github.tardosakan.jobfinder.navigation.AppNav
import io.github.tardosakan.jobfinder.ui.SettingsViewModel
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import io.github.tardosakan.jobfinder.work.CvWatcher
import io.github.tardosakan.jobfinder.work.EXTRA_OPEN
import io.github.tardosakan.jobfinder.work.EXTRA_TAILORED_ID
import io.github.tardosakan.jobfinder.work.MorningWatcher
import io.github.tardosakan.jobfinder.work.openKey
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * The app's one Activity; Hilt can hand it objects (it is an entry point into the graph).
 * An AppCompatActivity: below Android 13 only that one follows the app's own language.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    // Filled in by Hilt in onCreate (lateinit: no value until then).
    @Inject lateinit var errorLog: ErrorLog

    @Inject lateinit var seenStore: CvSeenStore

    // In the Activity's store (by viewModels(), Hilt makes it): kept when the phone turns.
    private val settingsViewModel: SettingsViewModel by viewModels()

    // The screen a notification's tap asks for; AppNav opens it, then clears it.
    private var opening by mutableStateOf<NavKey?>(null)

    // Android 13+: "Allow notifications?" once; a "no" is kept, the app works without.
    private val askNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only on a fresh start: after a turn of the phone the stack already has the screen.
        if (savedInstanceState == null) opening = openKeyOf(intent)
        if (savedInstanceState == null) {
            // Not again after a turn of the phone: the app didn't open anew.
            CvWatcher.schedule(this)
            MorningWatcher.schedule(this)
            // A PDF a viewer never closed (it crashed): no CV stays on the phone.
            wipePickerCache(pickerCacheDir(this))
        }
        askForNotificationsOnce()
        setContent {
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            // Nothing until the settings are read (a few milliseconds): the window's own
            // background shows, then the chosen theme, never the other one first.
            settings?.let { current ->
                // AppCompat's night mode too, so what the platform draws (the text
                // field's paste toolbar) follows the app's theme, not the phone's.
                // configChanges="uiMode": that change redraws, it doesn't restart.
                LaunchedEffect(current.theme) {
                    AppCompatDelegate.setDefaultNightMode(nightModeOf(current.theme))
                }
                val dark = current.theme?.let { it == ThemeChoice.DARK } ?: isSystemInDarkTheme()
                JobFinderTheme(darkTheme = dark) {
                    AppNav(
                        errorLog = errorLog,
                        settings = settingsViewModel,
                        open = opening,
                        onOpened = { opening = null }
                    )
                }
            }
        }
    }

    // A tap on a notification while the app is open: the same Activity, a new Intent.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        opening = openKeyOf(intent)
    }

    private fun openKeyOf(intent: Intent?): NavKey? = openKey(
        intent?.getStringExtra(EXTRA_OPEN),
        intent?.getLongExtra(EXTRA_TAILORED_ID, -1) ?: -1
    )

    private fun askForNotificationsOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        lifecycleScope.launch {
            if (seenStore.askedNotifications()) return@launch
            seenStore.setAskedNotifications()
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/** AppCompat's night mode for the app's theme choice; none chosen follows the phone. */
fun nightModeOf(theme: ThemeChoice?): Int = when (theme) {
    ThemeChoice.DARK -> AppCompatDelegate.MODE_NIGHT_YES
    ThemeChoice.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
    null -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
}
