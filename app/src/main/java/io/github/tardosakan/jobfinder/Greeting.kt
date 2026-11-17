package io.github.tardosakan.jobfinder

/**
 * The greeting for the start screen, by the time of day.
 *
 * Morning is 5–11, afternoon 12–17, evening 18–4 (through the night).
 * The name is trimmed; a missing or blank name is left out.
 *
 * @param name the user's name, or null if not known.
 * @param hour the hour of the day, 0–23.
 * @return e.g. "Good morning, Anna", or "Good morning" without a name.
 * @throws IllegalArgumentException if [hour] is outside 0–23.
 */
fun greeting(name: String?, hour: Int): String {
    val part = dayPart(hour).name.lowercase()
    val cleanName = name?.trim()

    return if (cleanName.isNullOrEmpty()) "Good $part" else "Good $part, $cleanName"
}

/** The three parts of the day the greeting knows. */
enum class DayPart { MORNING, AFTERNOON, EVENING }

/**
 * The part of the day for [hour]: morning 5–11, afternoon 12–17, evening 18–4.
 *
 * @throws IllegalArgumentException if [hour] is outside 0–23.
 */
fun dayPart(hour: Int): DayPart {
    require(hour in 0..23)
    return when (hour) {
        in 5..11 -> DayPart.MORNING
        in 12..17 -> DayPart.AFTERNOON
        else -> DayPart.EVENING
    }
}
