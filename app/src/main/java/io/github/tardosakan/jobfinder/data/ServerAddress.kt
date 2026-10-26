package io.github.tardosakan.jobfinder.data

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
