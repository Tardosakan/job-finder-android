package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.AddedInDto
import io.github.tardosakan.jobfinder.data.network.ApplyDetailsInDto
import io.github.tardosakan.jobfinder.data.network.ApplyKitDto
import io.github.tardosakan.jobfinder.data.network.AutoApproveCvInDto
import io.github.tardosakan.jobfinder.data.network.CvAfterLikeInDto
import io.github.tardosakan.jobfinder.data.network.DecisionInDto
import io.github.tardosakan.jobfinder.data.network.FactDto
import io.github.tardosakan.jobfinder.data.network.FeedApi
import io.github.tardosakan.jobfinder.data.network.FeedRowDto
import io.github.tardosakan.jobfinder.data.network.FiltersDto
import io.github.tardosakan.jobfinder.data.network.FormDto
import io.github.tardosakan.jobfinder.data.network.HeadingInDto
import io.github.tardosakan.jobfinder.data.network.JobDetailDto
import io.github.tardosakan.jobfinder.data.network.JobListItemDto
import io.github.tardosakan.jobfinder.data.network.JobPickInDto
import io.github.tardosakan.jobfinder.data.network.LanguageInDto
import io.github.tardosakan.jobfinder.data.network.MyJobsDto
import io.github.tardosakan.jobfinder.data.network.PayInDto
import io.github.tardosakan.jobfinder.data.network.ReasonDto
import io.github.tardosakan.jobfinder.data.network.RequirementDto
import io.github.tardosakan.jobfinder.data.network.RouteInDto
import io.github.tardosakan.jobfinder.data.network.SavedCvDto
import io.github.tardosakan.jobfinder.data.network.SavedRowDto
import io.github.tardosakan.jobfinder.data.network.SettingsDto
import io.github.tardosakan.jobfinder.data.network.StatusDto
import io.github.tardosakan.jobfinder.model.AppliedDetail
import io.github.tardosakan.jobfinder.model.ApplyDetails
import io.github.tardosakan.jobfinder.model.ApplyKit
import io.github.tardosakan.jobfinder.model.ApplyRoute
import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.CvState
import io.github.tardosakan.jobfinder.model.DEFAULT_NOTICE_WEEKS
import io.github.tardosakan.jobfinder.model.DistanceBand
import io.github.tardosakan.jobfinder.model.Fact
import io.github.tardosakan.jobfinder.model.Feed
import io.github.tardosakan.jobfinder.model.FilterForm
import io.github.tardosakan.jobfinder.model.FilterState
import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.model.JobDetail
import io.github.tardosakan.jobfinder.model.KitField
import io.github.tardosakan.jobfinder.model.Level
import io.github.tardosakan.jobfinder.model.MAX_NOTICE_WEEKS
import io.github.tardosakan.jobfinder.model.NextRun
import io.github.tardosakan.jobfinder.model.PayPeriod
import io.github.tardosakan.jobfinder.model.Reading
import io.github.tardosakan.jobfinder.model.Reason
import io.github.tardosakan.jobfinder.model.Requirement
import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import io.github.tardosakan.jobfinder.model.SalaryMode
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.model.StartMode
import io.github.tardosakan.jobfinder.model.Status
import io.github.tardosakan.jobfinder.model.Swipe
import io.github.tardosakan.jobfinder.ui.feed.ScoreSign
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.serialization.json.JsonObject

/**
 * The one place the app gets its jobs from (Google's data layer): screens ask here, never
 * the API itself. Errors are not hidden: they reach the caller, which shows them.
 */
class FeedRepository(private val api: FeedApi) {
    // The last answers, in memory only: a screen opened again shows them at once while it
    // loads afresh. @Volatile: the CV watcher reads Saved off the main thread.
    @Volatile
    var lastSaved: List<SavedJob>? = null
        private set

    @Volatile
    var lastFilters: Filters? = null
        private set

    private val jobsSeen = ConcurrentHashMap<Long, JobDetail>()

    /** Job [id] as it last loaded, `null` when it hasn't yet. */
    fun lastJob(id: Long): JobDetail? = jobsSeen[id]

