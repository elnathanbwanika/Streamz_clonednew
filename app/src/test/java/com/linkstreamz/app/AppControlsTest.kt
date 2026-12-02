package com.linkstreamz.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Guards the shared control tokens. Every screen draws its pills, buttons and
 * cards from these values, so a change here restyles the whole app at once —
 * which is exactly why they are pinned by a test.
 */
class AppControlsTest {
    @Test fun pillMetricsMatchTheSpec() {
        assertEquals(40, AppControlSpec.ChipHeight.value.toInt())
        assertEquals(18, AppControlSpec.ChipPaddingHorizontal.value.toInt())
        assertEquals(0, AppControlSpec.ChipPaddingVertical.value.toInt())
        assertEquals(8, AppControlSpec.ChipGap.value.toInt())
        assertEquals(14f, AppControlSpec.ChipTextSize.value)
        // Dense facets share the one pill so nothing in a modal looks different.
        assertEquals(AppControlSpec.ChipHeight, AppControlSpec.CompactChipHeight)
        assertEquals(AppControlSpec.ChipHeight, AppControlSpec.SegmentedHeight)
    }

    @Test fun buttonHeightsMatchTheSpec() {
        assertEquals(44, AppControlSpec.ButtonHeight.value.toInt())
        // `large` is retained for source compatibility and maps to the same height.
        assertEquals(44, AppControlSpec.LargeButtonHeight.value.toInt())
        assertEquals(38, AppControlSpec.IconButtonSize.value.toInt())
        assertEquals(18, AppControlSpec.IconSize.value.toInt())
        assertEquals(48, AppControlSpec.TouchSize.value.toInt())
        assertEquals(15f, AppControlSpec.ButtonTextSize.value)
    }

    @Test fun selectedAndUnselectedColoursDiffer() {
        assertNotEquals(AppControlSpec.SelectedFill, AppControlSpec.UnselectedFill)
        assertNotEquals(AppControlSpec.SelectedText, AppControlSpec.UnselectedText)
        assertEquals(0.4f, AppControlSpec.DisabledAlpha)
    }

    @Test fun allControlShapesShareOneRadius() {
        assertEquals(AppControlShape.topStart, AppControlShape.topEnd)
        assertEquals(AppControlShape.topStart, AppControlShape.bottomStart)
        assertEquals(AppControlShape.topStart, AppControlShape.bottomEnd)
    }

    @Test fun cardTokensAreTheSingleSourceOfTruth() {
        assertEquals(20, LsCard.Radius.value.toInt())
        assertEquals(14, LsCard.SmallRadius.value.toInt())
        assertEquals(12, LsCard.PosterRadius.value.toInt())
        assertEquals(1, LsCard.BorderWidth.value.toInt())
        assertEquals(14, LsCard.Padding.value.toInt())
        assertEquals(180, LsCard.GlowDiameter.value.toInt())
        assertEquals(LsCard.GlowDiameter / 2, LsCard.GlowRadius)
    }

    @Test fun cardBorderAlphasArePressedThenIdleThenDisabled() {
        // 40 % idle, 70 % pressed, 20 % disabled.
        assertEquals(0.40f, LsColor.CardBorder.alpha, 0.01f)
        assertEquals(0.70f, LsColor.CardBorderPressed.alpha, 0.01f)
        assertEquals(0.20f, LsColor.CardBorderDisabled.alpha, 0.01f)
    }

    @Test fun pillAndActionMetricsMatchTheSpec() {
        assertEquals(40, LsButton.PillHeight.value.toInt())
        assertEquals(18, LsButton.PillPaddingHorizontal.value.toInt())
        assertEquals(8, LsButton.PillGap.value.toInt())
        assertEquals(44, LsButton.ActionHeight.value.toInt())
        assertEquals(24, LsButton.ActionPaddingHorizontal.value.toInt())
        assertEquals(38, LsButton.IconSize.value.toInt())
        assertEquals(44, LsButton.CircleIconSize.value.toInt())
        assertEquals(18, LsButton.IconGlyph.value.toInt())
        assertEquals(20, LsButton.BadgeMinWidth.value.toInt())
        assertEquals(6, LsButton.BadgePaddingHorizontal.value.toInt())
        assertEquals(5, LsButton.LiveDot.value.toInt())
        assertEquals(48, LsButton.TouchTarget.value.toInt())
    }
}
