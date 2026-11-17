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

/** Me: always right on top of the Feed, as Saved. */
@Serializable
data object MeKey : NavKey

/** The master CV: always right on top of Me, so Back goes to Me. */
@Serializable
data object MasterCvKey : NavKey

/**
 * One master CV item's edit page, on top of the Master CV so Back returns to it (the same
 * section open, the same spot). [path] is the item (`experience[1]`); "" for a new item of
 * list section [section], or for contact and summary, which are one record each.
 */
@Serializable
data class CvItemKey(val cvId: Long, val section: String, val path: String) : NavKey

/** The CV photo: on top of Me, as [MasterCvKey]. */
@Serializable
data object PhotoKey : NavKey

/** My searches (the account's profession.hu keywords): on top of Me, as [MasterCvKey]. */
@Serializable
data object SearchesKey : NavKey

/** Settings (the notification switches, Pay): on top of Me, as [MasterCvKey]. */
@Serializable
data object SettingsKey : NavKey

/** The Add form ("＋ Add job"): on top of Saved, so closing it goes back to Saved. */
@Serializable
data object AddJobKey : NavKey

/** A tailored CV's check screen: on top of Saved, so Back goes to Saved. */
@Serializable
data class CheckCvKey(val tailoredId: Long) : NavKey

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

/** Shows Me (the round button in the top bars), as [openSaved]: `[Feed, Me]`. */
fun MutableList<NavKey>.openMe() = openOnFeed(MeKey)

/**
 * Shows Filters on top of whatever is there (Me's Filters item, the empty Feed's Check
 * filters), so Back returns to it; a second tap stacks nothing.
 */
fun MutableList<NavKey>.openFilters() {
    if (lastOrNull() != FiltersKey) add(FiltersKey)
}

/**
 * A notification's tap: [open]'s screen, with Saved or Me under it, as if opened by hand;
 * false when there is nothing to open. The Feed also calls [reloadFeed]: the app may have
 * stayed in memory overnight, and the tap is about today's jobs.
 */
fun MutableList<NavKey>.openFromNotification(open: NavKey?, reloadFeed: () -> Unit): Boolean {
    when (open) {
        is CheckCvKey -> openCheckCv(open.tailoredId)

        MasterCvKey -> openOnMe(MasterCvKey)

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
 * Opens [key] (a CV screen) with Me under it: the stack becomes `[Feed, Me, key]`, so Back
 * goes to Me, wherever it was opened from (Me's item, a notification). A second tap adds
 * nothing.
 */
fun MutableList<NavKey>.openOnMe(key: NavKey) {
    if (lastOrNull() == key) return
    openOnFeed(MeKey)
    add(key)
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