    /** The ranked feed, sorted by [sort] ("score", "salary", "newest", "experience"). */
    suspend fun feed(sort: String = "score"): Feed {
        val answer = api.feed(sort)
        val jobs = answer.jobs.map { it.toJob() }
        return Feed(
            jobs,
            more = (answer.toDecide - jobs.size).coerceAtLeast(0),
            hidden = answer.hidden,
            runInProgress = answer.runInProgress
        )
    }

    /** The account's language ("hu" or "en"); null from a server that doesn't say. */
    suspend fun language(): String? = api.settings().language

    /** Saves [tag] as the account's language; the answer is what the server now has. */
    suspend fun setLanguage(tag: String): String? = api.saveLanguage(LanguageInDto(tag)).language

    /** The account's jobs in My searches. */
    suspend fun searches(): MyJobsDto = api.searches()

    /** Picks job [id] of the list; the answer is the account's whole list. */
    suspend fun pickJob(id: String): MyJobsDto = api.pickJob(JobPickInDto(id))

    /** Removes job [id]; the answer is the account's whole list. */
    suspend fun removeJob(id: String): MyJobsDto = api.removeJob(id)

    /** The whole job list (the suggestions). */
    suspend fun jobList(): List<JobListItemDto> = api.jobList().jobs

    /** Whether a like (Interested) starts a CV at once (it costs AI money). */
    suspend fun cvAfterLike(): Boolean = api.settings().cvAfterLike

    /** Saves [on]; the answer is what the server now has. */
    suspend fun setCvAfterLike(on: Boolean): Boolean =
        api.saveCvAfterLike(CvAfterLikeInDto(on)).cvAfterLike

    /** Whether the server approves a new CV with no red mark by itself. */
    suspend fun autoApproveCv(): Boolean = api.settings().autoApproveCv

    /** Saves [on]; the answer is what the server now has. */
    suspend fun setAutoApproveCv(on: Boolean): Boolean =
        api.saveAutoApproveCv(AutoApproveCvInDto(on)).autoApproveCv

    /** How the profile wants pay shown. */
    suspend fun payPeriod(): PayPeriod = PayPeriod.of(api.settings().payPeriod)

    /** Saves [pay]; the answer is what the server now has. */
    suspend fun setPayPeriod(pay: PayPeriod): PayPeriod =
        PayPeriod.of(api.savePay(PayInDto(pay.wire)).payPeriod)

    /** The apply details (Settings → Apply details). */
    suspend fun applyDetails(): ApplyDetails = api.settings().toApplyDetails()

    /** Saves [details]; the answer is what the server now has. */
    suspend fun setApplyDetails(details: ApplyDetails): ApplyDetails = api
        .saveApplyDetails(details.toInDto())
        .toApplyDetails()

    /** One job in full; a 404 `HttpException` when it is no longer in the feed. */
    suspend fun job(id: Long): JobDetail = api.job(id).toJobDetail().also { jobsSeen[id] = it }

    /** Saves the decision on job [id]; returns the decision's id (for [undo]). */
    suspend fun decide(id: Long, swipe: Swipe): Long {
        val wire =
            when (swipe) {
                Swipe.LIKE -> "like"
                Swipe.PASS -> "pass"
            }
        return api.decide(DecisionInDto(id, wire)).decisionId
    }

    /** Undoes decision [decisionId]; a 409 `HttpException` when it isn't the latest one. */
    suspend fun undo(decisionId: Long) = api.undo(decisionId)

    /** The jobs marked Interested, newest first. */
    suspend fun saved(): List<SavedJob> =
        api.saved().jobs.map { it.toSavedJob() }.also { lastSaved = it }

    /**
     * Marks saved decision [decisionId] applied; returns the text to show ("Applied 26 Oct").
     * A 404 or 409 `HttpException` when it is no longer saved.
     */
    suspend fun markApplied(decisionId: Long): String = api.applied(decisionId).applied

    /** Everything Apply needs for saved decision [decisionId]; a 404 `HttpException` when gone. */
    suspend fun applyKit(decisionId: Long): ApplyKit = api.applyKit(decisionId).toApplyKit()

    /** Picks decision [decisionId]'s [route] by hand (`null`: the app picks); the kit after. */
    suspend fun setRoute(decisionId: Long, route: ApplyRoute?): ApplyKit =
        api.route(decisionId, RouteInDto(route?.wire)).toApplyKit()

    /** Asks for a tailored CV for saved decision [decisionId] ("Make CV", "Try again"). */
    suspend fun makeCv(decisionId: Long) = api.makeCv(decisionId)

