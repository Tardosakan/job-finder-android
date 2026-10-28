package io.github.tardosakan.jobfinder.files

import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage

/** An approved CV as the file picker lists it: "Minta Kft – Junior SOC Analyst.pdf". */
data class PickerFile(val tailoredId: Long, val name: String)

/**
 * The CVs to offer in the file picker: approved, for jobs still open (not applied to, ad
 * not closed). Named from the server's "CV - company - role.pdf", without "CV - ".
 */
fun pickerFiles(saved: List<SavedJob>): List<PickerFile> = saved.mapNotNull { job ->
    val id = job.cv.tailoredId
    val name = job.cv.pdfName
    if (job.stage != Stage.OPEN || job.cv.stage != CvStage.APPROVED || id == null || name == null) {
        null
    } else {
        PickerFile(id, pickerName(name))
    }
}

private fun pickerName(server: String): String {
    val rest = server.removePrefix("CV - ")
    // No company: the server writes "-" in its place.
    if (rest.startsWith("- - ")) return rest.removePrefix("- - ")
    return rest.replaceFirst(" - ", " – ")
}
