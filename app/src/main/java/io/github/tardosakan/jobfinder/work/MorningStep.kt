package io.github.tardosakan.jobfinder.work

/** What the morning look does now. */
enum class MorningStep {
    /** Post "New jobs are in" and remember the day. */
    POST,

    /** Remember the day, post nothing: the app is open, the new jobs are in front of you. */
    QUIET,

    /** Do nothing; the day stays open, so a later look today can still speak. */
    NOTHING
}

/**
 * The morning look's step, once [shouldAnnounce] gave [announce]:
 *
 * | announce | inFront | allowed | step    |
 * |----------|---------|---------|---------|
 * | false    | any     | any     | NOTHING |
 * | true     | true    | any     | QUIET   |
 * | true     | false   | false   | NOTHING |
 * | true     | false   | true    | POST    |
 *
 * - [inFront]: the app is on the screen now.
 * - [allowed]: notifications may be posted (Android's permission). Without it the day is
 *   not used up: once you allow them, the notification can still come today.
 */
fun morningStep(announce: Boolean, inFront: Boolean, allowed: Boolean): MorningStep = when {
    !announce -> MorningStep.NOTHING
    inFront -> MorningStep.QUIET
    !allowed -> MorningStep.NOTHING
    else -> MorningStep.POST
}
