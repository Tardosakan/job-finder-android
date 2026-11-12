package io.github.tardosakan.jobfinder.data

import io.github.tardosakan.jobfinder.data.network.DecisionInDto
import io.github.tardosakan.jobfinder.data.network.FactDto
import io.github.tardosakan.jobfinder.data.network.FamiliesInDto
import io.github.tardosakan.jobfinder.data.network.FeedApi
import io.github.tardosakan.jobfinder.data.network.FeedRowDto
import io.github.tardosakan.jobfinder.data.network.FilterLineDto
import io.github.tardosakan.jobfinder.data.network.FiltersDto
import io.github.tardosakan.jobfinder.data.network.JobDetailDto
import io.github.tardosakan.jobfinder.data.network.ReasonDto
import io.github.tardosakan.jobfinder.data.network.RequirementDto
import io.github.tardosakan.jobfinder.data.network.SavedCvDto
import io.github.tardosakan.jobfinder.data.network.SavedRowDto
import io.github.tardosakan.jobfinder.data.network.StatusDto
import io.github.tardosakan.jobfinder.model.CvStage
import io.github.tardosakan.jobfinder.model.DistanceBand
import io.github.tardosakan.jobfinder.model.CvState
import io.github.tardosakan.jobfinder.model.Fact
import io.github.tardosakan.jobfinder.model.Feed
import io.github.tardosakan.jobfinder.model.FilterLine
import io.github.tardosakan.jobfinder.model.Filters
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.model.JobDetail
import io.github.tardosakan.jobfinder.model.NextRun
import io.github.tardosakan.jobfinder.model.Reason
import io.github.tardosakan.jobfinder.model.Requirement
import io.github.tardosakan.jobfinder.model.RunLevel
import io.github.tardosakan.jobfinder.model.RunStatus
import io.github.tardosakan.jobfinder.model.SavedJob
import io.github.tardosakan.jobfinder.model.Stage
import io.github.tardosakan.jobfinder.model.Status
import io.github.tardosakan.jobfinder.model.Swipe
import io.github.tardosakan.jobfinder.ui.feed.ScoreSign
import java.util.concurrent.ConcurrentHashMap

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

    /** Asks for a tailored CV for saved decision [decisionId] ("Make CV", "Try again"). */
    suspend fun makeCv(decisionId: Long) = api.makeCv(decisionId)

    /** The latest run (`null` before the first) and when the next one starts. */
    suspend fun status(): Status = api.status().toStatus()

    /** Every rule and what it does. */
    suspend fun filters(): Filters = api.filters().toFilters().also { lastFilters = it }

    /** Saves the job types [families] (the whole list); returns the rules as they are now. */
    suspend fun saveFamilies(families: List<String>): Filters =
        api.saveFamilies(FamiliesInDto(families)).toFilters().also { lastFilters = it }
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
    cv = cv.toCvState()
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
    pdfName = pdfName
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
    site = site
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
            problems = it.problems
        )
    },
    nextRun = NextRun(nextRun.today, nextRun.time)
)

/** The rules as the app's own [Filters]. */
fun FiltersDto.toFilters(): Filters = Filters(
    hiddenNow = hiddenNow,
    families = families,
    jobTypes = jobTypes.map { it.toFilterLine() },
    rules = rules.map { it.toFilterLine() },
    off = off.map { it.toFilterLine() }
)

fun FilterLineDto.toFilterLine(): FilterLine = FilterLine(label, effect, hides)
