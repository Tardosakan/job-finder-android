package io.github.tardosakan.jobfinder.ui.me

import io.github.tardosakan.jobfinder.ErrorLog
import java.io.IOException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * Runs [block], a call to the server, for a Settings screen. When the server can't be
 * reached, refuses, or sends something unreadable, it logs [message] with the error and runs
 * [onFail] (the screen puts back what it had); any other error is a bug and is not caught.
 */
internal suspend fun ErrorLog.attempt(
    message: String,
    onFail: () -> Unit,
    block: suspend () -> Unit
) {
    try {
        block()
    } catch (e: IOException) {
        log(message, e)
        onFail()
    } catch (e: HttpException) {
        log(message, e)
        onFail()
    } catch (e: SerializationException) {
        log(message, e)
        onFail()
    }
}
