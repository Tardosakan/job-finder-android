package io.github.tardosakan.jobfinder.work

import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.CvRepository
import io.github.tardosakan.jobfinder.data.CvSeenStore
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.SettingsRepository
import io.github.tardosakan.jobfinder.model.SavedJob
import java.io.IOException
import java.time.LocalDateTime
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
 * Without the permission it reads and remembers nothing, so the news comes once allowed;
 * it only notes when the permission went off. After a block of [QUIET_AFTER] or more
 * ([quietCatchUp]) the first look only remembers, as on a fresh install: no flood of old
 * news. A quiet look empties the CV map first, so the CV part stays quiet until it gets an
 * answer; after a long block the mark is forgotten once Saved was read, so a look that fails
 * before that stays quiet next time. A short block is forgotten at its first allowed look.
 * The news is remembered before it is posted, so a failed write posts nothing rather than
 * the same notification twice. A failed look waits for the next one: the news is not lost,
 * it only comes later.
 */
@Singleton
class CvLook internal constructor(
    private val feed: FeedRepository?,
    private val cvs: CvRepository?,
    private val seen: CvSeenStore,
    private val settings: SettingsRepository,
    private val notices: Notices,
    private val errorLog: ErrorLog,
    private val clock: () -> LocalDateTime
) {
    @Inject
    constructor(
        feed: FeedRepository?,
        cvs: CvRepository?,
        seen: CvSeenStore,
        settings: SettingsRepository,
        notices: Notices,
        errorLog: ErrorLog
    ) : this(feed, cvs, seen, settings, notices, errorLog, LocalDateTime::now)

    private val turn = Mutex()

    suspend fun look() = turn.withLock { lookNow() }

    private suspend fun lookNow() {
        if (feed == null || cvs == null) return
        val now = clock()
        try {
            val blockedSince = stored { seen.blockedSince() }
            if (!notices.allowed()) {
                if (blockedSince == null) stored { seen.setBlockedSince(now) }
                return
            }
            // `null` and an empty map are the first-look rules: remember all, announce none.
            val quiet = quietCatchUp(blockedSince, now)
            if (quiet) {
                stored { seen.setSeen(emptyMap()) }
            } else if (blockedSince != null) {
                // A short block is settled at once: a later outage doesn't make it long.
                stored { seen.setBlockedSince(null) }
            }
            // What was seen first, then the server: a second look waiting for its turn
            // reads what this one remembered.
            val appliedSeen = if (quiet) null else stored { seen.appliedSeen() }
            val cvSeen = stored { seen.seen() }
            val saved = network { feed.saved() } ?: return
            announceApplied(appliedSeen, saved)
            if (quiet) stored { seen.setBlockedSince(null) }
            val master = network { cvs.master() } ?: return
            val (news, remember) = cvNews(cvSeen, saved, master)
            stored { seen.setSeen(remember) }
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
