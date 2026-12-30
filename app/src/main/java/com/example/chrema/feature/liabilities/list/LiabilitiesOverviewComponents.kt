package com.example.chrema.feature.liabilities.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatAprPercent
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatWholePercent
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.feature.liabilities.analytics.LiabilitiesPortfolioSummary
import com.example.chrema.feature.liabilities.analytics.LiabilityStatusFilter
import com.example.chrema.feature.liabilities.analytics.LiabilitySummary
import com.example.chrema.feature.liabilities.components.iconRes
import com.example.chrema.feature.liabilities.components.labelRes
import com.example.chrema.feature.liabilities.components.liabilityCategoryPalette
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.util.Locale

private val LIABILITY_ICON_BADGE_SIZE = 42.dp
private const val CREDIT_UTILIZATION_WARN_THRESHOLD = 0.30f
private const val CREDIT_UTILIZATION_HIGH_THRESHOLD = 0.70f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LiabilitiesPortfolioHeroCard(
    portfolio: LiabilitiesPortfolioSummary,
    isValuesVisible: Boolean,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val hiddenText = stringResource(R.string.home_balance_hidden)
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    val formattedTotal = remember(portfolio.totalBalance, locale) {
        formatCurrency(portfolio.totalBalance, locale)
    }
    val formattedMonthlyMin = remember(portfolio.totalMonthlyMinimum, locale) {
        formatCurrency(portfolio.totalMonthlyMinimum, locale)
    }
    val formattedMonthlyInterest = remember(portfolio.estimatedMonthlyInterest, locale) {
        formatCurrency(portfolio.estimatedMonthlyInterest, locale)
    }
    val formattedWeightedApr = remember(portfolio.weightedAverageApr, locale) {
        portfolio.weightedAverageApr?.let { formatAprPercent(it, locale) }
    }
    val formattedNetWorthIncluded = remember(portfolio.netWorthIncludedBalance, locale) {
        formatCurrency(portfolio.netWorthIncludedBalance, locale)
    }
    val formattedPaidOffAmount = remember(portfolio.totalPaidOffAmount, locale) {
        portfolio.totalPaidOffAmount?.let { formatCurrency(it, locale) }
    }
    val formattedPaidOffPercent = remember(portfolio.overallPayoffProgress, locale) {
        portfolio.overallPayoffProgress?.let { formatWholePercent(it, locale) }
    }
    val formattedCreditUtil = remember(portfolio.overallCreditUtilization, locale) {
        portfolio.overallCreditUtilization?.let { formatWholePercent(it, locale) }
    }
    val formattedCreditLimit = remember(portfolio.totalCreditLimit, locale) {
        formatCurrency(portfolio.totalCreditLimit, locale)
    }

    val animatedPayoffProgress by animateFloatAsState(
        targetValue = (portfolio.overallPayoffProgress ?: 0f).coerceIn(0f, 1f),
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "portfolioPayoffProgress",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.heroCardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.liabilities_hero_total_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                val isAllPaidOff = (portfolio.totalCount > 0) && (portfolio.activeCount == 0)
                Surface(
                    shape = CircleShape,
                    color = if (isAllPaidOff) {
                        extended.incomeContainer
                    } else {
                        extended.expenseContainer
                    },
                    contentColor = if (isAllPaidOff) {
                        extended.onIncomeContainer
                    } else {
                        extended.onExpenseContainer
                    },
                ) {
                    Text(
                        text = if (isAllPaidOff) {
                            stringResource(R.string.liabilities_hero_all_paid_off)
                        } else {
                            pluralStringResource(
                                R.plurals.liabilities_hero_count_badge,
                                portfolio.activeCount,
                                portfolio.activeCount,
                            )
                        },
                        style = MaterialTheme.typography.labelMediumEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        modifier = Modifier.padding(spacing.pillContentPadding),
                    )
                }
            }

            AnimatedContent(
                targetState = isValuesVisible,
                transitionSpec = {
                    fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
                },
                label = "liabilitiesHeroTotalVisibility",
            ) { visible ->
                Text(
                    text = if (visible) formattedTotal else hiddenText,
                    style = MaterialTheme.typography.displaySmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (visible) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 22.sp,
                        maxFontSize = 36.sp,
                        stepSize = 2.sp,
                    ),
                )
            }

            if ((portfolio.overallPayoffProgress != null) && (formattedPaidOffPercent != null)) {
                val isProgressActive = (animatedPayoffProgress > 0f) && (animatedPayoffProgress < 1f)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.liabilities_hero_paid_progress_label,
                                formattedPaidOffPercent,
                            ),
                            style = MaterialTheme.typography.labelLargeEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = extended.income,
                        )
                        if (formattedPaidOffAmount != null) {
                            Text(
                                text = stringResource(
                                    R.string.liabilities_hero_paid_progress_amount,
                                    if (isValuesVisible) formattedPaidOffAmount else hiddenText,
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    LinearWavyProgressIndicator(
                        progress = { animatedPayoffProgress },
                        color = extended.income,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        waveSpeed = if (isProgressActive) 10.dp else 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
            ) {
                LiabilityHeroMetricTile(
                    label = stringResource(R.string.liabilities_hero_metric_monthly_min),
                    value = when {
                        !portfolio.hasMonthlyMinimum -> stringResource(R.string.liabilities_hero_metric_monthly_min_none)
                        isValuesVisible -> formattedMonthlyMin
                        else -> hiddenText
                    },
                    supporting = if (portfolio.estimatedMonthlyInterest > BigDecimal.ZERO) {
                        stringResource(
                            R.string.liabilities_hero_metric_monthly_interest,
                            if (isValuesVisible) formattedMonthlyInterest else hiddenText,
                        )
                    } else {
                        null
                    },
                    shape = ChremaTileShapes.ConnectedLeft,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )

                val secondValue: String
                val secondSupporting: String
                val secondLabel: String
                val secondAccent: Color
                if ((portfolio.overallCreditUtilization != null) && (formattedCreditUtil != null)) {
                    val util = portfolio.overallCreditUtilization
                    secondLabel = stringResource(R.string.liabilities_hero_metric_credit_util)
                    secondValue = formattedCreditUtil
                    secondSupporting = stringResource(
                        R.string.liabilities_hero_metric_credit_limit,
                        if (isValuesVisible) formattedCreditLimit else hiddenText,
                    )
                    secondAccent = when {
                        util >= CREDIT_UTILIZATION_HIGH_THRESHOLD -> extended.expense
                        util >= CREDIT_UTILIZATION_WARN_THRESHOLD -> extended.warning
                        else -> extended.income
                    }
                } else {
                    secondLabel = stringResource(R.string.liabilities_hero_metric_avg_apr)
                    secondValue = formattedWeightedApr ?: stringResource(R.string.liabilities_hero_metric_apr_none)
                    secondSupporting = pluralStringResource(
                        R.plurals.liabilities_hero_count_badge,
                        portfolio.activeCount,
                        portfolio.activeCount,
                    )
                    secondAccent = MaterialTheme.colorScheme.onSurface
                }

                LiabilityHeroMetricTile(
                    label = secondLabel,
                    value = secondValue,
                    supporting = secondSupporting,
                    valueColor = secondAccent,
                    shape = ChremaTileShapes.ConnectedMiddle,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )

                LiabilityHeroMetricTile(
                    label = stringResource(R.string.liabilities_hero_metric_net_worth),
                    value = if (isValuesVisible) formattedNetWorthIncluded else hiddenText,
                    supporting = if (portfolio.excludedCount > 0) {
                        pluralStringResource(
                            R.plurals.liabilities_hero_metric_excluded_count,
                            portfolio.excludedCount,
                            portfolio.excludedCount,
                        )
                    } else {
                        stringResource(R.string.liabilities_hero_metric_net_worth_all)
                    },
                    shape = ChremaTileShapes.ConnectedRight,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun LiabilityHeroMetricTile(
    label: String,
    value: String,
    supporting: String?,
    shape: Shape,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = valueColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 11.sp,
                    maxFontSize = LocalTextStyle.current.fontSize.takeIf { it.isSp } ?: 14.sp,
                    stepSize = 1.sp,
                ),
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun LiabilityFilterChipRow(
    categories: List<LiabilityCategory>,
    selectedCategory: LiabilityCategory?,
    selectedStatus: LiabilityStatusFilter,
    hasPaidOff: Boolean,
    onSelectCategory: (LiabilityCategory?) -> Unit,
    onSelectStatus: (LiabilityStatusFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = spacing.screenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val allSelected = (selectedCategory == null) && (selectedStatus == LiabilityStatusFilter.ALL)
        FilterChip(
            selected = allSelected,
            onClick = {
                onSelectCategory(null)
                onSelectStatus(LiabilityStatusFilter.ALL)
            },
            shapes = FilterChipDefaults.shapes(),
            colors = FilterChipDefaults.tonalFilterChipColors(),
            leadingIcon = if (allSelected) {
                {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                }
            } else {
                null
            },
            label = {
                Text(
                    text = stringResource(R.string.liabilities_filter_all),
                    style = if (allSelected) {
                        MaterialTheme.typography.labelLargeEmphasized
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    maxLines = 1,
                )
            },
        )

        if (hasPaidOff) {
            val activeSelected = selectedStatus == LiabilityStatusFilter.ACTIVE
            FilterChip(
                selected = activeSelected,
                onClick = {
                    onSelectStatus(
                        if (activeSelected) LiabilityStatusFilter.ALL else LiabilityStatusFilter.ACTIVE,
                    )
                },
                shapes = FilterChipDefaults.shapes(),
                colors = FilterChipDefaults.tonalFilterChipColors(),
                leadingIcon = if (activeSelected) {
                    {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    }
                } else {
                    null
                },
                label = {
                    Text(
                        text = stringResource(R.string.liabilities_filter_active),
                        style = if (activeSelected) {
                            MaterialTheme.typography.labelLargeEmphasized
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        maxLines = 1,
                    )
                },
            )

            val paidOffSelected = selectedStatus == LiabilityStatusFilter.PAID_OFF
            FilterChip(
                selected = paidOffSelected,
                onClick = {
                    onSelectStatus(
                        if (paidOffSelected) LiabilityStatusFilter.ALL else LiabilityStatusFilter.PAID_OFF,
                    )
                },
                shapes = FilterChipDefaults.shapes(),
                colors = FilterChipDefaults.tonalFilterChipColors(),
                leadingIcon = if (paidOffSelected) {
                    {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    }
                } else {
                    null
                },
                label = {
                    Text(
                        text = stringResource(R.string.liabilities_filter_paid_off),
                        style = if (paidOffSelected) {
                            MaterialTheme.typography.labelLargeEmphasized
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        maxLines = 1,
                    )
                },
            )
        }

        categories.forEach { category ->
            val isSelected = selectedCategory == category
            FilterChip(
                selected = isSelected,
                onClick = { onSelectCategory(category) },
                shapes = FilterChipDefaults.shapes(),
                colors = FilterChipDefaults.tonalFilterChipColors(),
                leadingIcon = {
                    Icon(
                        painter = painterResource(
                            if (isSelected) R.drawable.ic_check else category.iconRes(),
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                label = {
                    Text(
                        text = stringResource(category.labelRes()),
                        style = if (isSelected) {
                            MaterialTheme.typography.labelLargeEmphasized
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        maxLines = 1,
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LiabilityListRow(
    summary: LiabilitySummary,
    shapes: ListItemShapes,
    isValuesVisible: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val liability = summary.liability
    val palette = liabilityCategoryPalette(liability.category)
    val hiddenText = stringResource(R.string.home_balance_hidden)

    val formattedBalance = remember(liability.currentBalance, locale) {
        formatCurrency(liability.currentBalance, locale)
    }
    val formattedApr = remember(liability.interestRateApr, locale) {
        liability.interestRateApr
            ?.takeIf { it > BigDecimal.ZERO }
            ?.let { formatAprPercent(it, locale) }
    }
    val formattedPayoffPercent = remember(summary.payoffProgress, locale) {
        summary.payoffProgress?.let { formatWholePercent(it, locale) }
    }
    val formattedUtilization = remember(summary.creditUtilization, locale) {
        summary.creditUtilization?.let { formatWholePercent(it, locale) }
    }
    val formattedShare = remember(summary.portfolioShare, locale) {
        formatWholePercent(summary.portfolioShare, locale)
    }

    val dueLabel = summary.daysUntilDue?.let { days ->
        when (days) {
            0L -> stringResource(R.string.liabilities_due_today)
            1L -> stringResource(R.string.liabilities_due_tomorrow)
            in 2L..7L -> pluralStringResource(
                R.plurals.liabilities_due_in_days,
                days.toInt(),
                days.toInt(),
            )
            else -> liability.dueDayOfMonth?.let { day ->
                stringResource(R.string.liabilities_due_day_format, day)
            }
        }
    }
    val isDueSoon = (summary.daysUntilDue != null) && (summary.daysUntilDue <= 5L)

    val categoryLabel = stringResource(liability.category.labelRes())
    val subtitleText = buildString {
        append(if (liability.lender.isNotBlank()) liability.lender else categoryLabel)
        if (summary.isPaidOff) {
            append(" · ")
            append(stringResource(R.string.liabilities_paid_off_badge))
        } else {
            if (formattedApr != null) {
                append(" · ")
                append(stringResource(R.string.liabilities_apr_badge, formattedApr))
            }
            if (dueLabel != null) {
                append(" · ")
                append(dueLabel)
            }
            if (!liability.includeInNetWorth) {
                append(" · ")
                append(stringResource(R.string.liabilities_excluded_badge))
            }
        }
    }

    val progressFraction = summary.payoffProgress ?: summary.creditUtilization?.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = (progressFraction ?: 0f).coerceIn(0f, 1f),
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "liabilityRowProgress",
    )

    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemContentPadding,
        leadingContent = {
            Surface(
                shape = ChremaTileShapes.BadgeMedium,
                color = if (summary.isPaidOff) extended.incomeContainer else palette.container,
                contentColor = if (summary.isPaidOff) extended.onIncomeContainer else palette.onContainer,
                modifier = Modifier.size(LIABILITY_ICON_BADGE_SIZE),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            if (summary.isPaidOff) R.drawable.ic_check else liability.category.iconRes(),
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        supportingContent = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = when {
                        summary.isPaidOff -> extended.income
                        isDueSoon -> extended.warning
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (progressFraction != null) {
                    val barColor = if (summary.creditUtilization != null) {
                        when {
                            summary.creditUtilization >= CREDIT_UTILIZATION_HIGH_THRESHOLD -> extended.expense
                            summary.creditUtilization >= CREDIT_UTILIZATION_WARN_THRESHOLD -> extended.warning
                            else -> extended.income
                        }
                    } else {
                        extended.income
                    }
                    LinearWavyProgressIndicator(
                        progress = { animatedProgress },
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        amplitude = { 0f },
                        waveSpeed = 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        trailingContent = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                Text(
                    text = if (isValuesVisible) formattedBalance else hiddenText,
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = when {
                        !isValuesVisible -> MaterialTheme.colorScheme.onSurfaceVariant
                        summary.isPaidOff -> extended.income
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                val secondaryTrailing: String
                val secondaryColor: Color
                when {
                    summary.isPaidOff -> {
                        secondaryTrailing = stringResource(R.string.liabilities_paid_off_badge)
                        secondaryColor = extended.income
                    }

                    (summary.creditUtilization != null) && (formattedUtilization != null) -> {
                        secondaryTrailing = stringResource(
                            R.string.liabilities_utilization_short,
                            formattedUtilization,
                        )
                        secondaryColor = when {
                            summary.creditUtilization >= CREDIT_UTILIZATION_HIGH_THRESHOLD -> extended.expense
                            summary.creditUtilization >= CREDIT_UTILIZATION_WARN_THRESHOLD -> extended.warning
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    }

                    formattedPayoffPercent != null -> {
                        secondaryTrailing = stringResource(
                            R.string.liabilities_paid_short,
                            formattedPayoffPercent,
                        )
                        secondaryColor = extended.income
                    }

                    else -> {
                        secondaryTrailing = formattedShare
                        secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant
                    }
                }

                Text(
                    text = secondaryTrailing,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = secondaryColor,
                    maxLines = 1,
                )
            }
        },
    ) {
        Text(
            text = liability.name,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
