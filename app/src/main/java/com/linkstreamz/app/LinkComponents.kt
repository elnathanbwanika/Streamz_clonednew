package com.linkstreamz.app

// ─────────────────────────────────────────────────────────────────────────────
// LinkComponents.kt
//
// The single source of truth for card containers and tappable controls.
//
// PURELY PRESENTATIONAL. Nothing here reads or writes app state, touches
// networking/ExoPlayer/VPN/downloads, or changes labels, click handlers,
// ordering or navigation. Screens swap their ad-hoc styling for these
// components; behaviour stays exactly as it was.
//
//   LinkCard / LinkPosterCard  – one border, one radius, one corner glow
//   LinkPill / LinkPillRow     – tabs, chips, filters, toggles
//   LinkPrimaryButton          – the one accent action per card/dialog
//   LinkSecondaryButton        – cancel / close / secondary actions
//   LinkIconButton             – square 38dp icon action
//   LinkCircleIconButton       – circular 44dp icon action beside a primary
// ─────────────────────────────────────────────────────────────────────────────

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ─────────────────────────────────────────────────────────────────────────────
// Cards
// ─────────────────────────────────────────────────────────────────────────────

/** The shared card shape. Tiles shorter than 100dp pass [small] = true. */
fun linkCardShape(small: Boolean = false): RoundedCornerShape =
    RoundedCornerShape(if (small) LsCard.SmallRadius else LsCard.Radius)

/**
 * The one card container: 20dp radius (14dp for short tiles), 1dp #FF6600 at
 * 40 % alpha, #171717 -> #0F0F0F vertical gradient, and a decorative 180dp
 * orange glow anchored to the top-right corner and clipped to the shape.
 *
 * The glow is painted inside the clipped card, so it never affects layout,
 * measurement or touch handling.
 */
@Composable
fun LinkCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    small: Boolean = false,
    glow: Boolean = true,
    tint: Color? = null,
    contentPadding: PaddingValues = PaddingValues(LsCard.Padding),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = linkCardShape(small)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val borderColor = when {
        !enabled -> LsColor.CardBorderDisabled
        pressed -> LsColor.CardBorderPressed
        else -> LsColor.CardBorder
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(LsColor.CardTop, LsColor.CardBottom)),
                shape,
            )
            .then(if (tint != null) Modifier.background(tint, shape) else Modifier)
            .then(if (glow) Modifier.drawBehind { drawCornerGlow() } else Modifier)
            .border(LsCard.BorderWidth, borderColor, shape)
            .then(if (enabled) Modifier else Modifier.graphicsLayer { alpha = 0.4f })
            .then(clickModifier)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Poster / thumbnail card: identical border, 12dp radius, no corner glow.
 * Used for movie and series artwork so posters match the card system without
 * the decorative wash sitting over the image.
 */
@Composable
fun LinkPosterCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(LsCard.PosterRadius)
    val interaction = remember(interactionSource) { interactionSource ?: MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val borderColor = when {
        !enabled -> LsColor.CardBorderDisabled
        pressed -> LsColor.CardBorderPressed
        else -> LsColor.CardBorder
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(LsColor.CardTop, LsColor.CardBottom)),
                shape,
            )
            .border(LsCard.BorderWidth, borderColor, shape)
            .then(if (enabled) Modifier else Modifier.graphicsLayer { alpha = 0.4f })
            .then(clickModifier)
            .padding(contentPadding),
        content = content,
    )
}

/** Paints the decorative top-right corner glow. Call inside a clipped scope. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCornerGlow() {
    val radius = LsCard.GlowRadius.toPx()
    val center = Offset(size.width, 0f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(LsColor.CardGlow, Color.Transparent),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Pills - tabs, chips, filters, toggles
// ─────────────────────────────────────────────────────────────────────────────

/**
 * The one pill control: 40dp tall, 18dp horizontal padding, fully rounded,
 * 14sp semibold Inter. Unselected = #121212 with a white-8% hairline; selected
 * = solid #FF6600 with a soft orange shadow. Optional count badge and a live
 * dot before it. The visual stays 40dp while the touch target is 48dp.
 */
