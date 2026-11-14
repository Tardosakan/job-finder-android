package io.github.tardosakan.jobfinder.work

import android.content.Context
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.tardosakan.jobfinder.model.SavedJob
import javax.inject.Inject
import javax.inject.Singleton

/**
 * What the looks need from Android: may they post, is the app on the screen, and the posts
 * themselves. An interface, so tests run the looks without a phone ([AndroidNotices] is the
 * real one).
 */
interface Notices {
    /** Notifications may be posted (Android 13+: the permission; before: not switched off). */
    fun allowed(): Boolean

    /** The app is on the screen now. */
    fun inFront(): Boolean

    /** "New jobs are in". */
    fun morning()

    /** "Marked applied", one per job. */
    fun applied(jobs: List<SavedJob>)

    /** The CV news, one per item. */
    fun cv(news: List<CvNews>)
}

/** The real [Notices]: the posts in `Notifier.kt`, "on the screen" from the app's lifecycle. */
@Singleton
class AndroidNotices @Inject constructor(@param:ApplicationContext private val context: Context) :
    Notices {
    override fun allowed(): Boolean = allowed(context)

    override fun inFront(): Boolean =
        ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)

    override fun morning() = notifyMorning(context)

    override fun applied(jobs: List<SavedJob>) = notifyApplied(context, jobs)

    override fun cv(news: List<CvNews>) = notify(context, news)
}
