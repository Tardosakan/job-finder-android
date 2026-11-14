package io.github.tardosakan.jobfinder.work

import io.github.tardosakan.jobfinder.model.SavedJob

/** Notices for tests: [allowed] and [inFront] as set, and every post remembered. */
internal class FakeNotices(var allowed: Boolean = true, var inFront: Boolean = false) : Notices {
    var mornings = 0
    val applied = mutableListOf<SavedJob>()
    val cv = mutableListOf<CvNews>()

    override fun allowed(): Boolean = allowed

    override fun inFront(): Boolean = inFront

    override fun morning() {
        mornings++
    }

    override fun applied(jobs: List<SavedJob>) {
        applied += jobs
    }

    override fun cv(news: List<CvNews>) {
        cv += news
    }
}
