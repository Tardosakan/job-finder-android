package io.github.tardosakan.jobfinder

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * The app itself, made by Android before any screen. `@HiltAndroidApp` makes Hilt build
 * the app's object graph here, so it lives as long as the app. It also tells WorkManager
 * to make its workers through Hilt (the CV watcher gets its repositories that way).
 */
@HiltAndroidApp
class JobFinderApp :
    Application(),
    Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()
}
