package com.linkstreamz.app

// ─────────────────────────────────────────────────────────────────────────────
// "View all" rails.
//
// One model shared by every Home "View all" and by the Movies screen, so all of
// them open the full list of THEIR OWN category through a single navigation
// route (AppRoutes.VIEW_ALL) instead of dumping the user on the general Movies
// landing page. Pure (no Compose / Android) so it is unit-testable.
// ─────────────────────────────────────────────────────────────────────────────

/** A Home/Movies rail that can be opened as a full list. */
enum class ViewAllRail(val id: String, val title: String) {
    NEWLY_ADDED("newly_added", "Newly Added"),
    TRENDING("trending", "Trending"),
    LIMITED_TIME("limited_time", "Limited Time"),
    TRENDING_MOVIES("trending_movies", "Trending Movies"),
    TRENDING_SERIES("trending_series", "Trending Series");

    companion object {
        fun fromId(id: String?): ViewAllRail? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Resolves the items a rail shows from the full catalogue.
 *
 * The ordering mirrors the rail it was opened from (Home's "Newly Added" is the
 * last 10 translated movies, newest first; "Trending" is the first 10; "Limited
 * Time" is the active time-limited window, newest window first). Because the
 * route is shared, the list is the full catalogue rather than a screen's
 * filter-scoped subset — which is what "share one route" means.
 */
object ViewAllContent {
    fun resolve(
        rail: ViewAllRail,
        movies: List<Movie>,
        series: List<Series>,
        nowMs: Long = ServerClock.now(),
    ): List<Any> {
        val visible = movies.visibleCatalogue(nowMs)
        val homeMovies = visible.filter { it.translated }.ifEmpty { visible }
        return when (rail) {
            ViewAllRail.NEWLY_ADDED -> homeMovies.takeLast(10).reversed()
            ViewAllRail.TRENDING -> homeMovies.take(10)
            ViewAllRail.LIMITED_TIME -> TimeLimitedBannerSelector.newest(visible, nowMs)
            ViewAllRail.TRENDING_MOVIES -> visible.take(10)
            ViewAllRail.TRENDING_SERIES -> series.take(10)
        }
    }
}
