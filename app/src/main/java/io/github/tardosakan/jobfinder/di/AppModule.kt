package io.github.tardosakan.jobfinder.di

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.tardosakan.jobfinder.BuildConfig
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.CvLanguageMemory
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.CvSeenStore
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.cvRepositoryFor
import io.github.tardosakan.jobfinder.data.repositoryFor
import io.github.tardosakan.jobfinder.files.AndroidApplyFiles
import io.github.tardosakan.jobfinder.files.ApplyFiles
import io.github.tardosakan.jobfinder.ui.me.AndroidAppLanguage
import io.github.tardosakan.jobfinder.ui.me.AppLanguage
import io.github.tardosakan.jobfinder.work.AndroidNotices
import io.github.tardosakan.jobfinder.work.Notices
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

    /** Where the Master CV keeps its last language: the CV watcher's store. */
    @Provides
    fun cvLanguageMemory(store: CvSeenStore): CvLanguageMemory = store

    /** The CV screens' repository, for the same server; `null` as [repository]. */
    @Provides
    @Singleton
    fun cvRepository(): CvRepository? = cvRepositoryFor(BuildConfig.SERVER_URL)

    /**
     * The settings file (`settings.preferences_pb` in the app's own storage). Once for the
     * whole app: two DataStores on one file throw.
     */
    @Provides
    @Singleton
    fun settingsStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }

    /** The looks' posts and checks: the real Android ones. */
    @Provides
    fun notices(real: AndroidNotices): Notices = real

    /** Apply's PDF copies: the real cache and Downloads. */
    @Provides
    fun applyFiles(real: AndroidApplyFiles): ApplyFiles = real

    /** The app's language: Android's per-app language through AppCompat. */
    @Provides
    fun appLanguage(real: AndroidAppLanguage): AppLanguage = real

    /** Failures go to Logcat (filter "JobFinder"). */
    @Provides
    fun errorLog(): ErrorLog = ErrorLog { message, e -> Log.w(TAG, message, e) }
}
