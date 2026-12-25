package com.example.chrema.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spatial rhythm and spacing tokens for Chrema.
 *
 * Built on a 4dp [baseUnit] spatial grid with a 2dp micro half-step ([xxs]),
 * plus derived semantic tokens for screens, cards, lists, forms, controls,
 * dialogs, and bottom sheets so spacing stays consistent and proportional.
 */
@Immutable
class ChremaSpacing(
    // Base spatial grid scale
    val baseUnit: Dp = 4.dp,
    val none: Dp = 0.dp,
    val xxs: Dp = baseUnit / 2,
    val xs: Dp = baseUnit,
    val sm: Dp = baseUnit * 2,
    val md: Dp = baseUnit * 3,
    val lg: Dp = baseUnit * 4,
    val xl: Dp = baseUnit * 5,
    val xxl: Dp = baseUnit * 6,
    val xxxl: Dp = baseUnit * 8,
    val xxxxl: Dp = baseUnit * 10,

    // Screen & section rhythm
    val screenHorizontal: Dp = xl,
    val screenTop: Dp = lg,
    val screenBottom: Dp = xxxl,
    val fabMargin: Dp = lg,
    val fabScrollBottom: Dp = (baseUnit * 14) + fabMargin + xxl,
    val sectionGap: Dp = xl,
    val sectionGapLarge: Dp = xxl,
    val sectionHeaderGap: Dp = sm,
    val sectionHeaderInset: Dp = xs,
    val sectionHeaderActionEnd: Dp = screenHorizontal - sm,
    val topBarActionEnd: Dp = screenHorizontal - sm,

    // Cards & grouped containers
    val cardPadding: Dp = lg,
    val heroCardPadding: Dp = xl,
    val cardContentGap: Dp = md,
    val cardHeaderGap: Dp = sm,
    val connectedCardGap: Dp = xs,
    val segmentedItemGap: Dp = xxs,

    // Lists & rows
    val listItemHorizontal: Dp = lg,
    val listItemVertical: Dp = md,
    val listItemTrailingChevronEnd: Dp = md,
    val listItemTrailingActionEnd: Dp = sm,
    val listItemContentGap: Dp = md,
    val listItemTextGap: Dp = xxs,

    // Forms & menus
    val formFieldGap: Dp = lg,
    val formSectionGap: Dp = md,
    val formLabelGap: Dp = sm,
    val formFooterVertical: Dp = md,
    val dropdownMenuShadowHorizontal: Dp = sm,
    val dropdownMenuShadowTop: Dp = xs,
    val dropdownMenuShadowBottom: Dp = md,

    // Controls, buttons, chips & badges
    val inlineGap: Dp = sm,
    val compactGap: Dp = xs + xxs,
    val microGap: Dp = xs,
    val buttonHorizontal: Dp = lg,
    val compactButtonHorizontal: Dp = md,
    val compactButtonVertical: Dp = sm,
    val pillHorizontal: Dp = md,
    val pillVertical: Dp = xs + xxs,
    val badgeHorizontal: Dp = sm,
    val badgeVertical: Dp = xxs,

    // Dialogs, sheets & empty states
    val dialogPadding: Dp = xxl,
    val dialogTitleGap: Dp = sm,
    val dialogBodyGap: Dp = lg,
    val dialogActionsTopGap: Dp = xxl,
    val dialogActionGap: Dp = sm,
    val sheetHorizontal: Dp = screenHorizontal,
    val sheetBottom: Dp = xl + sm,
    val sheetSectionGap: Dp = lg,
    val emptyStateHorizontal: Dp = xl + sm,
    val emptyStateVertical: Dp = xxxxl,
    val emptyStateCompactHorizontal: Dp = xxl,
    val emptyStateCompactVertical: Dp = xl + sm,
) {
    val screenHorizontalPadding: PaddingValues = PaddingValues(horizontal = screenHorizontal)

    val cardContentPadding: PaddingValues = PaddingValues(all = cardPadding)

    val heroCardContentPadding: PaddingValues = PaddingValues(all = heroCardPadding)

    val listItemContentPadding: PaddingValues = PaddingValues(
        horizontal = listItemHorizontal,
        vertical = listItemVertical,
    )

    val listItemChevronContentPadding: PaddingValues = PaddingValues(
        start = listItemHorizontal,
        end = listItemTrailingChevronEnd,
        top = listItemVertical,
        bottom = listItemVertical,
    )

    val listItemActionContentPadding: PaddingValues = PaddingValues(
        start = listItemHorizontal,
        end = listItemTrailingActionEnd,
        top = listItemVertical,
        bottom = listItemVertical,
    )

    val compactButtonContentPadding: PaddingValues = PaddingValues(
        horizontal = compactButtonHorizontal,
        vertical = compactButtonVertical,
    )

    val pillContentPadding: PaddingValues = PaddingValues(
        horizontal = pillHorizontal,
        vertical = pillVertical,
    )

    val badgeContentPadding: PaddingValues = PaddingValues(
        horizontal = badgeHorizontal,
        vertical = badgeVertical,
    )

    val fabScrollContentPadding: PaddingValues = PaddingValues(bottom = fabScrollBottom)

    override fun equals(other: Any?): Boolean = (this === other) || (
        (other is ChremaSpacing) &&
            (baseUnit == other.baseUnit) &&
            (none == other.none) &&
            (xxs == other.xxs) &&
            (xs == other.xs) &&
            (sm == other.sm) &&
            (md == other.md) &&
            (lg == other.lg) &&
            (xl == other.xl) &&
            (xxl == other.xxl) &&
            (xxxl == other.xxxl) &&
            (xxxxl == other.xxxxl) &&
            (screenHorizontal == other.screenHorizontal) &&
            (screenTop == other.screenTop) &&
            (screenBottom == other.screenBottom) &&
            (fabMargin == other.fabMargin) &&
            (fabScrollBottom == other.fabScrollBottom) &&
            (sectionGap == other.sectionGap) &&
            (sectionGapLarge == other.sectionGapLarge) &&
            (sectionHeaderGap == other.sectionHeaderGap) &&
            (sectionHeaderInset == other.sectionHeaderInset) &&
            (sectionHeaderActionEnd == other.sectionHeaderActionEnd) &&
            (topBarActionEnd == other.topBarActionEnd) &&
            (cardPadding == other.cardPadding) &&
            (heroCardPadding == other.heroCardPadding) &&
            (cardContentGap == other.cardContentGap) &&
            (cardHeaderGap == other.cardHeaderGap) &&
            (connectedCardGap == other.connectedCardGap) &&
            (segmentedItemGap == other.segmentedItemGap) &&
            (listItemHorizontal == other.listItemHorizontal) &&
            (listItemVertical == other.listItemVertical) &&
            (listItemTrailingChevronEnd == other.listItemTrailingChevronEnd) &&
            (listItemTrailingActionEnd == other.listItemTrailingActionEnd) &&
            (listItemContentGap == other.listItemContentGap) &&
            (listItemTextGap == other.listItemTextGap) &&
            (formFieldGap == other.formFieldGap) &&
            (formSectionGap == other.formSectionGap) &&
            (formLabelGap == other.formLabelGap) &&
            (formFooterVertical == other.formFooterVertical) &&
            (dropdownMenuShadowHorizontal == other.dropdownMenuShadowHorizontal) &&
            (dropdownMenuShadowTop == other.dropdownMenuShadowTop) &&
            (dropdownMenuShadowBottom == other.dropdownMenuShadowBottom) &&
            (inlineGap == other.inlineGap) &&
            (compactGap == other.compactGap) &&
            (microGap == other.microGap) &&
            (buttonHorizontal == other.buttonHorizontal) &&
            (compactButtonHorizontal == other.compactButtonHorizontal) &&
            (compactButtonVertical == other.compactButtonVertical) &&
            (pillHorizontal == other.pillHorizontal) &&
            (pillVertical == other.pillVertical) &&
            (badgeHorizontal == other.badgeHorizontal) &&
            (badgeVertical == other.badgeVertical) &&
            (dialogPadding == other.dialogPadding) &&
            (dialogTitleGap == other.dialogTitleGap) &&
            (dialogBodyGap == other.dialogBodyGap) &&
            (dialogActionsTopGap == other.dialogActionsTopGap) &&
            (dialogActionGap == other.dialogActionGap) &&
            (sheetHorizontal == other.sheetHorizontal) &&
            (sheetBottom == other.sheetBottom) &&
            (sheetSectionGap == other.sheetSectionGap) &&
            (emptyStateHorizontal == other.emptyStateHorizontal) &&
            (emptyStateVertical == other.emptyStateVertical) &&
            (emptyStateCompactHorizontal == other.emptyStateCompactHorizontal) &&
            (emptyStateCompactVertical == other.emptyStateCompactVertical)
        )

    override fun hashCode(): Int {
        var result = baseUnit.hashCode()
        result = (31 * result) + none.hashCode()
        result = (31 * result) + xxs.hashCode()
        result = (31 * result) + xs.hashCode()
        result = (31 * result) + sm.hashCode()
        result = (31 * result) + md.hashCode()
        result = (31 * result) + lg.hashCode()
        result = (31 * result) + xl.hashCode()
        result = (31 * result) + xxl.hashCode()
        result = (31 * result) + xxxl.hashCode()
        result = (31 * result) + xxxxl.hashCode()
        result = (31 * result) + screenHorizontal.hashCode()
        result = (31 * result) + screenTop.hashCode()
        result = (31 * result) + screenBottom.hashCode()
        result = (31 * result) + fabMargin.hashCode()
        result = (31 * result) + fabScrollBottom.hashCode()
        result = (31 * result) + sectionGap.hashCode()
        result = (31 * result) + sectionGapLarge.hashCode()
        result = (31 * result) + sectionHeaderGap.hashCode()
        result = (31 * result) + sectionHeaderInset.hashCode()
        result = (31 * result) + sectionHeaderActionEnd.hashCode()
        result = (31 * result) + topBarActionEnd.hashCode()
        result = (31 * result) + cardPadding.hashCode()
        result = (31 * result) + heroCardPadding.hashCode()
        result = (31 * result) + cardContentGap.hashCode()
        result = (31 * result) + cardHeaderGap.hashCode()
        result = (31 * result) + connectedCardGap.hashCode()
        result = (31 * result) + segmentedItemGap.hashCode()
        result = (31 * result) + listItemHorizontal.hashCode()
        result = (31 * result) + listItemVertical.hashCode()
        result = (31 * result) + listItemTrailingChevronEnd.hashCode()
        result = (31 * result) + listItemTrailingActionEnd.hashCode()
        result = (31 * result) + listItemContentGap.hashCode()
        result = (31 * result) + listItemTextGap.hashCode()
        result = (31 * result) + formFieldGap.hashCode()
        result = (31 * result) + formSectionGap.hashCode()
        result = (31 * result) + formLabelGap.hashCode()
        result = (31 * result) + formFooterVertical.hashCode()
        result = (31 * result) + dropdownMenuShadowHorizontal.hashCode()
        result = (31 * result) + dropdownMenuShadowTop.hashCode()
        result = (31 * result) + dropdownMenuShadowBottom.hashCode()
        result = (31 * result) + inlineGap.hashCode()
        result = (31 * result) + compactGap.hashCode()
        result = (31 * result) + microGap.hashCode()
        result = (31 * result) + buttonHorizontal.hashCode()
        result = (31 * result) + compactButtonHorizontal.hashCode()
        result = (31 * result) + compactButtonVertical.hashCode()
        result = (31 * result) + pillHorizontal.hashCode()
        result = (31 * result) + pillVertical.hashCode()
        result = (31 * result) + badgeHorizontal.hashCode()
        result = (31 * result) + badgeVertical.hashCode()
        result = (31 * result) + dialogPadding.hashCode()
        result = (31 * result) + dialogTitleGap.hashCode()
        result = (31 * result) + dialogBodyGap.hashCode()
        result = (31 * result) + dialogActionsTopGap.hashCode()
        result = (31 * result) + dialogActionGap.hashCode()
        result = (31 * result) + sheetHorizontal.hashCode()
        result = (31 * result) + sheetBottom.hashCode()
        result = (31 * result) + sheetSectionGap.hashCode()
        result = (31 * result) + emptyStateHorizontal.hashCode()
        result = (31 * result) + emptyStateVertical.hashCode()
        result = (31 * result) + emptyStateCompactHorizontal.hashCode()
        result = (31 * result) + emptyStateCompactVertical.hashCode()
        return result
    }
}

internal val ChremaDefaultSpacing = ChremaSpacing()

internal val LocalChremaSpacing = staticCompositionLocalOf { ChremaDefaultSpacing }
