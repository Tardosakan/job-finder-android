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
 * Shows the tab [tab]: everything above the Feed goes, then [tab] goes on top (unless it is
 * the Feed). So the stack is `[Feed]` or `[Feed, Saved]`, and Back from Saved reaches the
 * Feed in one tap, as Android expects of tabs.
 */
fun MutableList<NavKey>.openTab(tab: NavKey) {
    while (size > 1) removeAt(lastIndex)
    if (tab != FeedKey) add(tab)
}

/** The tab on screen, or `null` when the top is no tab (a job's detail has no tab bar). */
fun List<NavKey>.currentTab(): NavKey? = lastOrNull()?.takeIf { it == FeedKey || it == SavedKey }
