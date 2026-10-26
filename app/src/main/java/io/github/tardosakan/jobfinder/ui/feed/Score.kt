package io.github.tardosakan.jobfinder.ui.feed

/** Which way a score points; it picks the score's colour. */
enum class ScoreSign { UP, ZERO, DOWN }

/** [ScoreSign.UP] above 0, [ScoreSign.ZERO] at 0, [ScoreSign.DOWN] below 0. */
fun signOf(score: Int): ScoreSign = when {
    score > 0 -> ScoreSign.UP
    score == 0 -> ScoreSign.ZERO
    else -> ScoreSign.DOWN
}

/**
 * The score as the app shows it: always signed, with a real minus (U+2212) rather than a
 * hyphen, as the web app does. 7 → "+7", 0 → "0", −4 → "−4".
 */
fun signed(score: Int): String = when (signOf(score)) {
    ScoreSign.UP -> "+$score"
    ScoreSign.ZERO -> "0"
    ScoreSign.DOWN -> "$score".replace('-', '\u2212')
}
