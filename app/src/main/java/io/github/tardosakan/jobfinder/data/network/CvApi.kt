package io.github.tardosakan.jobfinder.data.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * The Asus's CV routes: the master CV, the photo, the tailored CVs. Every call throws a
 * `retrofit2.HttpException` when the server refuses (the body's `detail` says why, in plain
 * words) and a `java.io.IOException` when it can't be reached.
 */
interface CvApi {
    /** The master CVs, their sections and the worker's open requests. */
    @GET("api/cv/view")
    suspend fun cvView(): CvViewDto

    /** A new CV PDF to read (400 not a PDF, 409 one is being read, 413 too big). */
    @POST("api/cv/import")
    suspend fun importCv(@Body body: ImportInDto): RequestDto

    /** Changes one field of master CV [id] (422 with the reason when the value is wrong). */
    @POST("api/cv/{id}/field")
    suspend fun cvField(@Path("id") id: Long, @Body body: FieldInDto)

    /** Removes one item (a job, a skill…) of master CV [id]. */
    @POST("api/cv/{id}/remove")
    suspend fun cvRemove(@Path("id") id: Long, @Body body: PathInDto)

    /** Saves one item's fields of master CV [id]; the other language follows. */
    @POST("api/cv/{id}/item")
    suspend fun cvItem(@Path("id") id: Long, @Body body: ItemInDto)

    /** Adds an item to master CV [id] (and to the other language). */
    @POST("api/cv/{id}/add")
    suspend fun cvAdd(@Path("id") id: Long, @Body body: AddInDto)

    /** Sends a failed or refused update of the other language again. */
    @Headers("Content-Type: application/json")
    @POST("api/cv/mirror/retry")
    suspend fun cvMirrorRetry(): RequestDto

    /** Approves master CV [id]; no body, so the JSON header is set by hand. */
    @Headers("Content-Type: application/json")
    @POST("api/cv/{id}/approve")
    suspend fun cvApprove(@Path("id") id: Long)

    /** Tailored CV [id] with its sections and marks (404 when it is gone). */
    @GET("api/tailored/{id}/view")
    suspend fun tailoredView(@Path("id") id: Long): TailoredViewDto

    /** Changes one field of a tailored draft. */
    @POST("api/tailored/{id}/field")
    suspend fun tailoredField(@Path("id") id: Long, @Body body: FieldInDto): TailoredOutDto

    /** Removes one item of a tailored draft. */
    @POST("api/tailored/{id}/remove")
    suspend fun tailoredRemove(@Path("id") id: Long, @Body body: PathInDto): TailoredOutDto

    /** Confirms one 🟡 mark of a tailored draft. */
    @POST("api/tailored/{id}/confirm")
    suspend fun tailoredConfirm(@Path("id") id: Long, @Body body: PathInDto): TailoredOutDto

    /** Approves a tailored draft (409 while something still blocks it). */
    @Headers("Content-Type: application/json")
    @POST("api/tailored/{id}/approve")
    suspend fun tailoredApprove(@Path("id") id: Long): TailoredOutDto

    /** The CV photo's bytes (404 when there is none). */
    @GET("me/photo")
    suspend fun photo(): ResponseBody

    /** A new CV photo (413 over 1 MB, 422 not a JPEG or PNG). */
    @POST("api/me/photo")
    suspend fun setPhoto(@Body body: PhotoInDto): PhotoOutDto

    /** Removes the CV photo. */
    @Headers("Content-Type: application/json")
    @POST("api/me/photo/remove")
    suspend fun removePhoto(): PhotoOutDto

    /** An approved tailored CV's PDF (404 when it is gone, e.g. after applying). */
    @GET("cv/tailored/{id}/pdf")
    suspend fun pdf(@Path("id") id: Long): ResponseBody
}

/** A [CvApi] for the server at [baseUrl], which must end in "/" (see `baseUrl()`). */
fun createCvApi(baseUrl: String): CvApi = Retrofit
    .Builder()
    .baseUrl(baseUrl)
    .addConverterFactory(apiJson.asConverterFactory("application/json".toMediaType()))
    .build()
    .create()
