package io.github.tardosakan.jobfinder

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * The app itself, made by Android before any screen. `@HiltAndroidApp` makes Hilt build
 * the app's object graph here, so it lives as long as the app.
 */
@HiltAndroidApp
class JobFinderApp : Application()
