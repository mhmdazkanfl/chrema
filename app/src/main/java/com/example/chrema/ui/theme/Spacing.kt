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
data class ChremaSpacing(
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
}

internal val ChremaDefaultSpacing = ChremaSpacing()

internal val LocalChremaSpacing = staticCompositionLocalOf { ChremaDefaultSpacing }
