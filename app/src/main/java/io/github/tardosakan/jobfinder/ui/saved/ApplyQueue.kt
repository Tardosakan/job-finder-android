package io.github.tardosakan.jobfinder.ui.saved

import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage

/**
 * Ready to apply: the job is open, its ad read, its CV approved (or already sent). Its
 * row's main button is Apply.
 */
fun SavedJob.readyToApply(): Boolean = stage == Stage.OPEN &&
    reading == null &&
    (cv.stage == CvStage.APPROVED || cv.stage == CvStage.SENT)

/**
 * To apply as the apply queue (the plan: "Apply, back, next"): the jobs [readyToApply]
 * first, the quickest route first (Email, then Quick apply, then Form), then all the
 * others. Within each part the order of [jobs] stays (`sortedBy` keeps ties in place).
 */
fun applyQueue(jobs: List<SavedJob>): List<SavedJob> {
    val (ready, rest) = jobs.partition { it.readyToApply() }
    return ready.sortedBy { it.route.ordinal } + rest
}
