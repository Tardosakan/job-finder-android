package io.github.tardosakan.jobfinder.files

import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

/**
 * An approved CV as the file picker lists it: [name] is the server's
 * "IT Support Engineer - Minta Kft.pdf" (also what the employer sees), [summary] the
 * full job title under it (the name may shorten it), [size] the PDF's bytes and
 * [modified] when it was approved (epoch milliseconds). A reading app such as Chrome
 * takes both from the row and hands them to the website: with no size it sees an empty
 * file, and with no date profession.hu's upload ignored the file.
 */
data class PickerFile(
    val tailoredId: Long,
    val name: String,
    val summary: String,
    val size: Long? = null,
    val modified: Long? = null
)

/** The server's ISO time as epoch milliseconds; null when missing or unreadable. */
fun epochMillis(iso: String?): Long? = iso?.let {
    try {
        OffsetDateTime.parse(it).toInstant().toEpochMilli()
    } catch (_: DateTimeParseException) {
        null
    }
}

/**
 * The CVs to offer in the file picker: approved, for jobs still open (not applied to, ad
 * not closed).
 */
fun pickerFiles(saved: List<SavedJob>): List<PickerFile> = saved.mapNotNull { job ->
    val id = job.cv.tailoredId
    val name = job.cv.pdfName
    if (job.stage != Stage.OPEN || job.cv.stage != CvStage.APPROVED || id == null || name == null) {
        null
    } else {
        PickerFile(id, name, job.title, job.cv.pdfSize, epochMillis(job.cv.approvedAt))
    }
}
