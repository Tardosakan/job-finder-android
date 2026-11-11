package io.github.tardosakan.jobfinder.files

import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage

/**
 * An approved CV as the file picker lists it: [name] is the server's
 * "Teszt Elek - CV - Minta Kft.pdf" (what the employer sees), [summary] the job title
 * under it, so two CVs for one company can be told apart.
 */
data class PickerFile(val tailoredId: Long, val name: String, val summary: String)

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
        PickerFile(id, name, job.title)
    }
}
