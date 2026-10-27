package io.github.tardosakan.jobfinder.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// The app's screens, as keys on the back stack. @Serializable: Android saves the stack
// when the phone turns or the app is killed in the background, and rebuilds it after.

/** The Feed list: always the bottom of the stack. */
@Serializable
data object FeedKey : NavKey

/** The Saved tab: always right on top of the Feed, so Back goes to the Feed. */
@Serializable
data object SavedKey : NavKey

/** One job's detail. Only the [id] travels: the detail loads its own job. */
@Serializable
data class JobKey(val id: Long) : NavKey

/** Opens job [id] on top, unless a job is already open (a fast second tap opens no second). */
fun MutableList<NavKey>.openJob(id: Long) {
    if (lastOrNull() !is JobKey) add(JobKey(id))
}

/**
 * Leaves the job [key] (the detail's Back arrow, or a decision): only while it is on top, so
 * a second tap during the slide back never removes the Feed (an empty stack crashes the app).
 *
 * @return whether it left: `false` for that second tap, which must do nothing else either.
 */
fun MutableList<NavKey>.closeJob(key: JobKey): Boolean {
    if (lastOrNull() != key) return false
    removeAt(lastIndex)
    return true
}

/**
 * Shows Saved (the Feed's top bar button): everything above the Feed goes, then Saved goes on
 * top. So the stack is `[Feed, Saved]`, also after a second tap, and Back reaches the Feed
 * in one tap.
 */
fun MutableList<NavKey>.openSaved() {
    while (size > 1) removeAt(lastIndex)
    add(SavedKey)
}

/** Leaves Saved (its Back arrow): only while it is on top, as [closeJob]. */
fun MutableList<NavKey>.closeSaved() {
    if (lastOrNull() == SavedKey) removeAt(lastIndex)
}