    /**
     * Adds a job by hand from the pasted [text] and its [link] (none when blank); returns
     * the new decision's id. A 422 `HttpException` (its `detail` in plain words) when the
     * server refuses the paste.
     */
    suspend fun addJob(text: String, link: String?): Long =
        api.add(AddedInDto(text, link?.takeIf { it.isNotBlank() })).decisionId

    /** Has the worker read added job [decisionId] again ("Try again"). */
    suspend fun readAgain(decisionId: Long) = api.readAgain(decisionId)

    /** Sets added job [decisionId]'s [title] and [company] (none when blank). */
    suspend fun setHeading(decisionId: Long, title: String, company: String?) =
        api.heading(decisionId, HeadingInDto(title, company?.takeIf { it.isNotBlank() }))

    /**
     * Removes saved job [decisionId] (found or added) from Saved; a 409 `HttpException`
     * when it was applied to.
     */
    suspend fun removeSaved(decisionId: Long) = api.removeSaved(decisionId)

    /** The latest run (`null` before the first) and when the next one starts. */
    suspend fun status(): Status = api.status().toStatus()

    /** The filter form, its state and how many jobs it hides now. */
    suspend fun filters(): Filters = api.filters().toFilters().also { lastFilters = it }

    /** Saves the whole [form]; returns the filters as the server has them now. */
    suspend fun saveForm(form: FilterForm): Filters =
        api.saveForm(form.toDto()).toFilters().also { lastFilters = it }

    /** "Looks right": the form filled in from the CV is checked; returns the filters now. */
    suspend fun confirmFilters(): Filters =
        api.confirmFilters(JsonObject(emptyMap())).toFilters().also { lastFilters = it }
}

/** The network row as the app's own [Job]: the one place the two shapes meet. */
fun FeedRowDto.toJob(): Job = Job(
    id = postingId,
    title = title,
    meta = meta,
    score = score,
    salary = salary,
    company = company,
    posted = posted,
    facts = facts.map { it.toFact() },
    tasks = tasks,
    requirements = requirements.map { it.toRequirement() },
    salaryLines = salaryLines,
    distanceKm = distanceKm,
    distanceBand = DistanceBand.fromApi(distanceBand)
)

/** A saved row as the app's own [SavedJob]; a stage the app doesn't know is [Stage.CLOSED]. */
fun SavedRowDto.toSavedJob(): SavedJob = SavedJob(
    decisionId = decisionId,
    postingId = postingId,
    title = title,
    meta = meta,
    score = score,
    stage = when (stage) {
        "open" -> Stage.OPEN
        "applied" -> Stage.APPLIED
        else -> Stage.CLOSED // no Mark applied button for a stage it doesn't know
    },
    applied = applied,
    url = url,
    cv = cv.toCvState(),
    appliedBy = appliedBy,
    company = company,
    added = added,
    reading = when (reading) {
        "queued", "working" -> Reading.READING
        "failed" -> Reading.FAILED
        else -> null
    },
    route = ApplyRoute.of(route),
    search = search
)

/** The kit as the app's own [ApplyKit]; a route the app doesn't know is [ApplyRoute.FORM]. */
fun ApplyKitDto.toApplyKit(): ApplyKit = ApplyKit(
    decisionId = decisionId,
    route = ApplyRoute.of(route),
    chosen = chosen,
    url = url,
    email = email?.takeIf { it.isNotBlank() },
    subject = subject,
    body = body,
    tailoredId = tailoredId,
    pdfName = pdfName,
    fields = fields.map {
        KitField(it.key, it.label, it.value, it.note, it.headline, it.reference)
    }
)

/**
 * The apply details as the app's own [ApplyDetails]: an unknown mode is the default one,
 * weeks out of 0..[MAX_NOTICE_WEEKS] are [DEFAULT_NOTICE_WEEKS], and a day that isn't
 * `YYYY-MM-DD` is none.
 */
fun SettingsDto.toApplyDetails(): ApplyDetails = ApplyDetails(
    salary = applySalary,
    start = applyStart,
    signOff = applySignOff,
    salaryMode = SalaryMode.of(applySalaryMode),
    startMode = StartMode.of(applyStartMode),
    startWeeks = applyStartWeeks.takeIf { it in 0..MAX_NOTICE_WEEKS } ?: DEFAULT_NOTICE_WEEKS,
    startDate = applyStartDate?.let {
        try {
            LocalDate.parse(it)
        } catch (_: DateTimeParseException) {
            null
        }
    }
)

