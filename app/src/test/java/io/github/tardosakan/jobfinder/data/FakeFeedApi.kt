package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.AddedInDto
import io.github.tardosakan.jobfinder.data.network.AddedOutDto
import io.github.tardosakan.jobfinder.data.network.AppliedDto
import io.github.tardosakan.jobfinder.data.network.ApplyDetailsInDto
import io.github.tardosakan.jobfinder.data.network.ApplyKitDto
import io.github.tardosakan.jobfinder.data.network.AutoApproveCvInDto
import io.github.tardosakan.jobfinder.data.network.CvAfterLikeInDto
import io.github.tardosakan.jobfinder.data.network.DecisionDto
import io.github.tardosakan.jobfinder.data.network.DecisionInDto
import io.github.tardosakan.jobfinder.data.network.FeedApi
import io.github.tardosakan.jobfinder.data.network.FeedDto
import io.github.tardosakan.jobfinder.data.network.FiltersDto
import io.github.tardosakan.jobfinder.data.network.FormDto
import io.github.tardosakan.jobfinder.data.network.HeadingInDto
import io.github.tardosakan.jobfinder.data.network.JobDetailDto
import io.github.tardosakan.jobfinder.data.network.JobDto
import io.github.tardosakan.jobfinder.data.network.JobListDto
import io.github.tardosakan.jobfinder.data.network.JobListItemDto
import io.github.tardosakan.jobfinder.data.network.JobPickInDto
import io.github.tardosakan.jobfinder.data.network.LanguageInDto
import io.github.tardosakan.jobfinder.data.network.MyJobsDto
import io.github.tardosakan.jobfinder.data.network.PayInDto
import io.github.tardosakan.jobfinder.data.network.RouteInDto
import io.github.tardosakan.jobfinder.data.network.SavedDto
import io.github.tardosakan.jobfinder.data.network.SettingsDto
import io.github.tardosakan.jobfinder.data.network.StatusDto
import kotlinx.coroutines.CompletableDeferred
import kotlinx.serialization.json.JsonObject

/**
 * A hand-written stand-in for the server: answers [feed] and [detail] (or throws [error]),
 * saves decisions as [decisionId] (or throws [saveError]), and remembers what it was asked.
 * All are `var`s, so a test can change the answer between calls. [saveError] is apart from
 * [error], so a save can fail while the feed still loads; with a [saveGate], a save waits
 * until the test completes it (a slow server); [undoGate] does the same for an Undo, and
 * [undoError], when set, fails only Undo. Saved: [saved] (or [error]); Mark applied answers
 * [appliedText] (or throws [markError]), and waits for [markGate] when one is set. The
 * status: [status] (or throws [statusError], apart from [error]; waits for [statusGate]
 * when one is set). Filters: [filters] (or
 * [error]); saving the form answers [filters] with that form, an `empty` state turned
 * `confirmed` as the server does (or throws [formError]), and waits for [formGate] when one
 * is set; "Looks right" answers [filters] as `confirmed` (or throws [formError]).
 */
