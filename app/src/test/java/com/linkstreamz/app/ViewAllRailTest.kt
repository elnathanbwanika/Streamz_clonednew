package com.linkstreamz.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the shared "View all" rail model and the shared channel tile metrics.
 *
 * Both are pure (no Compose / Android), so they guard the behaviour that used to
 * live inline in the Home and Movies screens: every "View all" must open the
 * full list of its OWN category through one route, and every channel surface
 * must use the one 4-column tile.
 */
class ViewAllRailTest {

    private fun movie(id: String, translated: Boolean = true, timeLimited: TimeLimited? = null) = Movie(
        id = id,
        title = "Movie $id",
        genre = "Action",
        year = 2025,
        vj = null,
        translated = translated,
        thumbUrl = "thumb/$id.jpg",
        videoUrl = "video/$id.mp4",
        duration = "1h 30m",
        timeLimited = timeLimited,
    )

    private fun series(id: String) = Series(
        id = id,
        title = "Series $id",
        genre = "Drama",
        year = 2025,
        vj = null,
        translated = true,
        thumbUrl = "thumb/$id.jpg",
        seasons = emptyList(),
    )

    @Test
    fun `every rail id round-trips and produces its own route`() {
        for (rail in ViewAllRail.entries) {
            assertEquals(rail, ViewAllRail.fromId(rail.id))
            assertEquals("view_all/${rail.id}", AppRoutes.viewAll(rail))
        }
        assertNull(ViewAllRail.fromId("nope"))
        assertNull(ViewAllRail.fromId(null))
    }

    @Test
    fun `newly added is the last ten translated movies, newest first`() {
        val movies = (1..12).map { movie("m$it", translated = true) }
        val result = ViewAllContent.resolve(ViewAllRail.NEWLY_ADDED, movies, emptyList(), nowMs = 0L)
        // takeLast(10) keeps ids m3..m12, reversed puts m12 first.
        assertEquals(10, result.size)
        assertEquals("m12", (result.first() as Movie).id)
        assertEquals("m3", (result.last() as Movie).id)
    }

    @Test
    fun `trending is the first ten movies of the catalogue`() {
        val movies = (1..12).map { movie("m$it") }
        val result = ViewAllContent.resolve(ViewAllRail.TRENDING, movies, emptyList(), nowMs = 0L)
        assertEquals(10, result.size)
        assertEquals("m1", (result.first() as Movie).id)
    }

    @Test
    fun `limited time drops ended windows but keeps live ones`() {
        val now = 10_000_000L
        val live = movie("live", timeLimited = TimeLimited(startAtMs = now - 1_000, durationHours = 5, allowDownload = false))
        val upcoming = movie("upcoming", timeLimited = TimeLimited(startAtMs = now + 60_000, durationHours = 5, allowDownload = false))
        val ended = movie("old", timeLimited = TimeLimited(startAtMs = now - 10L * 3_600_000L, durationHours = 1, allowDownload = false))
        val plain = movie("plain", timeLimited = null)

        val result = ViewAllContent.resolve(
            ViewAllRail.LIMITED_TIME,
            listOf(plain, ended, live, upcoming),
            emptyList(),
            nowMs = now,
        )
        val ids = result.filterIsInstance<Movie>().map { it.id }
        assertTrue("live window must be listed", ids.contains("live"))
        assertTrue("upcoming window must be listed", ids.contains("upcoming"))
        assertTrue("ended window must be dropped", !ids.contains("old"))
        assertTrue("plain movie must never appear", !ids.contains("plain"))
    }

    @Test
    fun `trending series only lists series`() {
        val result = ViewAllContent.resolve(
            ViewAllRail.TRENDING_SERIES,
            emptyList(),
            (1..12).map { series("s$it") },
            nowMs = 0L,
        )
        assertEquals(10, result.size)
        assertTrue(result.all { it is Series })
        assertEquals("s1", (result.first() as Series).id)
    }

    @Test
    fun `channel grid fits four columns at 360 and 411 dp`() {
        // Content padding is 16dp per side, so the tile width is screen - 32.
        assertEquals(4, ChannelTileSpec.fittedColumns(360f - 32f))
        assertEquals(4, ChannelTileSpec.fittedColumns(411f - 32f))
        // Wider screens grow past four columns.
        assertTrue(ChannelTileSpec.fittedColumns(600f - 32f) >= 5)
    }

    @Test
    fun `channel name autosizes down to eleven sp then ellipsizes`() {
        // Short name fits at the 12sp maximum.
        assertEquals(12, fittedChannelNameSize("BBC", availableWidthDp = 70f))
        // Longer name drops to 11sp.
        assertEquals(11, fittedChannelNameSize("National Geographic", availableWidthDp = 70f))
        // Even 11sp cannot fit a very long name; it stays at the minimum and the
        // Text ellipsizes (the helper never grows the tile).
        assertEquals(11, fittedChannelNameSize("Supercalifragilistic Channel", availableWidthDp = 70f))
    }
}
