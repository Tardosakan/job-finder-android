package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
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

    /**
     * Saves a decision; the answer holds its id, for Undo.
     *
     * @throws retrofit2.HttpException 404 when the job is gone, 409 when the server refuses
     *   it (already decided, today's run still reading it).
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/decisions")
    suspend fun decide(@Body body: DecisionInDto): DecisionDto

    /**
     * Undoes decision [decisionId]; the answer's body isn't needed.
     *
     * With no body Retrofit would send no Content-Type, and the server refuses a POST that
     * isn't JSON (415): hence the header.
     *
     * @throws retrofit2.HttpException 409 when it isn't the latest decision.
     * @throws java.io.IOException when the server can't be reached.
     */
    @Headers("Content-Type: application/json")
    @POST("api/decisions/{id}/undo")
    suspend fun undo(@Path("id") decisionId: Long)

    /**
     * The jobs marked Interested, newest first, as the web app's Saved tab shows them.
     *
     * @throws retrofit2.HttpException when the server answers with an error.
     * @throws java.io.IOException when the server can't be reached.
     */
    @GET("api/saved")
    suspend fun saved(): SavedDto

    /**
     * Marks saved decision [decisionId] applied; a second mark keeps the first date.
     *
     * No body, so the JSON header is set by hand, as for [undo].
     *
     * @throws retrofit2.HttpException 404 when it is no longer saved (undone), 409 when it
     *   isn't a like.
     * @throws java.io.IOException when the server can't be reached.
     */
    @Headers("Content-Type: application/json")
    @POST("api/decisions/{id}/applied")
    suspend fun applied(@Path("id") decisionId: Long): AppliedDto

    /**
     * Asks the worker for a tailored CV for saved decision [decisionId] ("Make CV", and
     * "Try again" after a failure). The answer (the new stage) isn't needed: Saved reloads.
     *
     * @throws retrofit2.HttpException 404 when it is no longer saved, 409 when a CV is
     *   already being made or the job was applied to.
     * @throws java.io.IOException when the server can't be reached.
     */
    @Headers("Content-Type: application/json")
    @POST("api/decisions/{id}/cv")
    suspend fun makeCv(@Path("id") decisionId: Long)

    /**
     * The latest run and when the next one starts, as the web's status line shows them.
     *
     * @throws retrofit2.HttpException when the server answers with an error.
     * @throws java.io.IOException when the server can't be reached.
     */
    @GET("api/status")
    suspend fun status(): StatusDto

    /**
     * Every rule and what it does, as the web's Filters page (read-only).
     *
     * @throws retrofit2.HttpException when the server answers with an error.
     * @throws java.io.IOException when the server can't be reached.
     */
    @GET("api/filters")
    suspend fun filters(): FiltersDto

    /**
     * Saves the account's job types (the whole list); the answer is the rules as they are now.
     *
     * @throws retrofit2.HttpException 422 when the list is empty or a name too long, 409 when
     *   the account has no job-type rule.
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/filters/families")
    suspend fun saveFamilies(@Body body: FamiliesInDto): FiltersDto
}

// The server may add fields the app doesn't know yet; they must not break it.
internal val apiJson = Json { ignoreUnknownKeys = true }

/** A [FeedApi] for the server at [baseUrl], which must end in "/" (see `baseUrl()`). */
fun createFeedApi(baseUrl: String): FeedApi = Retrofit
    .Builder()
    .baseUrl(baseUrl)
    .addConverterFactory(apiJson.asConverterFactory("application/json".toMediaType()))
    .build()
    .create()
