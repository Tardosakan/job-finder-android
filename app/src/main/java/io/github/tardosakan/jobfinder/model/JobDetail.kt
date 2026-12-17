package io.github.tardosakan.jobfinder.model

import io.github.tardosakan.jobfinder.ui.feed.ScoreSign

/**
 * One job in full, as the web app's detail view shows it. The texts come from the server.
 *
 * @property id the posting's id in the server's database.
 * @property company `null` when the ad names none.
 * @property score the ranking score; signed for display with `signed()`.
 * @property scoreLabel "Match score, posted 2 days ago".
 * @property facts place, work mode, hours.
 * @property salary the salary's lines: the figure, then what it is ("Gross per month"); one
 *   line ("Salary not posted") when the ad names none.
 * @property keyTasks empty until the server's AI has read the ad.
 * @property reasons the "Why this score" lines; they add up to [score].
 * @property applied only for a job applied to.
 * @property url the ad on its site; [site] is that site's name ("profession.hu").
 */
data class JobDetail(
    val id: Long,
    val title: String,
    val company: String?,
    val score: Int,
    val scoreLabel: String,
    val facts: List<Fact>,
    val salary: List<String>,
    val keyTasks: List<String>,
    val requirements: List<Requirement>,
    val reasons: List<Reason>,
    val url: String,
    val site: String,
    val applied: AppliedDetail? = null
)

/**
 * What an applied job's detail adds, for when the company calls.
 *
 * @property applied "Applied 21 Oct".
 * @property company what the company does, from the ad (or that the ad doesn't say);
 *   `null` until the server wrote it, as [job] is.
 * @property job what the job is, in a sentence or two.
 * @property tailoredId the CV that was sent, `null` when none was made.
 */
data class AppliedDetail(
    val applied: String,
    val company: String?,
    val job: String?,
    val tailoredId: Long?
)

/**
 * A fact about the job; [warn] marks the one to check before saying yes (remote, from where?).
 * [icon] is the server's Material Symbols name ("location_on"); "" or one the app doesn't
 * know shows no icon.
 */
data class Fact(val text: String, val warn: Boolean, val icon: String = "")

/** A requirement: [label] ("Experience") and what the ad asks. */
data class Requirement(val label: String, val text: String)

/** One "Why this score" line: [weight] is "+3", "−2" or "Hides"; [sign] picks its colour. */
data class Reason(val text: String, val weight: String, val sign: ScoreSign)