@Composable
fun LinkPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    count: Int? = null,
    live: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    contentDescription: String? = null,
) {
    val shape = CircleShape
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = tween(90),
        label = "pillScale",
    )

    val fill = if (selected) LsColor.Accent else LsColor.PillBg
    val borderColor = if (selected) LsColor.Accent else LsColor.PillBorder
    val labelColor = if (selected) LsColor.OnAccentDeep else LsColor.PillText

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                this.contentDescription = contentDescription ?: label
                stateDescription = if (selected) "Selected" else "Not selected"
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                if (!enabled) alpha = 0.4f
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(LsButton.PillHeight)
                .then(
                    if (selected) {
                        Modifier.shadow(
                            elevation = 6.dp,
                            shape = shape,
                            clip = false,
                            ambientColor = LsColor.Accent.copy(alpha = 0.35f),
                            spotColor = LsColor.Accent.copy(alpha = 0.35f),
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(shape)
                .background(if (pressed && !selected) LsColor.PillBg.copy(alpha = 0.78f) else fill)
                .border(1.dp, borderColor, shape)
                .padding(horizontal = LsButton.PillPaddingHorizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LsButton.PillGap),
        ) {
            if (leadingIcon != null) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    tint = labelColor,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                color = labelColor,
                fontFamily = BodyFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            if (trailingIcon != null && selected) {
                Icon(
                    trailingIcon,
                    contentDescription = null,
                    tint = labelColor,
                    modifier = Modifier.size(14.dp),
                )
            }
            if (live || count != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (live) {
                        Box(
                            Modifier
                                .size(LsButton.LiveDot)
                                .background(LsColor.LiveRed, CircleShape),
                        )
                    }
                    if (count != null) {
                        Box(
                            Modifier
                                .defaultMinSize(minWidth = LsButton.BadgeMinWidth)
                                .clip(shape)
                                .background(if (selected) LsColor.BadgeSelected else LsColor.BadgeUnselected)
                                .padding(horizontal = LsButton.BadgePaddingHorizontal, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = count.toString(),
                                color = labelColor,
                                fontFamily = MonoFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * A horizontally scrolling row of pills with an 8dp gap and a right-edge fade
 * that only appears while there is more content to scroll to. The fade is a
 * sibling overlay, so it never clips a label or shifts layout.
 */
@Composable
fun LinkPillRow(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val scrollState = rememberScrollState()
    Box(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        if (scrollState.canScrollForward) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .width(32.dp)
                    .height(LsButton.TouchTarget)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, LsColor.Bg),
                        )
                    ),
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Action buttons
// ─────────────────────────────────────────────────────────────────────────────

/** The one accent action: 44dp, fully rounded, solid orange, 15sp bold. */
@Composable
fun LinkPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    contentDescription: String? = null,
) {
    val shape = CircleShape
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = tween(90),
        label = "primaryScale",
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            )
            .semantics {
                role = Role.Button
                if (contentDescription != null) this.contentDescription = contentDescription
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                if (!enabled) alpha = 0.4f
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(LsButton.ActionHeight)
                .shadow(
                    elevation = 6.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = LsColor.Accent.copy(alpha = 0.35f),
                    spotColor = LsColor.Accent.copy(alpha = 0.35f),
                )
                .clip(shape)
                .background(if (pressed) LsColor.Accent.copy(alpha = 0.85f) else LsColor.Accent)
                .padding(horizontal = LsButton.ActionPaddingHorizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    tint = LsColor.OnAccentDeep,
                    modifier = Modifier.size(LsButton.IconGlyph),
                )
            }
            Text(
                text = label,
                color = LsColor.OnAccentDeep,
                fontFamily = BodyFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

/** Cancel / close / secondary action: same shape and size, outlined. */
@Composable
fun LinkSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    contentDescription: String? = null,
) {
    val shape = CircleShape
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = tween(90),
        label = "secondaryScale",
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            )
            .semantics {
                role = Role.Button
                if (contentDescription != null) this.contentDescription = contentDescription
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                if (!enabled) alpha = 0.4f
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(LsButton.ActionHeight)
                .clip(shape)
                .background(if (pressed) LsColor.Pressed else Color.Transparent)
                .border(1.dp, LsColor.ButtonBorder, shape)
                .padding(horizontal = LsButton.ActionPaddingHorizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    tint = LsColor.Text,
                    modifier = Modifier.size(LsButton.IconGlyph),
                )
            }
            Text(
                text = label,
                color = LsColor.Text,
                fontFamily = BodyFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

/** 38dp rounded-square icon action: #121212 fill, white-8% hairline, orange glyph. */
@Composable
fun LinkIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LsColor.Accent,
) {
    val shape = RoundedCornerShape(12.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            )
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            }
            .graphicsLayer { if (!enabled) alpha = 0.4f },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(LsButton.IconSize)
                .clip(shape)
                .background(if (pressed) LsColor.Pressed else LsColor.PillBg)
                .border(1.dp, LsColor.PillBorder, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(LsButton.IconGlyph))
        }
    }
}

/** 44dp circular icon action beside a primary button: white-6% fill, white-22% hairline. */
@Composable
fun LinkCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LsColor.Text,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = onClick,
            )
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            }
            .graphicsLayer { if (!enabled) alpha = 0.4f },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(LsButton.CircleIconSize)
                .clip(CircleShape)
                .background(if (pressed) LsColor.Pressed else LsColor.IconButtonFill)
                .border(1.dp, LsColor.ButtonBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(LsButton.IconGlyph))
        }
    }
}

/** Vertical spacer helper kept local so screens don't need extra imports. */
@Composable
internal fun LinkGap(height: Dp = 8.dp) = Spacer(Modifier.height(height))
