package io.github.tardosakan.jobfinder.ui.feed

import androidx.annotation.StringRes
import io.github.tardosakan.jobfinder.R

/**
 * List's sorts, the server's (`GET /api/feed?sort=`): [api] is the name it takes. The Cards
 * always use [SCORE], the server's own order.
 */
enum class FeedSort(val api: String, @StringRes val label: Int) {
    SCORE("score", R.string.feed_sort_score),
    SALARY("salary", R.string.feed_sort_salary),
    NEWEST("newest", R.string.feed_sort_newest),
    EXPERIENCE("experience", R.string.feed_sort_experience),
    DISTANCE("distance", R.string.feed_sort_distance)
}
