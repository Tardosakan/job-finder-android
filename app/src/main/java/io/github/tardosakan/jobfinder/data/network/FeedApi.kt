package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** The Asus's JSON API. Retrofit writes the HTTP code behind this interface. */
interface FeedApi {
    /**
     * The ranked feed, as the web app's List shows it.
     *
     * @param sort one of the server's sorts: "score", "salary", "newest", "experience".
     * @throws retrofit2.HttpException when the server answers with an error (403, 422, 500…).
     * @throws java.io.IOException when the server can't be reached (no network, Tailscale off).
     */
    @GET("api/feed") // no leading "/": the path goes after the base URL
    suspend fun feed(
        @Query("sort") sort: String = "score"
    ): FeedDto

    /**
     * One job's detail, ranked as the feed ranks it now.
     *
     * @throws retrofit2.HttpException 404 when the job is no longer in the feed.
     * @throws java.io.IOException when the server can't be reached.
     */
    @GET("api/jobs/{id}")
    suspend fun job(@Path("id") id: Long): JobDetailDto
}

// The server may add fields the app doesn't know yet; they must not break it.
private val json = Json { ignoreUnknownKeys = true }

/** A [FeedApi] for the server at [baseUrl], which must end in "/" (see `baseUrl()`). */
fun createFeedApi(baseUrl: String): FeedApi = Retrofit
    .Builder()
    .baseUrl(baseUrl)
    .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
    .build()
    .create()
