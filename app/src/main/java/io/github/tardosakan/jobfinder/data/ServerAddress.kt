package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.createCvApi
import io.github.tardosakan.jobfinder.data.network.createFeedApi

/**
 * The server address from `local.properties` (`BuildConfig.SERVER_URL`), made ready for
 * Retrofit, which needs a base URL that ends in "/".
 *
 * Spaces around it are trimmed and a missing final "/" is added:
 * "https://asus.example.ts.net" → "https://asus.example.ts.net/".
 *
 * @return `null` when the address can't be used: empty, or not `https://` (Android blocks
 * plain `http://`, and `tailscale serve` speaks https). The app then says so on screen.
 */
fun baseUrl(raw: String): String? {
    val address = raw.trim()
    if (!address.startsWith("https://") || address == "https://") return null
    if (address.endsWith("/")) return address
    return "$address/"
}

/**
 * The repository for server address [raw] (as `BuildConfig.SERVER_URL` holds it), talking
 * to the server through Retrofit; `null` when [baseUrl] can't use the address.
 * Hilt calls it once, when a screen first needs the repository.
 */
fun repositoryFor(raw: String): FeedRepository? =
    baseUrl(raw)?.let { FeedRepository(createFeedApi(it)) }

/** A [CvRepository] for the server at [raw], as [repositoryFor]; `null` when it isn't usable. */
fun cvRepositoryFor(raw: String): CvRepository? =
    baseUrl(raw)?.let { CvRepository(createCvApi(it)) }
