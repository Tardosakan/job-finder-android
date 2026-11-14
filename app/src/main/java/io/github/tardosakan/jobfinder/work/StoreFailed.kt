package io.github.tardosakan.jobfinder.work

import java.io.IOException

/**
 * The app's own settings file failed (DataStore throws an [IOException], as a network call
 * does). Not an [IOException] itself, so a look's "couldn't reach the server" catch doesn't
 * take it.
 */
class StoreFailed(cause: IOException) : Exception(cause)

/** Runs [block], a settings-file read or write; its [IOException] comes out as [StoreFailed]. */
suspend fun <T> stored(block: suspend () -> T): T = try {
    block()
} catch (e: IOException) {
    throw StoreFailed(e)
}
