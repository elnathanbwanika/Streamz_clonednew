package com.linkstreamz.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CATEGORY_ORDER = listOf("General", "News", "Entertainment", "Music", "Sports", "Kids")

@Composable
fun ChannelsScreen(channels: List<Channel>, onWatch: (Channel) -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    val allChannels = channels
    var localFilter by remember { mutableStateOf(true) }   // true = Local, false = Abroad
    var catFilter by remember { mutableStateOf<String?>(null) }

    val scoped = remember(allChannels, localFilter) {
        allChannels.filter { if (localFilter) it.country == "Uganda" else it.country != "Uganda" }
    }
    val scopedCategories = remember(scoped) {
        scoped.map { it.category }.distinct()
            .sortedBy { CATEGORY_ORDER.indexOf(it).takeIf { i -> i >= 0 } ?: 99 }
    }

    // Search still scans the whole catalogue, exactly as before.
    val filtered = remember(searchQuery, allChannels, catFilter) {
        allChannels
            .let { list -> if (searchQuery.length >= 2) list.filter {
                it.title.contains(searchQuery, true) || it.program.contains(searchQuery, true) || it.category.contains(searchQuery, true)
            } else list }
            .let { list -> if (catFilter != null) list.filter { it.category == catFilter } else list }
    }

    val localChannels = allChannels.filter { it.country == "Uganda" }
    val isSearch = searchQuery.length >= 2

    fun collapseSearch() {
        searchQuery = ""
        searchOpen = false
    }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        // ── One toolbar row: scope chips left, search right ────────────────
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            InlineSearchRow(
                expanded = searchOpen,
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onExpand = { searchOpen = true },
                onCollapse = { collapseSearch() },
                placeholder = "Search channels or categories",
                collapsedLeading = {
                    Row(horizontalArrangement = Arrangement.spacedBy(AppControlSpec.ChipGap)) {
                        AppChip(
                            label = "Local",
                            selected = localFilter,
                            onClick = { localFilter = true; catFilter = null },
                            contentDescription = "Local channels",
                        )
                        AppChip(
                            label = "Abroad",
                            selected = !localFilter,
                            onClick = { localFilter = false; catFilter = null },
                            contentDescription = "Abroad channels",
                        )
                    }
                },
            )
        }

        // ── One compact, horizontally scrolling category row ───────────────
        if (!isSearch) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { CategoryChip("All", catFilter == null) { catFilter = null } }
                items(scopedCategories) { cat ->
                    CategoryChip(cat, catFilter == cat) {
                        catFilter = if (catFilter == cat) null else cat
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        // One pulse clock for the whole grid — read by every ChannelTile.
        val livePulse = rememberInfiniteTransition(label = "channels_live_pulse")
        val liveAlpha by livePulse.animateFloat(
            initialValue = 1f,
            targetValue = 0.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "channels_live_alpha"
        )

        // ── Adaptive grid (>=76dp tiles): 4 columns at 360/411dp ──────────
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = ChannelTileSpec.MinWidth),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(ChannelTileSpec.Gap),
            verticalArrangement = Arrangement.spacedBy(ChannelTileSpec.Gap),
            modifier = Modifier.weight(1f)
        ) {
            if (isSearch) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "${filtered.size} results for \"$searchQuery\"",
                        color = LinkColors.MutedText,
                        fontFamily = MonoFont,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                }
                items(filtered, key = { it.id }) { ch ->
                    ChannelTile(channel = ch, liveAlpha = liveAlpha, onClick = { onWatch(ch) })
                }
            } else if (catFilter != null) {
                val catItems = allChannels.filter {
                    (if (localFilter) it.country == "Uganda" else it.country != "Uganda") && it.category == catFilter
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(title = catFilter!!, count = catItems.size)
                }
                items(catItems, key = { it.id }) { ch ->
                    ChannelTile(channel = ch, liveAlpha = liveAlpha, onClick = { onWatch(ch) })
                }
            } else if (localFilter) {
                // Local rows: General/Entertainment local, Sports, Kids, News local
                val localRow = localChannels.take(8)
                if (localRow.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeader(title = "Local Channels", count = localRow.size)
                    }
                    items(localRow, key = { "local_${it.id}" }) { ch ->
                        ChannelTile(channel = ch, liveAlpha = liveAlpha, onClick = { onWatch(ch) })
                    }
                }
                val localSports = allChannels.filter { it.category == "Sports" && it.country == "Uganda" }
                if (localSports.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeader(title = "Sports", count = localSports.size)
                    }
                    items(localSports, key = { "sports_${it.id}" }) { ch ->
                        ChannelTile(channel = ch, liveAlpha = liveAlpha, onClick = { onWatch(ch) })
                    }
                }
                val localNews = allChannels.filter { it.category == "News" && it.country == "Uganda" }
                if (localNews.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeader(title = "News", count = localNews.size)
                    }
                    items(localNews, key = { "news_${it.id}" }) { ch ->
                        ChannelTile(channel = ch, liveAlpha = liveAlpha, onClick = { onWatch(ch) })
                    }
                }
                val localEnt = allChannels.filter { it.category == "Entertainment" && it.country == "Uganda" }
                if (localEnt.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionHeader(title = "Entertainment", count = localEnt.size)
                    }
                    items(localEnt, key = { "ent_${it.id}" }) { ch ->
                        ChannelTile(channel = ch, liveAlpha = liveAlpha, onClick = { onWatch(ch) })
                    }
                }
            } else {
                // Abroad rows
                listOf(
                    "Sports" to "Sports",
                    "News" to "News",
                    "Entertainment" to "Entertainment",
                    "Kids" to "Kids & Family",
                    "Music" to "Music",
                    "General" to "International"
                ).forEach { (cat, label) ->
                    val chs = allChannels.filter { it.country != "Uganda" && it.category == cat }
                    if (chs.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            SectionHeader(title = label, count = chs.size)
                        }
                        items(chs, key = { "abroad_${cat}_${it.id}" }) { ch ->
                            ChannelTile(channel = ch, liveAlpha = liveAlpha, onClick = { onWatch(ch) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = LinkColors.PrimaryText,
            fontFamily = DisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            maxLines = 1,
        )
        Text(
            text = count.toString(),
            color = LinkColors.OrangePrimary,
            fontFamily = MonoFont,
            fontSize = 11.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    AppCompactChip(label, selected, onClick, contentDescription = label)
}