/** [details] as the body of `POST /api/settings` (every apply field). */
fun ApplyDetails.toInDto(): ApplyDetailsInDto = ApplyDetailsInDto(
    salary = salary,
    start = start,
    signOff = signOff,
    salaryMode = salaryMode.wire,
    startMode = startMode.wire,
    startWeeks = startWeeks,
    startDate = startDate?.toString()
)

/** A saved job's CV as the app's own [CvState]; a stage the app doesn't know is [CvStage.NONE]. */
fun SavedCvDto.toCvState(): CvState = CvState(
    stage = when (stage) {
        "queued", "working" -> CvStage.MAKING
        "draft" -> CvStage.READY
        "rendering" -> CvStage.RENDERING
        "approved" -> CvStage.APPROVED
        "failed", "refused" -> CvStage.FAILED
        "sent" -> CvStage.SENT
        else -> CvStage.NONE
    },
    text = text,
    tailoredId = tailoredId,
    pdfName = pdfName,
    pdfSize = pdfSize,
    approvedAt = approvedAt
)

/** The network detail as the app's own [JobDetail]. */
fun JobDetailDto.toJobDetail(): JobDetail = JobDetail(
    id = postingId,
    title = title,
    company = company,
    score = score,
    scoreLabel = scoreLabel,
    facts = facts.map { it.toFact() },
    salary = salary,
    keyTasks = keyTasks,
    requirements = requirements.map { it.toRequirement() },
    reasons = reasons.map { it.toReason() },
    url = url,
    site = site,
    applied = applied?.let { AppliedDetail(it.applied, it.company, it.job, it.tailoredId) }
)

fun FactDto.toFact(): Fact = Fact(text, warn, icon)

fun RequirementDto.toRequirement(): Requirement = Requirement(label, text)

/** A reason line; a sign the app doesn't know (a newer server) shows as [ScoreSign.ZERO]. */
fun ReasonDto.toReason(): Reason = Reason(
    text = text,
    weight = weight,
    sign = when (sign) {
        "up" -> ScoreSign.UP
        "down" -> ScoreSign.DOWN
        else -> ScoreSign.ZERO
    }
)

/**
 * The status as the app's own [Status]. A level the app doesn't know (a newer server) is
 * [RunLevel.FAILED]: a problem shown is better than a failed run looking like a quiet day.
 */
fun StatusDto.toStatus(): Status = Status(
    run = run?.let {
        RunStatus(
            level = when (it.level) {
                "ok" -> RunLevel.OK
                "going" -> RunLevel.GOING
                "stuck" -> RunLevel.STUCK
                "warning" -> RunLevel.WARNING
                else -> RunLevel.FAILED
            },
            time = it.time,
            new = it.new,
            problems = it.problems,
            started = it.started?.let(::localStart)
        )
    },
    nextRun = NextRun(nextRun.today, nextRun.time)
)

/** The server's ISO start ("2026-11-13T07:00:12+01:00") in the phone's zone; unreadable: null. */
private fun localStart(iso: String): LocalDateTime? = try {
    OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()
} catch (_: DateTimeParseException) {
    null
}

/** The filters as the app's own [Filters]. */
fun FiltersDto.toFilters(): Filters = Filters(
    hiddenNow = hiddenNow,
    state = FilterState.of(state),
    form = form.toForm(),
    draftNote = draftNote,
    languageLabels = languageLabels
)

fun FormDto.toForm(): FilterForm = FilterForm(
    places = places,
    remoteOk = remoteOk,
    level = Level.of(level),
    maxYears = maxYears,
    languages = languages,
    hideTitles = hideTitles,
    hideStudents = hideStudents,
    studentWords = studentWords
)

/** The form as the server takes it (`FormIn`). */
fun FilterForm.toDto(): FormDto = FormDto(
    places = places,
    remoteOk = remoteOk,
    level = level?.wire,
    maxYears = maxYears,
    languages = languages,
    hideTitles = hideTitles,
    hideStudents = hideStudents,
    studentWords = studentWords
)
