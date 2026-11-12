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
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.CvSeenStore
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.SettingsRepository
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * Asks the Asus what the CVs are doing and posts a notification for each change worth one
 * ([cvNews]); from the same Saved list, a "Marked applied" one for each job a "you applied"
 * email marked ([appliedNews], when Me's switch is on). WorkManager runs it every 15 minutes (Android's shortest) while there is a
 * network, and once when the app starts. A failed look waits for the next run: the news
 * is not lost, it only comes later.
 */
@HiltWorker
class CvWatcher @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val feed: FeedRepository?,
    private val cvs: CvRepository?,
    private val seen: CvSeenStore,
    private val settings: SettingsRepository,
    private val errorLog: ErrorLog
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (feed == null || cvs == null) return Result.success()
        try {
            val saved = feed.saved()
            val (news, now) = cvNews(seen.seen(), saved, cvs.master())
            notify(applicationContext, news)
            seen.setSeen(now)
            val on = settings.settings.first().applied
            val (applied, ids) = appliedNews(on, seen.appliedSeen(), saved)
            notifyApplied(applicationContext, applied)
            seen.setAppliedSeen(ids)
        } catch (e: IOException) {
            errorLog.log("CV watcher couldn't reach the server", e)
        } catch (e: HttpException) {
            errorLog.log("CV watcher was refused", e)
        } catch (e: SerializationException) {
            errorLog.log("CV watcher couldn't read the answer", e)
        }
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
