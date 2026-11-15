package io.github.tardosakan.jobfinder.work

import io.github.tardosakan.jobfinder.ErrorLog
import io.github.tardosakan.jobfinder.data.FeedRepository
import io.github.tardosakan.jobfinder.data.MorningStore
import io.github.tardosakan.jobfinder.data.SettingsRepository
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
 * One look for "New jobs are in" ([MorningWatcher] runs it). Two looks at once (the app-open
 * one and a 15-minute one) take turns, so the second finds the day already remembered.
 * [shouldAnnounce] decides whether there is news, [morningStep] what to do with it. The day
 * is remembered before the post, so a failed write posts nothing (the next look tries
 * again) rather than the same notification twice. A failed look waits for the next one.
 */
@Singleton
class MorningLook internal constructor(
    private val feed: FeedRepository?,
    private val settings: SettingsRepository,
    private val morning: MorningStore,
    private val notices: Notices,
    private val errorLog: ErrorLog,
    private val clock: () -> LocalDateTime
) {
    @Inject
    constructor(
        feed: FeedRepository?,
        settings: SettingsRepository,
        morning: MorningStore,
        notices: Notices,
        errorLog: ErrorLog
    ) : this(feed, settings, morning, notices, errorLog, LocalDateTime::now)

    private val turn = Mutex()

    suspend fun look() = turn.withLock {
        if (feed == null) return@withLock
        val now = clock()
        if (now.toLocalTime() < MORNING_AT) return@withLock
        try {
            val on = settings.settings.first().morning
            val last = stored { morning.lastAnnounced() }
            val run = feed.status().run
            val step = morningStep(
                announce = shouldAnnounce(on, now, run, last),
                inFront = notices.inFront(),
                allowed = notices.allowed()
            )
            // Remembered first: a failed write posts nothing, so it can't post twice.
            if (step != MorningStep.NOTHING) stored { morning.setLastAnnounced(now.toLocalDate()) }
            if (step == MorningStep.POST) notices.morning()
        } catch (e: StoreFailed) {
            errorLog.log("Morning watcher couldn't use its settings", e)
        } catch (e: IOException) {
            errorLog.log("Morning watcher couldn't reach the server", e)
        } catch (e: HttpException) {
            errorLog.log("Morning watcher was refused", e)
        } catch (e: SerializationException) {
            errorLog.log("Morning watcher couldn't read the answer", e)
        }
    }
}
