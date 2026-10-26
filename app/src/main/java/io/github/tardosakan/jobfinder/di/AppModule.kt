package io.github.tardosakan.jobfinder.di

import android.util.Log
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.tardosakan.jobfinder.BuildConfig
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.repositoryFor
import javax.inject.Singleton

private const val TAG = "JobFinder"

/**
 * How Hilt makes what it can't make alone (it makes a class with an `@Inject` constructor
 * by itself). Installed in the app's graph, so what it makes can live as long as the app.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    /** One repository (one HTTP client) for the whole app; `null`: no usable server address. */
    @Provides
    @Singleton
    fun repository(): FeedRepository? = repositoryFor(BuildConfig.SERVER_URL)

    /** Failures go to Logcat (filter "JobFinder"). */
    @Provides
    fun errorLog(): ErrorLog = ErrorLog { message, e -> Log.w(TAG, message, e) }
}
