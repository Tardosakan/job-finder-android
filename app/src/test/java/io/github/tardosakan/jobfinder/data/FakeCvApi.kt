package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.AddInDto
import io.github.tardosakan.jobfinder.data.network.CvApi
import io.github.tardosakan.jobfinder.data.network.CvViewDto
import io.github.tardosakan.jobfinder.data.network.FieldInDto
import io.github.tardosakan.jobfinder.data.network.ImportInDto
import io.github.tardosakan.jobfinder.data.network.ItemInDto
import io.github.tardosakan.jobfinder.data.network.PathInDto
import io.github.tardosakan.jobfinder.data.network.PhotoInDto
import io.github.tardosakan.jobfinder.data.network.PhotoOutDto
import io.github.tardosakan.jobfinder.data.network.RequestDto
import io.github.tardosakan.jobfinder.data.network.TailoredOutDto
import io.github.tardosakan.jobfinder.data.network.TailoredViewDto
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody

/**
 * A hand-written stand-in for the server's CV routes: answers [view] and [tailored] (or
 * throws [error]) and writes down every change it was sent, in [sent] ("field 3 skills[0]
 * …"). [photo] is the stored photo (`null`: none, a 404); [pdf] the tailored PDF.
 */
internal class FakeCvApi(
    var view: CvViewDto? = null,
    var tailored: TailoredViewDto? = null,
    var error: Exception? = null,
    var photo: ByteArray? = null,
    var pdf: ByteArray = "%PDF-1.4 made up".toByteArray()
) : CvApi {
    val sent = mutableListOf<String>()
    var viewCalls = 0
    var tailoredCalls = 0

    override suspend fun cvView(): CvViewDto {
        viewCalls++
        error?.let { throw it }
        return checkNotNull(view)
    }

    override suspend fun importCv(body: ImportInDto): RequestDto {
        sent += "import ${body.filename} ${body.pdfBase64}"
        error?.let { throw it }
        return RequestDto(1, "cv_import", "queued", true, "Reading your CV…")
    }

    override suspend fun cvField(id: Long, body: FieldInDto) {
        sent += "field $id ${body.path} ${body.value}"
        error?.let { throw it }
    }

    override suspend fun cvItem(id: Long, body: ItemInDto) {
        sent += "item $id ${body.item} ${body.values}"
        error?.let { throw it }
    }

    override suspend fun cvAdd(id: Long, body: AddInDto) {
        sent += "add $id ${body.section} ${body.values}"
        error?.let { throw it }
    }

    override suspend fun cvMirrorRetry(): RequestDto {
        sent += "retry mirror"
        error?.let { throw it }
        return RequestDto(8, "cv_mirror", "queued", true, "English updating…")
    }

    override suspend fun cvRemove(id: Long, body: PathInDto) {
        sent += "remove $id ${body.path}"
        error?.let { throw it }
    }

    override suspend fun cvApprove(id: Long) {
        sent += "approve $id"
        error?.let { throw it }
    }

    override suspend fun tailoredView(id: Long): TailoredViewDto {
        tailoredCalls++
        error?.let { throw it }
        return checkNotNull(tailored)
    }

    override suspend fun tailoredField(id: Long, body: FieldInDto): TailoredOutDto {
        sent += "tfield $id ${body.path} ${body.value}"
        error?.let { throw it }
        return checkNotNull(tailored).out
    }

    override suspend fun tailoredRemove(id: Long, body: PathInDto): TailoredOutDto {
        sent += "tremove $id ${body.path}"
        error?.let { throw it }
        return checkNotNull(tailored).out
    }

    override suspend fun tailoredConfirm(id: Long, body: PathInDto): TailoredOutDto {
        sent += "confirm $id ${body.path}"
        error?.let { throw it }
        return checkNotNull(tailored).out
    }

    override suspend fun tailoredApprove(id: Long): TailoredOutDto {
        sent += "tapprove $id"
        error?.let { throw it }
        return checkNotNull(tailored).out
    }

    override suspend fun photo(): ResponseBody {
        error?.let { throw it }
        // No photo: the server's 404, as the repository expects.
        return photo?.toResponseBody() ?: throw refusal(404, "No photo.")
    }

    override suspend fun setPhoto(body: PhotoInDto): PhotoOutDto {
        sent += "photo ${body.data.length}"
        error?.let { throw it }
        return PhotoOutDto("2026-10-28T10:00:00+01:00")
    }

    override suspend fun removePhoto(): PhotoOutDto {
        sent += "remove photo"
        error?.let { throw it }
        return PhotoOutDto(null)
    }

    override suspend fun pdf(id: Long): ResponseBody {
        error?.let { throw it }
        return pdf.toResponseBody()
    }
}
