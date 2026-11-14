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
 * Says "New jobs are in" once on a morning whose run delivered new jobs: [MorningLook] does
 * the look. WorkManager runs it every 15 minutes while there is a network, and once when the
 * app opens, so "8:00" is the first look after 8:00.
 */
@HiltWorker
class MorningWatcher @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val look: MorningLook
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        look.look()
        return Result.success()
    }

    companion object {
        /** The every-15-minutes run's name. */
        const val PERIODIC = "morning-watcher"

        /** The one look when the app opens. */
        const val NOW = "morning-watcher-now"

        /** Every 15 minutes with a network (kept if already planned), and once now. */
        fun schedule(context: Context) {
            val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val manager = WorkManager.getInstance(context)
            manager.enqueueUniquePeriodicWork(
                PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<MorningWatcher>(15, TimeUnit.MINUTES)
                    .setConstraints(online)
                    .build()
            )
            manager.enqueueUniqueWork(
                NOW,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<MorningWatcher>().setConstraints(online).build()
            )
        }
    }
}
