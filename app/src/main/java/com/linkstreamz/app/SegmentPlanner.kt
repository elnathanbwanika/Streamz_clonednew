package com.linkstreamz.app

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

data class DownloadSegment(
    val index: Int,
    val start: Long,
    val end: Long,
    var downloaded: Long = 0L,
) {
    val length: Long get() = end - start + 1L
    val remaining: Long get() = max(0L, length - downloaded)
    val nextByte: Long get() = start + downloaded
    val isComplete: Boolean get() = remaining == 0L
}

object SegmentPlanner {
    const val MIN_SEGMENT_BYTES = 256L * 1024L

    fun adaptiveConnections(totalBytes: Long): Int = when {
        totalBytes <= 0L -> 1
        totalBytes < 8L * 1024 * 1024 -> 4
        totalBytes < 64L * 1024 * 1024 -> 6
        else -> 8
    }

    fun plan(
        totalBytes: Long,
        requestedConnections: Int = adaptiveConnections(totalBytes),
        minSegmentBytes: Long = MIN_SEGMENT_BYTES,
    ): List<DownloadSegment> {
        if (totalBytes <= 0L) return emptyList()
        val maxBySize = max(1, ceil(totalBytes.toDouble() / max(1L, minSegmentBytes)).toInt())
        val count = requestedConnections.coerceIn(4, 8).coerceAtMost(maxBySize)
        val base = totalBytes / count
        val remainder = totalBytes % count
        var cursor = 0L
        return (0 until count).map { i ->
            val length = base + if (i < remainder) 1 else 0
            val segment = DownloadSegment(i, cursor, cursor + length - 1)
            cursor += length
            segment
        }
    }

    fun totalDownloaded(segments: List<DownloadSegment>): Long =
        segments.sumOf { min(it.downloaded, it.length) }

    fun progress(segments: List<DownloadSegment>, totalBytes: Long): Float =
        if (totalBytes > 0L) (totalDownloaded(segments).toFloat() / totalBytes).coerceIn(0f, 1f) else 0f

    fun mergeCompleted(existing: List<DownloadSegment>, fresh: List<DownloadSegment>): List<DownloadSegment> {
        if (existing.size != fresh.size || existing.any { it.start != fresh[it.index].start || it.end != fresh[it.index].end }) {
            return fresh
        }
        return fresh.map { seg ->
            val done = existing.getOrNull(seg.index)?.downloaded ?: 0L
            seg.copy(downloaded = done.coerceIn(0L, seg.length))
        }
    }

    /**
     * True when [segments] is a gapless partition of `[0, totalBytes)`.
     *
     * Resuming must NOT depend on the boundaries matching a freshly computed
     * [plan]. The connection count and minimum segment size are tunables, so an
     * app update (or any change to [adaptiveConnections]) legitimately produces
     * a different — but equally valid — partition. Demanding an exact match
     * discarded every completed byte and restarted the download from zero.
     */
    fun isCompletePartition(segments: List<DownloadSegment>, totalBytes: Long): Boolean {
        if (totalBytes <= 0L || segments.isEmpty()) return false
        var expectedStart = 0L
        segments.sortedBy { it.index }.forEachIndexed { position, seg ->
            if (seg.index != position) return false
            if (seg.start != expectedStart) return false
            if (seg.end < seg.start) return false
            expectedStart = seg.end + 1L
        }
        return expectedStart == totalBytes
    }

    /**
     * Segments to resume from, or `null` when the stored state cannot be trusted
     * and the file must start over.
     *
     * [fileBytes] is the size of the file already on disk. Recorded progress is
     * clamped to it so a deleted or truncated file can never make the downloader
     * skip bytes and leave holes in the finished video. Pass `-1` when the size
     * could not be read — the recorded progress is then trusted as-is, because
     * restarting a large download is far worse than a redundant range request.
     */
    fun resumeFrom(
        stored: List<DownloadSegment>,
        totalBytes: Long,
        fileBytes: Long,
    ): List<DownloadSegment>? {
        if (!isCompletePartition(stored, totalBytes)) return null
        val ordered = stored.sortedBy { it.index }
        // Progress is recorded but nothing is on disk: the destination was
        // deleted or recreated, so resuming would leave a hole at byte 0.
        if (totalDownloaded(ordered) > 0L && fileBytes == 0L) return null
        val clampToFile = fileBytes in 1 until totalBytes
        return ordered.map { seg ->
            val ceiling = if (clampToFile) {
                min(seg.length, (fileBytes - seg.start).coerceAtLeast(0L))
            } else {
                seg.length
            }
            seg.copy(downloaded = seg.downloaded.coerceIn(0L, ceiling))
        }
    }

    /**
     * Length of the verified contiguous run of completed bytes starting at 0.
     *
     * Used when falling back to a single stream: bytes `[0, prefix)` are known
     * to be on disk, so a sequential write can safely start at `prefix` and the
     * remaining ranges get filled in on the way to the end of the file.
     */
    fun contiguousPrefix(segments: List<DownloadSegment>): Long {
        var covered = 0L
        for (seg in segments.sortedBy { it.index }) {
            if (seg.start != covered) return covered
            if (!seg.isComplete) return covered
            covered = seg.end + 1L
        }
        return covered
    }

    fun rangeHeader(segment: DownloadSegment): String =
        "bytes=${segment.nextByte}-${segment.end}"
}
