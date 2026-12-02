package com.linkstreamz.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ─────────────────────────────────────────────────────────────────────────────
// Link Streamz shared control system.
//
// Every control in the app funnels through this file so a single token change
// restyles the whole product. The actual visuals live in LinkComponents.kt:
//   AppChip / AppTab / AppCompactChip -> LinkPill
//   AppButton                         -> LinkPrimaryButton / LinkSecondaryButton
//   AppIconButton                     -> LinkIconButton
//   AppSegmentedToggle                -> a row of LinkPills
//
// Behaviour is unchanged: same labels, icons, click handlers, ordering and
// accessibility descriptions. Only the styling moved.
// ─────────────────────────────────────────────────────────────────────────────

/** Corner radius for non-pill containers (search field, marquee frame). */
val AppCornerRadius = 12.dp

/** The shared container shape. Change [AppCornerRadius] to restyle them. */
val AppControlShape: RoundedCornerShape get() = RoundedCornerShape(AppCornerRadius)

object AppControlSpec {
    val ChipHeight: Dp = LsButton.PillHeight
    val ChipPaddingHorizontal: Dp = LsButton.PillPaddingHorizontal
    val ChipPaddingVertical: Dp = 0.dp
    val ChipGap: Dp = 8.dp
    val ChipTextSize: TextUnit = 14.sp

    val ButtonHeight: Dp = LsButton.ActionHeight
    val LargeButtonHeight: Dp = LsButton.ActionHeight
    val ButtonTextSize: TextUnit = 15.sp

    val IconButtonSize: Dp = LsButton.IconSize
    val IconSize: Dp = LsButton.IconGlyph
    val TouchSize: Dp = LsButton.TouchTarget

    // Dense facets inside the filter popover and the category row now use the
    // same pill as everything else; the tokens stay so call sites don't change.
    val CompactChipHeight: Dp = LsButton.PillHeight
    val CompactChipTouchHeight: Dp = LsButton.TouchTarget
    val CompactChipTextSize: TextUnit = 14.sp
    val CompactChipPaddingHorizontal: Dp = LsButton.PillPaddingHorizontal
    val SegmentedHeight: Dp = LsButton.PillHeight
    val SegmentedTextSize: TextUnit = 14.sp

    val SelectedFill: Color get() = LsColor.Accent
    val SelectedText: Color get() = LsColor.OnAccentDeep
    val UnselectedFill: Color get() = LsColor.PillBg
    val UnselectedText: Color get() = LsColor.PillText
    val PressedFill: Color get() = LsColor.Accent.copy(alpha = 0.85f)
    val DisabledAlpha: Float = 0.4f
}

/** Tabs, chips, filters and toggles: the shared [LinkPill]. */
@Composable
fun AppChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    trailingIcon: ImageVector? = null,
) = LinkPill(
    label = label,
    selected = selected,
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    trailingIcon = trailingIcon,
    contentDescription = contentDescription,
)

/** Alias used for main tabs and sub-tabs — identical pill. */
@Composable
fun AppTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
) = LinkPill(
    label = label,
    selected = selected,
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    contentDescription = contentDescription,
)

/** Primary actions use the accent button; secondary/text use the outlined one. */
@Composable
fun AppButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: AppButtonVariant = AppButtonVariant.Primary,
    large: Boolean = false,
    enabled: Boolean = true,
    contentDescription: String? = null,
    leadingIcon: ImageVector? = null,
) {
    // `large` is retained for source compatibility; every action button is
    // 44dp tall in the unified system, so both values map to the same height.
    when (variant) {
        AppButtonVariant.Primary -> LinkPrimaryButton(
            label = label,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            leadingIcon = leadingIcon,
            contentDescription = contentDescription,
        )
        AppButtonVariant.Secondary, AppButtonVariant.Text -> LinkSecondaryButton(
            label = label,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            leadingIcon = leadingIcon,
            contentDescription = contentDescription,
        )
    }
}

enum class AppButtonVariant { Primary, Secondary, Text }

/** Square 38dp icon action with an orange glyph. */
@Composable
fun AppIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LsColor.Accent,
    enabled: Boolean = true,
) = LinkIconButton(
    icon = icon,
    contentDescription = contentDescription,
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    tint = tint,
)

/** Dense facets now use the same pill, so every chip in the app matches. */
@Composable
fun AppCompactChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
) = LinkPill(
    label = label,
    selected = selected,
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    trailingIcon = trailingIcon,
    contentDescription = contentDescription,
)

/** Segmented toggle expressed as a row of shared pills. */
@Composable
fun <T> AppSegmentedToggle(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppControlSpec.ChipGap),
    ) {
        options.forEach { option ->
            LinkPill(
                label = label(option),
                selected = option == selected,
                onClick = { onSelect(option) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Shared inline search toolbar. Collapsed: [collapsedLeading] (scope chips or
 * the screen title) plus a magnifier. Expanded: a focused field plus an "x",
 * with [trailing] (the Movies filter button) kept visible in both states.
 *
 * Back, the "x", or losing focus while empty collapses the field.
 */
@Composable
fun InlineSearchRow(
    expanded: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onExpand: () -> Unit,
    onCollapse: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    collapsedLeading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    BackHandler(enabled = expanded, onCollapse)
    val focusRequester = remember { FocusRequester() }
    // Guard against the initial "not focused" event that fires before the
    // field receives focus — without this, expanding collapsed the field again
    // instantly and left only the keyboard visible.
    val focusSeen = remember { booleanArrayOf(false) }
    val fieldAlpha by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(200),
        label = "inline-search-field-alpha",
    )
    LaunchedEffect(expanded) {
        focusSeen[0] = false
        if (expanded) runCatching { focusRequester.requestFocus() }
    }

    // The field is composed directly (not inside AnimatedContent): a delayed
    // composition made requestFocus() run before the field was attached.
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = AppControlSpec.TouchSize),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (expanded) {
            Box(
                Modifier
                    .weight(1f)
                    .height(AppControlSpec.TouchSize - 4.dp)
                    .graphicsLayer(alpha = fieldAlpha)
                    .clip(AppControlShape)
                    .background(AppControlSpec.UnselectedFill)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = LinkColors.MutedText,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                placeholder,
                                color = LinkColors.MutedText,
                                fontFamily = BodyFont,
                                fontSize = 13.sp,
                                maxLines = 1,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            textStyle = TextStyle(
                                color = LinkColors.PrimaryText,
                                fontFamily = BodyFont,
                                fontSize = 13.sp,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { state ->
                                    if (state.isFocused) {
                                        focusSeen[0] = true
                                    } else if (focusSeen[0] && query.isEmpty()) {
                                        onCollapse()
                                    }
                                },
                        )
                    }
                }
            }
            if (trailing != null) trailing()
            AppIconButton(Icons.Default.Close, "Close search", onCollapse)
        } else {
            if (collapsedLeading != null) collapsedLeading()
            Spacer(Modifier.weight(1f))
            AppIconButton(Icons.Default.Search, "Search", onExpand)
            if (trailing != null) trailing()
        }
    }
}
