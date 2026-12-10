package com.linkstreamz.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SegmentPlannerTest {

    @Test
    fun smallFileUsesSingleSegment() {
        val plan = SegmentPlanner.plan(totalBytes = 1_000L, requestedConnections = 8)
        assertEquals(1, plan.size)
        assertEquals(0L, plan.first().start)
        assertEquals(999L, plan.first().end)
        assertEquals("bytes=0-999", SegmentPlanner.rangeHeader(plan.first()))
    }

    @Test
    fun largeFileSplitsIntoSegmentsAndCoversEveryByte() {
        val total = 100L * 1024 * 1024
        val plan = SegmentPlanner.plan(totalBytes = total, requestedConnections = 8)
        assertEquals(8, plan.size)
        assertEquals(0L, plan.first().start)
        assertEquals(total - 1, plan.last().end)
        plan.zipWithNext().forEach { (a, b) ->
            assertEquals(a.end + 1, b.start)
        }
        assertEquals(total, plan.sumOf { it.length })
    }

    @Test
    fun connectionsAreClampedToSafeRange() {
        val total = 500L * 1024 * 1024
        assertEquals(4, SegmentPlanner.plan(total, requestedConnections = 1).size)
        assertEquals(8, SegmentPlanner.plan(total, requestedConnections = 99).size)
    }

    @Test
    fun progressAndCompletionTrackSegments() {
        val plan = SegmentPlanner.plan(totalBytes = 10L * 1024 * 1024, requestedConnections = 4)
        assertEquals(0L, SegmentPlanner.totalDownloaded(plan))
        assertEquals(0f, SegmentPlanner.progress(plan, 10L * 1024 * 1024))
        plan.forEachIndexed { index, segment ->
            segment.downloaded = if (index == 0) segment.length else 0L
        }
        val first = plan.first()
        assertEquals(first.length, SegmentPlanner.totalDownloaded(plan))
        assertTrue(plan.first().isComplete)
        assertFalse(plan.last().isComplete)
        assertEquals(first.end + 1, first.nextByte)
        assertEquals(
            (first.length.toFloat() / (10L * 1024 * 1024)).coerceIn(0f, 1f),
            SegmentPlanner.progress(plan, 10L * 1024 * 1024),
            0.0001f,
        )
    }

    @Test
    fun resumeKeepsProgressWhenThePlanChanges() {
        val total = 100L * 1024 * 1024
        // Saved with 8 connections, resumed after the tunables changed to 4.
        val saved = SegmentPlanner.plan(totalBytes = total, requestedConnections = 8)
        saved.forEach { it.downloaded = it.length / 2 }
        // Segments write at their own offsets, so the file already spans `total`.
        val resumed = SegmentPlanner.resumeFrom(saved, totalBytes = total, fileBytes = total)

        assertTrue("a different but valid partition must still resume", resumed != null)
        assertEquals(saved.size, resumed!!.size)
        assertEquals(saved.sumOf { it.length / 2 }, SegmentPlanner.totalDownloaded(resumed))
    }

    @Test
    fun resumeRejectsPartitionsThatDoNotCoverTheFile() {
        val total = 10L * 1024 * 1024
        val plan = SegmentPlanner.plan(totalBytes = total, requestedConnections = 4)

        // Missing the tail: resuming would leave the end of the video empty.
        assertTrue(SegmentPlanner.resumeFrom(plan.dropLast(1), total, total) == null)
        // Overlaps / gaps between segments.
        val gapped = plan.map { it.copy() }.toMutableList()
        gapped[1] = gapped[1].copy(start = gapped[1].start + 1)
        assertTrue(SegmentPlanner.resumeFrom(gapped, total, total) == null)
        // Nothing stored at all.
        assertTrue(SegmentPlanner.resumeFrom(emptyList(), total, total) == null)
    }

    @Test
    fun resumeClampsRecordedProgressToWhatIsActuallyOnDisk() {
        val total = 100L * 1024 * 1024
        val saved = SegmentPlanner.plan(totalBytes = total, requestedConnections = 4)
        saved.forEach { it.downloaded = it.length }

        // The file was truncated to 1/4 of its size: only the first segment's
        // bytes can still be trusted.
        val resumed = SegmentPlanner.resumeFrom(saved, totalBytes = total, fileBytes = total / 4)
        assertTrue(resumed != null)
        assertEquals(total / 4, SegmentPlanner.totalDownloaded(resumed!!))
        assertTrue(resumed.first().isComplete)
        assertTrue(resumed.drop(1).none { it.isComplete })
    }

    @Test
    fun resumeRestartsWhenProgressIsRecordedButTheFileIsGone() {
        val total = 50L * 1024 * 1024
        val saved = SegmentPlanner.plan(totalBytes = total, requestedConnections = 4)
        saved.forEach { it.downloaded = it.length / 2 }
        assertTrue(SegmentPlanner.resumeFrom(saved, totalBytes = total, fileBytes = 0L) == null)
    }

    @Test
    fun contiguousPrefixStopsAtTheFirstGap() {
        val total = 100L
        val segments = listOf(
            DownloadSegment(0, 0, 24),
            DownloadSegment(1, 25, 49),
            DownloadSegment(2, 50, 74),
            DownloadSegment(3, 75, 99),
        )
        // Nothing done yet.
        assertEquals(0L, SegmentPlanner.contiguousPrefix(segments))

        // First two segments finished: a sequential write can start at 50.
        segments[0].downloaded = segments[0].length
        segments[1].downloaded = segments[1].length
        assertEquals(50L, SegmentPlanner.contiguousPrefix(segments))

        // A later segment finishing must not advance the prefix past the hole.
        segments[3].downloaded = segments[3].length
        assertEquals(50L, SegmentPlanner.contiguousPrefix(segments))

        // A partially written segment also stops the prefix at its start.
        segments[2].downloaded = 10L
        assertEquals(50L, SegmentPlanner.contiguousPrefix(segments))

        // Filling every segment covers the whole file.
        segments.forEach { it.downloaded = it.length }
        assertEquals(total, SegmentPlanner.contiguousPrefix(segments))
    }

    @Test
    fun isCompletePartitionAcceptsAnyGaplessCoverage() {
        val total = 7L
        val odd = listOf(
            DownloadSegment(0, 0, 2),
            DownloadSegment(1, 3, 3),
            DownloadSegment(2, 4, 6),
        )
        assertTrue(SegmentPlanner.isCompletePartition(odd, total))
        assertFalse(SegmentPlanner.isCompletePartition(odd.dropLast(1), total))
        assertFalse(SegmentPlanner.isCompletePartition(emptyList(), total))
        assertFalse(SegmentPlanner.isCompletePartition(odd, 0L))
    }
}
