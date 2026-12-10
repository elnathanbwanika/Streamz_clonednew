package com.linkstreamz.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.Coil
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import kotlin.math.max

// ─────────────────────────────────────────────────────────────────────────────
// The one channel tile.
//
// Previously the player's related-channels grid and the Channels tab each drew
// their own channel card with their own sizes. This is the single shared tile:
// fixed 76dp logo box, 4-column adaptive grid (>=76dp tiles), one corner radius,
// logo fit scaling and a one-line name that autosizes down to 11sp before it
// ellipsizes. Every channel surface (Channels tab sections + search, the
// player's related section) uses it.
// ─────────────────────────────────────────────────────────────────────────────

object ChannelTileSpec {
    /** Minimum tile width for the adaptive grid: 4 columns at 360/411dp. */
    val MinWidth: Dp = 76.dp

    /** Grid gap on both axes. */
    val Gap: Dp = 8.dp

    /** Fixed logo box height. */
    val LogoHeight: Dp = 76.dp

    /** Live dot diameter. */
    val LiveDot: Dp = 13.dp

    /**
     * Pure grid-column helper (mirrors [androidx.compose.foundation.lazy.grid.GridCells.Adaptive]
     * and is unit-tested at 360/411dp). [availableWidthDp] is the width left for
     * the tiles after the screen's horizontal content padding.
     */
    fun fittedColumns(availableWidthDp: Float): Int {
        val min = MinWidth.value
        val gap = Gap.value
        if (availableWidthDp <= 0f) return 1
        return max(1, ((availableWidthDp + gap) / (min + gap)).toInt())
    }
}

@Composable
fun ChannelTile(channel: Channel, onClick: () -> Unit, liveAlpha: Float = 1f, modifier: Modifier = Modifier) {
    val isLive = channel.videoUrl.isNotBlank()
    val logoUrl = channel.logo?.trim().orEmpty()
    val hasLogo = logoUrl.isNotBlank()

    val context = LocalContext.current
    val imageLoader = if (ContentRouting.isLocalChannel(channel)) {
        AppImages.direct(context)
    } else {
        Coil.imageLoader(context)
    }

    val modelData = remember(logoUrl) {
        when {
            logoUrl.startsWith("data:image") -> try {
                android.util.Base64.decode(logoUrl.substringAfter(","), android.util.Base64.DEFAULT)
            } catch (e: Exception) {
                logoUrl
            }
            logoUrl.startsWith("http://") || logoUrl.startsWith("https://") -> logoUrl
            else -> "$CONTENT_BASE_URL/${logoUrl.trimStart('/')}"
        }
    }

    val imageRequest = remember(modelData) {
        ImageRequest.Builder(context)
            .data(modelData)
            .crossfade(true)
            .build()
    }

    // The shared card supplies the border, gradient and corner glow; the grid
    // stays adaptive and the logo box stays flush (no inner padding).
    LinkCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        small = true,
        contentPadding = PaddingValues(0.dp),
    ) {
        // ── Top section (logo): fixed height, full width flush ────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(ChannelTileSpec.LogoHeight)
                .background(LsColor.AccentDim),
            contentAlignment = Alignment.Center,
        ) {
            if (hasLogo) {
                SubcomposeAsyncImage(
                    model = imageRequest,
                    contentDescription = channel.title,
                    imageLoader = imageLoader,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val imgPainter = painter
                    when (imgPainter.state) {
                        is AsyncImagePainter.State.Success -> {
                            Image(
                                painter = imgPainter,
                                contentDescription = channel.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        else -> ChannelFallback(channel)
                    }
                }
            } else {
                ChannelFallback(channel)
            }

            // ── Live indicator dot (only when the tile has a live stream) ──
            if (isLive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(ChannelTileSpec.LiveDot)
                        .background(LsColor.Card, CircleShape)
                        .padding(1.5.dp)
                        .background(LsColor.Accent.copy(alpha = liveAlpha), CircleShape),
                )
            }

            TvBadgeOverlay(
                placement = channel.tvBadge?.card,
                modifier = Modifier.matchParentSize(),
            )
        }

        // ── Bottom section (name): one line, autosized down to 11sp ────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(LsColor.Card)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            AutoSizeChannelName(channel.title, Modifier.fillMaxWidth())
        }
    }
}

private val ChannelNameMaxSize = 12.sp
private val ChannelNameMinSize = 11.sp

/**
 * One-line channel name: autosizes 12sp -> 11sp to fit the tile width, then
 * ellipsizes. [SubcomposeLayout] measures the real text width at the current
 * font scale (the same technique as TeamRow), so it behaves like TextAutoSize
 * without requiring a newer Compose version.
 */
@Composable
private fun AutoSizeChannelName(text: String, modifier: Modifier = Modifier) {
    SubcomposeLayout(modifier) { constraints ->
        val maxWidth = constraints.maxWidth
        val probeConstraints = constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)

        val steps = listOf(ChannelNameMaxSize, ChannelNameMinSize)
        var chosen = steps.first()
        var probe = subcompose("channel-name-${chosen.value.toInt()}") {
            ChannelNameText(text, chosen, wrap = false, modifier = Modifier)
        }.first().measure(probeConstraints)
        for (size in steps.drop(1)) {
            if (probe.width <= maxWidth) break
            probe = subcompose("channel-name-${size.value.toInt()}") {
                ChannelNameText(text, size, wrap = false, modifier = Modifier)
            }.first().measure(probeConstraints)
            chosen = size
        }

        // Final layout at the real width, so an over-long name ellipsizes.
        val measured = subcompose("channel-name-final") {
            ChannelNameText(text, chosen, wrap = true, modifier = Modifier.fillMaxWidth())
        }.first().measure(constraints.copy(minWidth = 0))
        layout(measured.width.coerceAtMost(maxWidth), measured.height) {
            measured.place(0, 0)
        }
    }
}

@Composable
private fun ChannelNameText(text: String, size: TextUnit, wrap: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = LsColor.Text,
        fontSize = size,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = wrap,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun ChannelFallback(channel: Channel, modifier: Modifier = Modifier) {
    val initialsText = remember(channel.initials, channel.title) {
        val raw = channel.initials.trim()
        if (raw.isNotBlank()) raw
        else channel.title.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("").ifBlank { "?" }
    }
    val fontSize = if (initialsText.length >= 3) 17.sp else 22.sp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LsColor.AccentDim),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initialsText.uppercase(),
            color = LsColor.Accent,
            fontFamily = DisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Pure helper for tests and previews: the largest size (12..11sp) whose
 * single-line width fits [availableWidthDp], using an average glyph width.
 */
fun fittedChannelNameSize(text: String, availableWidthDp: Float, fontScale: Float = 1f): Int {
    for (size in listOf(12, 11)) {
        val charWidth = size * 0.54f * fontScale
        val width = text.length * charWidth
        if (width <= availableWidthDp) return size
    }
    return ChannelNameMinSize.value.toInt()
}
