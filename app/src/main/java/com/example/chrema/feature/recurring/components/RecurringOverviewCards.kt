package com.example.chrema.feature.recurring.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.core.format.formatYearMonthSkeleton
import com.example.chrema.feature.recurring.analytics.RecurringKindFilter
import com.example.chrema.feature.recurring.analytics.RecurringOverviewMetrics
import com.example.chrema.feature.recurring.analytics.RecurringRuleSummary
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecurringOverviewHeroCard(
    metrics: RecurringOverviewMetrics,
    selectedKind: RecurringKindFilter,
    isValuesVisible: Boolean,
    locale: Locale,
    onSelectKind: (RecurringKindFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val hiddenText = stringResource(R.string.home_balance_hidden)
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    val formattedMonthlyOutflow = remember(metrics.monthlyOutflow, locale) {
        formatCurrency(metrics.monthlyOutflow, locale)
    }
    val formattedAnnualOutflow = remember(metrics.annualOutflow, locale) {
        formatCurrency(metrics.annualOutflow, locale)
    }
    val formattedBills = remember(metrics.monthlyBills, locale) {
        formatCurrency(metrics.monthlyBills, locale)
    }
    val formattedSubs = remember(metrics.monthlySubscriptions, locale) {
        formatCurrency(metrics.monthlySubscriptions, locale)
    }
    val formattedIncome = remember(metrics.monthlyIncome, locale) {
        formatCurrency(metrics.monthlyIncome, locale)
    }
    val formattedNet = remember(metrics.netMonthlyFlow, locale) {
        formatSignedCurrency(metrics.netMonthlyFlow, locale)
    }
    val formattedPaidThisMonth = remember(metrics.currentMonthPaidOutflow, locale) {
        formatCurrency(metrics.currentMonthPaidOutflow, locale)
    }
    val formattedRemainingThisMonth = remember(metrics.currentMonthRemainingOutflow, locale) {
        formatCurrency(metrics.currentMonthRemainingOutflow, locale)
    }
    val monthShortLabel = remember(metrics.currentMonth, locale) {
        formatYearMonthSkeleton(metrics.currentMonth, "MMM", locale)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = metrics.currentMonthProgress.coerceIn(0f, 1f),
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "recurringMonthProgress",
    )

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.heroCardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            // Header row: Monthly outflow label + Yearly run-rate pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.recurring_hero_monthly_outflow),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (metrics.annualOutflow > BigDecimal.ZERO) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = if (isValuesVisible) {
                                stringResource(R.string.recurring_hero_yearly_rate, formattedAnnualOutflow)
                            } else {
                                hiddenText
                            },
                            style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                horizontal = spacing.badgeHorizontal,
                                vertical = spacing.xs,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }

            // Primary expressive monetary readout
            AnimatedContent(
                targetState = isValuesVisible,
                transitionSpec = {
                    fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
                },
                label = "recurringHeroMonthlyOutflow",
            ) { visible ->
                Text(
                    text = if (visible) formattedMonthlyOutflow else hiddenText,
                    style = MaterialTheme.typography.displaySmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 22.sp,
                        maxFontSize = 36.sp,
                        stepSize = 2.sp,
                    ),
                )
            }

            // Interactive connected Bills & Subscriptions tiles
            val billsSelected = selectedKind == RecurringKindFilter.BILL
            val subsSelected = selectedKind == RecurringKindFilter.SUBSCRIPTION

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
            ) {
                HeroKindMetricTile(
                    title = stringResource(R.string.recurring_hero_tile_bills),
                    amountText = if (isValuesVisible) formattedBills else hiddenText,
                    countText = pluralStringResource(
                        R.plurals.recurring_hero_item_count,
                        metrics.activeBillsCount,
                        metrics.activeBillsCount,
                    ),
                    accentColor = extended.onExpenseContainer,
                    borderAccentColor = extended.expense,
                    containerColor = extended.expenseContainer.copy(alpha = 0.6f),
                    selectedContainerColor = extended.expenseContainer,
                    isSelected = billsSelected,
                    shape = ChremaTileShapes.ConnectedLeft,
                    onClick = {
                        onSelectKind(
                            if (billsSelected) RecurringKindFilter.ALL else RecurringKindFilter.BILL,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )

                HeroKindMetricTile(
                    title = stringResource(R.string.recurring_hero_tile_subscriptions),
                    amountText = if (isValuesVisible) formattedSubs else hiddenText,
                    countText = pluralStringResource(
                        R.plurals.recurring_hero_item_count,
                        metrics.activeSubscriptionsCount,
                        metrics.activeSubscriptionsCount,
                    ),
                    accentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    borderAccentColor = MaterialTheme.colorScheme.tertiary,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    isSelected = subsSelected,
                    shape = ChremaTileShapes.ConnectedRight,
                    onClick = {
                        onSelectKind(
                            if (subsSelected) RecurringKindFilter.ALL else RecurringKindFilter.SUBSCRIPTION,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }

            // Monthly cycle progress bar (paid vs remaining this month)
            if (metrics.currentMonthTotalOutflow > BigDecimal.ZERO) {
                val isFullySettled = metrics.currentMonthRemainingOutflow.compareTo(BigDecimal.ZERO) == 0
                val isAnimatingWave = (animatedProgress > 0f) && (animatedProgress < 1f)
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.cardContentPadding),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.recurring_hero_month_progress_title),
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = when {
                                    !isValuesVisible -> hiddenText
                                    isFullySettled -> stringResource(
                                        R.string.recurring_hero_month_all_paid,
                                        monthShortLabel,
                                    )
                                    else -> stringResource(
                                        R.string.recurring_hero_month_progress_remaining,
                                        formattedRemainingThisMonth,
                                    )
                                },
                                style = MaterialTheme.typography.labelMediumEmphasized.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (isFullySettled) {
                                    extended.income
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                        }

                        LinearWavyProgressIndicator(
                            progress = { animatedProgress },
                            color = if (isFullySettled) {
                                extended.income
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            waveSpeed = if (isAnimatingWave) 16.dp else 0.dp,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isValuesVisible) {
                                    stringResource(
                                        R.string.recurring_hero_month_progress_paid,
                                        formattedPaidThisMonth,
                                    )
                                } else {
                                    hiddenText
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (metrics.activeIncomeCount > 0) {
                                Text(
                                    text = if (isValuesVisible) {
                                        stringResource(R.string.recurring_hero_net_commitment, formattedNet)
                                    } else {
                                        hiddenText
                                    },
                                    style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (metrics.netMonthlyFlow >= BigDecimal.ZERO) {
                                        extended.income
                                    } else {
                                        extended.expense
                                    },
                                )
                            }
                        }
                    }
                }
            } else if (metrics.activeIncomeCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.recurring_hero_tile_income),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (isValuesVisible) {
                            stringResource(R.string.recurring_hero_monthly_income_chip, formattedIncome)
                        } else {
                            hiddenText
                        },
                        style = MaterialTheme.typography.labelMediumEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = extended.income,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroKindMetricTile(
    title: String,
    amountText: String,
    countText: String,
    accentColor: Color,
    borderAccentColor: Color,
    containerColor: Color,
    selectedContainerColor: Color,
    isSelected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) selectedContainerColor else containerColor,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "heroKindTileBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) borderAccentColor else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "heroKindTileBorder",
    )

    Surface(
        onClick = onClick,
        shape = shape,
        color = bgColor,
        border = if (isSelected) BorderStroke(1.5.dp, borderColor) else null,
        modifier = modifier.semantics {
            role = Role.Tab
            selected = isSelected
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.recurring_hero_tile_per_month),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleMediumEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = countText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecurringDueSpotlightCard(
    spotlightItems: List<RecurringRuleSummary>,
    overdueCount: Int,
    overdueTotal: BigDecimal,
    dueSoonCount: Int,
    dueSoonTotal: BigDecimal,
    isValuesVisible: Boolean,
    locale: Locale,
    onItemClick: (Long) -> Unit,
    onQuickRecordClick: (RecurringRuleSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val hasOverdue = overdueCount > 0
    val hiddenText = stringResource(R.string.home_balance_hidden)

    val containerColor = if (hasOverdue) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
    } else {
        extended.warningContainer.copy(alpha = 0.5f)
    }
    val headerAccent = if (hasOverdue) {
        MaterialTheme.colorScheme.error
    } else {
        extended.warning
    }
    val formattedSummaryAmount = remember(hasOverdue, overdueTotal, dueSoonTotal, locale) {
        formatCurrency(if (hasOverdue) overdueTotal else dueSoonTotal, locale)
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = ChremaTileShapes.BadgeMedium,
                    color = headerAccent.copy(alpha = 0.16f),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(
                                if (hasOverdue) R.drawable.ic_warning else R.drawable.ic_schedule,
                            ),
                            contentDescription = null,
                            tint = headerAccent,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (hasOverdue) {
                                R.string.recurring_spotlight_overdue_title
                            } else {
                                R.string.recurring_spotlight_due_soon_title
                            },
                        ),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val subtitleAmount = if (isValuesVisible) formattedSummaryAmount else hiddenText
                    Text(
                        text = if (hasOverdue) {
                            pluralStringResource(
                                R.plurals.recurring_spotlight_subtitle_overdue,
                                overdueCount,
                                overdueCount,
                                subtitleAmount,
                            )
                        } else {
                            pluralStringResource(
                                R.plurals.recurring_spotlight_subtitle_due_soon,
                                dueSoonCount,
                                dueSoonCount,
                                subtitleAmount,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                spotlightItems.forEachIndexed { index, summary ->
                    val rule = summary.rule
                    val palette = recurringKindPalette(rule.kind)
                    val formattedAmount = remember(rule.amount, locale) {
                        formatCurrency(rule.amount, locale)
                    }
                    val dueText = recurringDueText(summary = summary, locale = locale)
                    val dueColor = recurringDueUrgencyColor(summary.dueUrgency)

                    SegmentedListItem(
                        onClick = { onItemClick(rule.id) },
                        shapes = ListItemDefaults.segmentedShapes(
                            index = index,
                            count = spotlightItems.size,
                        ),
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        ),
                        contentPadding = PaddingValues(
                            start = spacing.md,
                            end = spacing.sm,
                            top = spacing.sm,
                            bottom = spacing.sm,
                        ),
                        leadingContent = {
                            Surface(
                                shape = ChremaTileShapes.BadgeMedium,
                                color = palette.container,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(rule.kind.iconRes()),
                                        contentDescription = null,
                                        tint = palette.onContainer,
                                    )
                                }
                            }
                        },
                        supportingContent = {
                            Text(
                                text = "$dueText · ${if (isValuesVisible) formattedAmount else hiddenText}",
                                style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = dueColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingContent = {
                            FilledTonalButton(
                                onClick = { onQuickRecordClick(summary) },
                                shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = palette.container,
                                    contentColor = palette.onContainer,
                                ),
                                contentPadding = PaddingValues(
                                    horizontal = spacing.md,
                                    vertical = spacing.none,
                                ),
                                modifier = Modifier.height(ButtonDefaults.ExtraSmallContainerHeight),
                            ) {
                                Text(
                                    text = stringResource(rule.kind.quickActionLabelRes()),
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    maxLines = 1,
                                )
                            }
                        },
                    ) {
                        Text(
                            text = rule.title,
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun RecurringAutoPayBanner(
    postedCount: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = spacing.md,
                    end = spacing.xs,
                    top = spacing.xs,
                    bottom = spacing.xs,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_autorenew),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(modifier = Modifier.width(spacing.sm))
            Text(
                text = pluralStringResource(
                    R.plurals.recurring_autopay_banner,
                    postedCount,
                    postedCount,
                ),
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.recurring_autopay_banner_dismiss),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}
