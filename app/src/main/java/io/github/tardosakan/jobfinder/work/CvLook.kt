package io.github.tardosakan.jobfinder.work

import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.CvSeenStore
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.SettingsRepository
import io.github.tardosakan.jobfinder.model.SavedJob
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * One look at what the CVs are doing ([cvNews]) and which jobs a "you applied" email marked
 * ([appliedNews], when Me's switch is on), posting a notification for each ([CvWatcher]
 * runs it). Two looks at once (the app-open one and a 15-minute one) take turns, so the
 * second finds the news already remembered. The applied part needs only Saved, so a
 * failing `/api/cv` doesn't hold it up.
 * Without the permission it reads and remembers nothing, so the news comes once allowed.
 * The news is remembered before it is posted, so a failed write posts nothing rather than
 * the same notification twice. A failed look waits for the next one: the news is not lost,
 * it only comes later.
 */
@Singleton
class CvLook @Inject constructor(
    private val feed: FeedRepository?,
    private val cvs: CvRepository?,
    private val seen: CvSeenStore,
    private val settings: SettingsRepository,
    private val notices: Notices,
    private val errorLog: ErrorLog
) {
    private val turn = Mutex()

    suspend fun look() = turn.withLock { lookNow() }

    private suspend fun lookNow() {
        if (feed == null || cvs == null || !notices.allowed()) return
        try {
            // What was seen first, then the server: a second look waiting for its turn
            // reads what this one remembered.
            val appliedSeen = stored { seen.appliedSeen() }
            val cvSeen = stored { seen.seen() }
            val saved = network { feed.saved() } ?: return
            announceApplied(appliedSeen, saved)
            val master = network { cvs.master() } ?: return
            val (news, now) = cvNews(cvSeen, saved, master)
            stored { seen.setSeen(now) }
            notices.cv(news)
        } catch (e: StoreFailed) {
            errorLog.log("CV watcher couldn't use its settings", e)
        }
    }

    private suspend fun announceApplied(appliedSeen: Set<Long>?, saved: List<SavedJob>) {
        val on = settings.settings.first().applied
        val (applied, ids) = appliedNews(on, appliedSeen, saved)
        stored { seen.setAppliedSeen(ids) }
        notices.applied(applied)
    }

    /** Runs a server call; a failure is logged and gives `null`. */
    private suspend fun <T> network(call: suspend () -> T): T? = try {
        call()
    } catch (e: IOException) {
        errorLog.log("CV watcher couldn't reach the server", e)
        null
    } catch (e: HttpException) {
        errorLog.log("CV watcher was refused", e)
        null
    } catch (e: SerializationException) {
        errorLog.log("CV watcher couldn't read the answer", e)
        null
    }
}
