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

/** Filters (the form): on top of whatever opened it, so Back returns there. */
@Serializable
data object FiltersKey : NavKey

/** The master CV: opened from the Me menu, on top of the Feed. */
@Serializable
data object MasterCvKey : NavKey

/**
 * One master CV item's edit page, on top of the Master CV so Back returns to it (the same
 * section open, the same spot). [path] is the item (`experience[1]`); "" for a new item of
 * list section [section], or for contact and summary, which are one record each.
 */
@Serializable
data class CvItemKey(val cvId: Long, val section: String, val path: String) : NavKey

/** The CV photo: from the Me menu, as [MasterCvKey]. */
@Serializable
data object PhotoKey : NavKey

/** My searches (the account's profession.hu keywords): from the Me menu, as [MasterCvKey]. */
@Serializable
data object SearchesKey : NavKey

/** Settings (the notification switches, Pay): from the Me menu, as [MasterCvKey]. */
@Serializable
data object SettingsKey : NavKey

/** The Add form ("＋ Add job"): on top of Saved, so closing it goes back to Saved. */
@Serializable
data object AddJobKey : NavKey

/** A tailored CV's check screen: on top of Saved, so Back goes to Saved. */
@Serializable
data class CheckCvKey(val tailoredId: Long) : NavKey

/**
 * Apply for saved decision [decisionId]: on top of Saved, so Back (and marking it applied)
 * goes to Saved. [title] is the job's, shown while the kit (which has none) loads.
 */
@Serializable
data class ApplyKey(val decisionId: Long, val title: String = "") : NavKey

/**
 * One job's detail. Only the [id] travels: the detail loads its own job. [fromSaved]: opened
 * from Saved (a job added by hand), so it has no "Not for me" / "Interested" bar.
 */
@Serializable
data class JobKey(val id: Long, val fromSaved: Boolean = false) : NavKey

/** Opens job [id] on top, unless a job is already open (a fast second tap opens no second). */
fun MutableList<NavKey>.openJob(id: Long, fromSaved: Boolean = false) {
    if (lastOrNull() !is JobKey) add(JobKey(id, fromSaved))
}

/**
 * Leaves [key] (a Back arrow, or a decision on the detail): only while it is on top, so a
 * second tap during the slide back never removes the screen under it (and never the Feed:
 * an empty stack crashes the app).
 *
 * @return whether it left: `false` for that second tap, which must do nothing else either.
 */
fun MutableList<NavKey>.close(key: NavKey): Boolean {
    if (lastOrNull() != key) return false
    removeAt(lastIndex)
    return true
}

/**
 * Shows Saved (the Feed's top bar button): everything above the Feed goes, then Saved goes on
 * top. So the stack is `[Feed, Saved]`, also after a second tap, and Back reaches the Feed
 * in one tap.
 */
fun MutableList<NavKey>.openSaved() = openOnFeed(SavedKey)

/** Opens the Add form on Saved: `[Feed, Saved, AddJob]`; a second tap adds nothing. */
fun MutableList<NavKey>.openAddJob() {
    if (lastOrNull() == AddJobKey) return
    openOnFeed(SavedKey)
    add(AddJobKey)
}

/**
 * Shows Filters on top of whatever is there (Me's Filters item, the empty Feed's Check
 * filters), so Back returns to it; a second tap stacks nothing.
 */
fun MutableList<NavKey>.openFilters() {
    if (lastOrNull() != FiltersKey) add(FiltersKey)
}

/**
 * A notification's tap: [open]'s screen, on the Feed or Saved, as if opened by hand;
 * false when there is nothing to open. The Feed also calls [reloadFeed]: the app may have
 * stayed in memory overnight, and the tap is about today's jobs.
 */
fun MutableList<NavKey>.openFromNotification(open: NavKey?, reloadFeed: () -> Unit): Boolean {
    when (open) {
        is CheckCvKey -> openCheckCv(open.tailoredId)

        MasterCvKey -> openFromMe(MasterCvKey)

        SavedKey -> openSaved()

        FeedKey -> {
            openFeed()
            reloadFeed()
        }

        else -> return false
    }
    return true
}

/** Back to the Feed alone (the morning notification's tap): `[Feed]`. */
fun MutableList<NavKey>.openFeed() {
    while (size > 1) removeAt(lastIndex)
}

private fun MutableList<NavKey>.openOnFeed(key: NavKey) {
    while (size > 1) removeAt(lastIndex)
    add(key)
}

/**
 * Opens [key] from the Me menu (or a notification), straight on the Feed: `[Feed, key]`.
 * The menu closes as it opens (as Telegram's), so Back goes to the Feed. A second tap adds
 * nothing.
 */
fun MutableList<NavKey>.openFromMe(key: NavKey) {
    if (lastOrNull() == key) return
    openOnFeed(key)
}

/**
 * Opens Apply for saved decision [decisionId] with Saved under it: `[Feed, Saved, Apply]`.
 * A fast second tap (on this or another row) adds nothing.
 */
fun MutableList<NavKey>.openApply(decisionId: Long, title: String = "") {
    if (lastOrNull() is ApplyKey) return
    openOnFeed(SavedKey)
    add(ApplyKey(decisionId, title))
}

/**
 * Opens tailored CV [tailoredId]'s check screen with Saved under it: `[Feed, Saved, CheckCv]`,
 * from Saved's button or a notification alike. A second tap adds nothing.
 */
fun MutableList<NavKey>.openCheckCv(tailoredId: Long) {
    val key = CheckCvKey(tailoredId)
    if (lastOrNull() == key) return
    openOnFeed(SavedKey)
    add(key)
}
