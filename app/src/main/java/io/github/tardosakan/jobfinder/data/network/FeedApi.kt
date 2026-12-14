package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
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
     * The profile's settings; the app uses the pay choice.
     *
     * @throws java.io.IOException when the server can't be reached.
     */
    @GET("api/settings")
    suspend fun settings(): SettingsDto

    /**
     * Saves the pay choice (only that field: the server leaves the others alone).
     *
     * @throws retrofit2.HttpException 422 for a period the server doesn't know.
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/settings")
    suspend fun savePay(@Body body: PayInDto): SettingsDto

    /**
     * Saves the account's language (only that field); the server's own words follow it.
     *
     * @throws retrofit2.HttpException 422 for a language the server doesn't know.
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/settings")
    suspend fun saveLanguage(@Body body: LanguageInDto): SettingsDto

    /**
     * Saves whether a like (Interested) starts a CV at once (only that field).
     *
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/settings")
    suspend fun saveCvAfterLike(@Body body: CvAfterLikeInDto): SettingsDto

    /**
     * Saves whether a new CV with no red mark is approved by itself (only that field).
     *
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/settings")
    suspend fun saveAutoApproveCv(@Body body: AutoApproveCvInDto): SettingsDto

    /**
     * Saves the three apply details (only those fields).
     *
     * @throws retrofit2.HttpException 422 when one is longer than 200 characters.
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/settings")
    suspend fun saveApplyDetails(@Body body: ApplyDetailsInDto): SettingsDto

    /**
     * The account's jobs in My searches.
     *
     * @throws java.io.IOException when the server can't be reached.
     */
    @GET("api/searches")
    suspend fun searches(): MyJobsDto

    /**
     * Picks a job of the list by its id; the answer is the account's whole list.
     *
     * @throws retrofit2.HttpException 422 (not a list id, a 16th) or 409 (already
     *   picked), with the server's words in `detail`.
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/searches")
    suspend fun pickJob(@Body body: JobPickInDto): MyJobsDto

    /**
     * Removes job [id] (no body: hence the JSON header, as Undo's).
     *
     * @throws retrofit2.HttpException 404 when the account hasn't picked it.
     * @throws java.io.IOException when the server can't be reached.
     */
    @Headers("Content-Type: application/json")
    @POST("api/searches/{id}/remove")
    suspend fun removeJob(@Path("id") id: String): MyJobsDto

    /**
     * The whole job list, for the suggestions under the box.
     *
     * @throws java.io.IOException when the server can't be reached.
     */
    @GET("api/jobs/list")
    suspend fun jobList(): JobListDto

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
     * Everything Apply needs for saved decision [decisionId]: its route, the email, the CV, the
     * answers to copy.
     *
     * @throws retrofit2.HttpException 404 when it isn't this account's like.
     * @throws java.io.IOException when the server can't be reached.
     */
    @GET("api/decisions/{id}/apply")
    suspend fun applyKit(@Path("id") decisionId: Long): ApplyKitDto

    /**
     * Picks decision [decisionId]'s route by hand (`null` in [body]: the app picks again);
     * the answer is the kit with the new route.
     *
     * @throws retrofit2.HttpException 404 when it isn't this account's like, 422 for a route
     *   the server doesn't know.
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/decisions/{id}/route")
    suspend fun route(@Path("id") decisionId: Long, @Body body: RouteInDto): ApplyKitDto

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
     * The account's filter form, its state and how many jobs it hides now.
     *
     * @throws retrofit2.HttpException when the server answers with an error.
     * @throws java.io.IOException when the server can't be reached.
     */
    @GET("api/filters")
    suspend fun filters(): FiltersDto

    /**
     * Saves the whole form; the answer is the filters as they are now.
     *
     * @throws retrofit2.HttpException 422 when an entry is wrong (an unknown place or
     *   language, too many words), 409 when the account's rules were imported from a file
     *   and not yet converted; the body's `detail` says which, in plain words.
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/filters/form")
    suspend fun saveForm(@Body body: FormDto): FiltersDto

    /**
     * "Looks right": the form filled in from the CV is checked. [body] is `{}` (a POST must
     * be JSON).
     *
     * @throws retrofit2.HttpException 409 when the account has no form yet.
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/filters/confirm")
    suspend fun confirmFilters(@Body body: JsonObject): FiltersDto

    /**
     * Adds a job by hand: [body] is the whole pasted ad and its link. The job is saved at
     * once (a like) and the worker reads its title, company and facts.
     *
     * @throws retrofit2.HttpException 422 when the paste is blank or too long, or the link
     *   is not http(s); the body's `detail` says which.
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/added")
    suspend fun add(@Body body: AddedInDto): AddedOutDto

    /**
     * Sets added job [decisionId]'s title and company (the ⋮ menu's Edit).
     *
     * @throws retrofit2.HttpException 404 when it isn't this account's added job, 422 for a
     *   blank or too long title.
     * @throws java.io.IOException when the server can't be reached.
     */
    @POST("api/added/{id}/heading")
    suspend fun heading(@Path("id") decisionId: Long, @Body body: HeadingInDto)

    /**
     * Has the worker read added job [decisionId] again ("Try again"). No body: the JSON
     * header is set by hand, as for [undo].
     *
     * @throws retrofit2.HttpException 404 when it is gone, 409 while it is being read.
     * @throws java.io.IOException when the server can't be reached.
     */
    @Headers("Content-Type: application/json")
    @POST("api/added/{id}/read")
    suspend fun readAgain(@Path("id") decisionId: Long)

    /**
     * Removes saved job [decisionId] from Saved, with its CV: a found job's like becomes a
     * pass (it doesn't come back to the Feed), a job added by hand is deleted whole. No
     * body, as [readAgain].
     *
     * @throws retrofit2.HttpException 404 when it is gone, 409 when it was applied to.
     * @throws java.io.IOException when the server can't be reached.
     */
    @Headers("Content-Type: application/json")
    @POST("api/decisions/{id}/remove")
    suspend fun removeSaved(@Path("id") decisionId: Long)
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
