package io.github.tardosakan.jobfinder.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Asks the Asus what the CVs are doing and which jobs a "you applied" email marked, and posts
 * a notification for each: [CvLook] does the look. WorkManager runs it every 15 minutes
 * (Android's shortest) while there is a network, and once when the app starts.
 */
@HiltWorker
class CvWatcher @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val look: CvLook
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        look.look()
        return Result.success()
    }

    companion object {
        /** The every-15-minutes run's name. */
        const val PERIODIC = "cv-watcher"

        /** The one look when the app opens. */
        const val NOW = "cv-watcher-now"

        /** Every 15 minutes with a network (kept if already planned), and once now. */
        fun schedule(context: Context) {
            val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val manager = WorkManager.getInstance(context)
            manager.enqueueUniquePeriodicWork(
                PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<CvWatcher>(
                    15,
                    TimeUnit.MINUTES
                ).setConstraints(online).build()
            )
            // One look at a time: opening the app again while one waits (offline) adds none.
            manager.enqueueUniqueWork(
                NOW,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<CvWatcher>().setConstraints(online).build()
            )
        }
    }
}