internal class FakeFeedApi(
    var feed: FeedDto? = null,
    var error: Exception? = null,
    var detail: JobDetailDto? = null,
    var decisionId: Long = 1,
    var saveError: Exception? = null,
    var saveGate: CompletableDeferred<Unit>? = null,
    var undoGate: CompletableDeferred<Unit>? = null,
    var undoError: Exception? = null,
    var saved: SavedDto? = null,
    var appliedText: String = "Applied 26 Oct",
    var markError: Exception? = null,
    var markGate: CompletableDeferred<Unit>? = null,
    var status: StatusDto? = null,
    var statusError: Exception? = null,
    var statusGate: CompletableDeferred<Unit>? = null,
    var filters: FiltersDto? = null,
    var formError: Exception? = null,
    var formGate: CompletableDeferred<Unit>? = null,
    var settings: SettingsDto? = null,
    var settingsError: Exception? = null,
    var settingsGate: CompletableDeferred<Unit>? = null,
    var feedGate: CompletableDeferred<Unit>? = null
) : FeedApi {
    val sorts = mutableListOf<String>()
    val jobIds = mutableListOf<Long>()
    val decided = mutableListOf<DecisionInDto>()
    val undone = mutableListOf<Long>()
    val marked = mutableListOf<Long>()
    val madeCv = mutableListOf<Long>()
    val savedForms = mutableListOf<FormDto>()
    val savedPays = mutableListOf<String>()
    val savedLanguages = mutableListOf<String>()
    val savedCvAfterLike = mutableListOf<Boolean>()
    val savedAutoApproveCv = mutableListOf<Boolean>()

    // Holds a settings GET (a slow load), apart from [settingsGate], which holds saves.
    var settingsLoadGate: CompletableDeferred<Unit>? = null

    // My searches: [searches] answers, [jobList] is the list; a pick adds the list job
    // (its English name) as the server does; [searchError] fails pick and remove,
    // [searchGate] holds a pick (a slow server).
    var searches: MyJobsDto? = null
    var jobList: List<JobListItemDto> = emptyList()
    var searchError: Exception? = null
    var searchGate: CompletableDeferred<Unit>? = null
    val pickedJobs = mutableListOf<String>()
    val removedJobs = mutableListOf<String>()
    val failPays = mutableSetOf<String>()
    var confirms = 0
    var savedCalls = 0
    var statusCalls = 0
    var makeCvError: Exception? = null

    // Jobs added by hand: what was sent, and the answers ([addError], [addGate] for a slow
    // server; [addedError] fails heading, read and remove).
    val added = mutableListOf<AddedInDto>()
    val headings = mutableListOf<Pair<Long, HeadingInDto>>()
    val readAgain = mutableListOf<Long>()
    val removed = mutableListOf<Long>()
    var addedOut = AddedOutDto(decisionId = 9, postingId = 40, short = false)
    var addError: Exception? = null
    var addGate: CompletableDeferred<Unit>? = null
    var addedError: Exception? = null
    var savedGate: CompletableDeferred<Unit>? = null // a slow Saved load

    // Apply: [kit] answers the kit and a route change (with the new route, `chosen` when one
    // was sent); [kitError] fails both; [routes] holds what was sent (null: the app picks).
    var kit: ApplyKitDto? = null
    var kitError: Exception? = null
    val routes = mutableListOf<String?>()
    val savedApplyDetails = mutableListOf<ApplyDetailsInDto>()

    override suspend fun feed(sort: String): FeedDto {
        sorts += sort
        feedGate?.await()
        error?.let { throw it }
        return checkNotNull(feed)
    }

    override suspend fun job(id: Long): JobDetailDto {
        jobIds += id
        error?.let { throw it }
        return checkNotNull(detail)
    }

    override suspend fun decide(body: DecisionInDto): DecisionDto {
        decided += body
        saveGate?.await()
        saveError?.let { throw it }
        return DecisionDto(decisionId)
    }

    override suspend fun undo(decisionId: Long) {
        undone += decisionId
        undoGate?.await()
        (undoError ?: saveError)?.let { throw it }
    }

    override suspend fun saved(): SavedDto {
        savedCalls++
        val answer = saved // as it was when asked: a slow load answers the older list
        savedGate?.await()
        error?.let { throw it }
        return checkNotNull(answer)
    }

    override suspend fun applied(decisionId: Long): AppliedDto {
        marked += decisionId
        markGate?.await()
        markError?.let { throw it }
        return AppliedDto(decisionId, "2026-10-26T10:00:00+02:00", appliedText)
    }

    override suspend fun makeCv(decisionId: Long) {
        madeCv += decisionId
        makeCvError?.let { throw it }
    }

    override suspend fun status(): StatusDto {
        statusCalls++
        statusGate?.await()
        statusError?.let { throw it }
        return checkNotNull(status)
    }

    override suspend fun filters(): FiltersDto {
        error?.let { throw it }
        return checkNotNull(filters)
    }

    override suspend fun saveForm(body: FormDto): FiltersDto {
        savedForms += body
        formGate?.await()
        formError?.let { throw it }
        val now = checkNotNull(filters)
        val state = if (now.state == "empty") "confirmed" else now.state
        return now.copy(state = state, form = body).also { filters = it }
    }

    override suspend fun confirmFilters(body: JsonObject): FiltersDto {
        confirms++
        formError?.let { throw it }
        return checkNotNull(filters).copy(state = "confirmed").also { filters = it }
    }

    override suspend fun add(body: AddedInDto): AddedOutDto {
        added += body
        addGate?.await()
        addError?.let { throw it }
        return addedOut
    }

    override suspend fun heading(decisionId: Long, body: HeadingInDto) {
        headings += decisionId to body
        addedError?.let { throw it }
    }

    override suspend fun readAgain(decisionId: Long) {
        readAgain += decisionId
        addedError?.let { throw it }
    }

    override suspend fun removeSaved(decisionId: Long) {
        removed += decisionId
        addedError?.let { throw it }
    }

    override suspend fun settings(): SettingsDto {
        settingsLoadGate?.await()
        settingsError?.let { throw it }
        return checkNotNull(settings)
    }

    override suspend fun savePay(body: PayInDto): SettingsDto {
        settingsGate?.await()
        settingsError?.let { throw it }
        if (body.payPeriod in failPays) throw java.io.IOException("lost")
        savedPays += body.payPeriod
        return checkNotNull(settings).copy(payPeriod = body.payPeriod).also { settings = it }
    }

    override suspend fun saveLanguage(body: LanguageInDto): SettingsDto {
        settingsGate?.await()
        settingsError?.let { throw it }
        savedLanguages += body.language
        return checkNotNull(settings).copy(language = body.language).also { settings = it }
    }

    override suspend fun saveCvAfterLike(body: CvAfterLikeInDto): SettingsDto {
        settingsGate?.await()
        settingsError?.let { throw it }
        savedCvAfterLike += body.cvAfterLike
        return checkNotNull(settings).copy(cvAfterLike = body.cvAfterLike).also { settings = it }
    }

    override suspend fun saveAutoApproveCv(body: AutoApproveCvInDto): SettingsDto {
        settingsGate?.await()
        settingsError?.let { throw it }
        savedAutoApproveCv += body.autoApproveCv
        return checkNotNull(settings)
            .copy(autoApproveCv = body.autoApproveCv)
            .also { settings = it }
    }

    override suspend fun saveApplyDetails(body: ApplyDetailsInDto): SettingsDto {
        settingsGate?.await()
        settingsError?.let { throw it }
        savedApplyDetails += body
        return checkNotNull(settings)
            .copy(
                applySalary = body.salary,
                applyStart = body.start,
                applySignOff = body.signOff,
                applySalaryMode = body.salaryMode,
                applyStartMode = body.startMode,
                applyStartWeeks = body.startWeeks,
                applyStartDate = body.startDate ?: checkNotNull(settings).applyStartDate
            )
            .also { settings = it }
    }

    override suspend fun applyKit(decisionId: Long): ApplyKitDto {
        kitError?.let { throw it }
        return checkNotNull(kit)
    }

    override suspend fun route(decisionId: Long, body: RouteInDto): ApplyKitDto {
        routes += body.route
        kitError?.let { throw it }
        val now = checkNotNull(kit)
        return now.copy(route = body.route ?: "form", chosen = body.route != null)
            .also { kit = it }
    }

    override suspend fun searches(): MyJobsDto {
        error?.let { throw it }
        return checkNotNull(searches)
    }

    override suspend fun pickJob(body: JobPickInDto): MyJobsDto {
        searchGate?.await()
        searchError?.let { throw it }
        pickedJobs += body.job
        val now = checkNotNull(searches)
        val job = jobList.first { it.id == body.job }
        return now.copy(jobs = now.jobs + JobDto(job.id, job.en, job.field)).also { searches = it }
    }

    override suspend fun removeJob(id: String): MyJobsDto {
        searchError?.let { throw it }
        removedJobs += id
        val now = checkNotNull(searches)
        return now.copy(jobs = now.jobs.filter { it.id != id }).also { searches = it }
    }

    override suspend fun jobList(): JobListDto {
        error?.let { throw it }
        return JobListDto(jobList)
    }
}
