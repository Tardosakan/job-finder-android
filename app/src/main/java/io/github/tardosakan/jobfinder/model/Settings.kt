package io.github.tardosakan.jobfinder.model

/** Me's Dark | Light choice. */
enum class ThemeChoice { DARK, LIGHT }

/**
 * The choices the app keeps after it closes. The Feed's Cards | List is not one: the app
 * always opens on Cards (the author's choice, 2026-10-27).
 *
 * @property theme `null`: not chosen yet, the app follows the phone's dark setting.
 * @property morning Me's Morning notification switch: on until switched off.
 * @property applied Me's Applied notification switch: on until switched off.
 */
data class Settings(
    val theme: ThemeChoice? = null,
    val morning: Boolean = true,
    val applied: Boolean = true
)
