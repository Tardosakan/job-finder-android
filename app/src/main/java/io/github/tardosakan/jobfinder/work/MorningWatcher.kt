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
import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.MorningStore
import io.github.tardosakan.jobfinder.data.SettingsRepository
import java.io.IOException
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * Says "New jobs are in" once on a morning whose run delivered new jobs ([shouldAnnounce]
 * decides). WorkManager runs it every 15 minutes while there is a network, and once when the
 * app opens, so "8:00" is the first look after 8:00. Before [MORNING_AT] it asks nothing.
 * A failed look waits for the next one, as in [CvWatcher].
 */
@HiltWorker
class MorningWatcher @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val feed: FeedRepository?,
    private val settings: SettingsRepository,
    private val morning: MorningStore,
    private val errorLog: ErrorLog
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (feed == null) return Result.success()
        val now = LocalDateTime.now()
        if (now.toLocalTime() < MORNING_AT) return Result.success()
        try {
            val on = settings.settings.first().morning
            val run = feed.status().run
            if (shouldAnnounce(on, now, run, morning.lastAnnounced())) {
                notifyMorning(applicationContext)
                morning.setLastAnnounced(now.toLocalDate())
            }
        } catch (e: IOException) {
            errorLog.log("Morning watcher couldn't reach the server", e)
        } catch (e: HttpException) {
            errorLog.log("Morning watcher was refused", e)
        } catch (e: SerializationException) {
            errorLog.log("Morning watcher couldn't read the answer", e)
        }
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
