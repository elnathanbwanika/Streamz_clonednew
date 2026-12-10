package com.linkstreamz.app

enum class MainSection(val label: String) {
    HOME("Home"),
    SPORTS("Sports"),
    MOVIES("Movies"),
    CHANNELS("Channels"),
}

enum class SportsTab(val label: String) {
    LIVE("Live"),
    UPCOMING("Upcoming"),
    FINISHED("Finished"),
    HIGHLIGHTS("Highlights"),
}

object AppRoutes {
    const val MAIN = "main"
    const val DOWNLOADS = "downloads"
    const val PLAYER = "player"
    const val SETTINGS = "settings"
    const val POINTS = "points"

    /** Full-list destination shared by every Home/Movies "View all". */
    const val VIEW_ALL = "view_all"

    /** Route pattern registered with the NavHost. */
    const val VIEW_ALL_PATTERN = "$VIEW_ALL/{rail}"

    /** Concrete route for one rail, e.g. `view_all/newly_added`. */
    fun viewAll(rail: ViewAllRail): String = "$VIEW_ALL/${rail.id}"

    fun notificationSection(target: String?): MainSection? = when (target) {
        "home" -> MainSection.HOME
        "movies" -> MainSection.MOVIES
        "events" -> MainSection.SPORTS
        "channels" -> MainSection.CHANNELS
        else -> null
    }
}
