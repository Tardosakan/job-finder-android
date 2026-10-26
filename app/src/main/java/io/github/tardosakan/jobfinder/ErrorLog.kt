package io.github.tardosakan.jobfinder

/**
 * Where failures go: Logcat in the app ([di.AppModule]), a list in tests. A `fun interface`
 * has one function, so a lambda can stand in for it: `ErrorLog { message, e -> … }`.
 */
fun interface ErrorLog {
    fun log(message: String, e: Exception)
}
