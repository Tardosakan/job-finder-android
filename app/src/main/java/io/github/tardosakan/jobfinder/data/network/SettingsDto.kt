package io.github.tardosakan.jobfinder.data.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET` and `POST /api/settings`'s answer (job-finder: `web/app.py`, `SettingsOut`). */
@Serializable
data class SettingsDto(
    @SerialName("cv_after_like") val cvAfterLike: Boolean,
    @SerialName("pay_period") val payPeriod: String,
    // "hu" or "en": the account's language (schema 20); null from an older server.
    val language: String? = null,
    // The apply details (Settings → Apply details); "" when not filled or from an older server.
    @SerialName("apply_salary") val applySalary: String = "",
    @SerialName("apply_start") val applyStart: String = "",
    @SerialName("apply_sign_off") val applySignOff: String = ""
)

/** The language to save: `"hu"` or `"en"` (only this field). */
@Serializable
data class LanguageInDto(val language: String)

/** Whether a like (Interested) starts a CV at once (only this field). */
@Serializable
data class CvAfterLikeInDto(@SerialName("cv_after_like") val cvAfterLike: Boolean)

/** The pay choice to save: `"hour"`, `"week"`, `"month"` or `"year"` (only this field). */
@Serializable
data class PayInDto(@SerialName("pay_period") val payPeriod: String)
