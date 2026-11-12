package io.github.tardosakan.jobfinder.model

/**
 * The colour of a List row's km circle, as the server sorts it (`display.distance_band`):
 * [NEAR] under 20 km, [MID] up to 60 km, [FAR] beyond; [REMOTE] shows a house instead.
 */
enum class DistanceBand {
    NEAR,
    MID,
    FAR,
    REMOTE;

    companion object {
        /** The server's name ("near"…), or `null` for none or one this app doesn't know. */
        fun fromApi(name: String?): DistanceBand? = entries.firstOrNull {
            it.name.lowercase() ==
                name
        }
    }
}
