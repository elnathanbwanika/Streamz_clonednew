package com.linkstreamz.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/**
 * Asks which mirror to download a highlight from.
 *
 * A highlight can carry several servers; picking one here is what keeps the
 * downloaded file reproducible instead of silently taking whatever mirror
 * happens to be recommended.
 */
@Composable
fun HighlightServerPickerDialog(
    servers: List<StreamServer>,
    onDismiss: () -> Unit,
    onPick: (StreamServer) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        // Deliberately compact and centred: the shared card border, but a
        // narrow 210dp column so a two-server list stays a small dialog.
        LinkCard(
            modifier = Modifier.width(210.dp),
            contentPadding = PaddingValues(14.dp),
        ) {
            Text(
                "Choose a server",
                color = LsColor.Text,
                fontFamily = BodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
            Spacer(Modifier.height(8.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "This highlight is available on more than one server.",
                    color = LsColor.TextDim,
                    fontFamily = MonoFont,
                    fontSize = 11.sp,
                )
                servers.forEachIndexed { index, server ->
                    ServerRow(
                        label = serverLabel(server, index),
                        quality = server.quality,
                        recommended = server.recommended,
                        onClick = { onPick(server) },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            AppButton("Cancel", onDismiss, variant = AppButtonVariant.Secondary)
        }
    }
}

/** Falls back to a positional name so every row is tappable and readable. */
internal fun serverLabel(server: StreamServer, index: Int): String =
    server.name.ifBlank { "Server ${index + 1}" }

@Composable
private fun ServerRow(
    label: String,
    quality: String?,
    recommended: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val subtitle = buildList {
            quality?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (recommended) add("RECOMMENDED")
        }.joinToString(" · ")
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (recommended) LsColor.Accent.copy(alpha = 0.14f) else LsColor.Surface)
                .border(
                    width = if (recommended) 1.5.dp else 1.dp,
                    color = if (recommended) LsColor.Accent else LsColor.Accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                )
                .padding(horizontal = 8.dp),
        ) {
            Icon(
                Icons.Default.Download,
                contentDescription = null,
                tint = LsColor.Accent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = listOf(label, subtitle).filter { it.isNotBlank() }.joinToString(" · "),
                color = if (recommended) LsColor.Accent else LsColor.Text,
                fontFamily = BodyFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
