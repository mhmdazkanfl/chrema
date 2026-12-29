package com.example.chrema.feature.budgets.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.feature.budgets.analytics.BudgetProgressSummary
import com.example.chrema.feature.budgets.components.BudgetPaceProgressBar
import com.example.chrema.feature.budgets.components.BudgetStatusBadge
import com.example.chrema.feature.budgets.components.budgetStatusPalette
import com.example.chrema.feature.budgets.components.formatCycleWindowCompact
import com.example.chrema.feature.budgets.components.labelRes
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.util.Locale

@Composable
internal fun BudgetProgressCard(
    item: BudgetProgressSummary,
    locale: Locale,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val statusPalette = budgetStatusPalette(item.status)
    val formattedSpent = remember(item.spent, locale) { formatCurrency(item.spent, locale) }
    val formattedLimit = remember(item.effectiveLimit, locale) { formatCurrency(item.effectiveLimit, locale) }
    val formattedRemainingOrOver = remember(item.remaining, item.overrunAmount, item.isOverBudget, locale) {
        formatCurrency(
            amount = if (item.isOverBudget) item.overrunAmount else item.remaining.coerceAtLeast(BigDecimal.ZERO),
            locale = locale,
        )
    }
    val formattedDailySafe = remember(item.dailySafeSpend, locale) { formatCurrency(item.dailySafeSpend, locale) }
    val formattedRollover = remember(item.rolloverAmount, locale) {
        if (item.rolloverAmount > BigDecimal.ZERO) formatCurrency(item.rolloverAmount, locale) else null
    }
    val scopeText = when {
        item.budget.isAllExpenses -> stringResource(R.string.budgets_card_all_expenses)
        item.budget.categories.size == 1 -> item.budget.categories.first().name
        else -> pluralStringResource(
            R.plurals.budgets_card_category_count,
            item.budget.categories.size,
            item.budget.categories.size,
        )
    }
    val periodLabel = stringResource(item.budget.period.labelRes())

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.listItemContentGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    Text(
                        text = item.budget.name,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$periodLabel · $scopeText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (formattedRollover != null) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = spacing.badgeHorizontal,
                                        vertical = spacing.badgeVertical,
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_autorenew),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.budgets_card_rollover_badge, formattedRollover),
                                        style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                BudgetStatusBadge(status = item.status, palette = statusPalette)
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                itemVerticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = stringResource(R.string.budgets_hero_spent_of, formattedSpent, formattedLimit),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = spacing.sm),
                )
                Text(
                    text = if (item.isOverBudget) {
                        stringResource(R.string.budgets_card_over_suffix, formattedRemainingOrOver)
                    } else {
                        stringResource(R.string.budgets_card_left_suffix, formattedRemainingOrOver)
                    },
                    style = MaterialTheme.typography.titleMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                    color = if (item.isOverBudget) {
                        ChremaThemeDefaults.extendedColors.expense
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 16.sp),
                )
            }

            BudgetPaceProgressBar(
                progress = item.progressFraction,
                timeProgress = item.window.timeProgressRatio,
                showPaceMarker = item.window.isCurrentCycle,
                indicatorColor = statusPalette.indicator,
                trackColor = statusPalette.track,
                thickness = 7.dp,
            )

            val leftMeta = when {
                !item.window.isCurrentCycle -> remember(item.budget, item.window, locale) {
                    formatCycleWindowCompact(
                        period = item.budget.period,
                        window = item.window,
                        locale = locale,
                        resetDay = item.budget.resetDay,
                        resetMonth = item.budget.resetMonth,
                    )
                }
                item.budget.period == BudgetPeriod.DAILY -> remember(item.budget.period, item.window, locale) {
                    formatCycleWindowCompact(item.budget.period, item.window, locale)
                }
                item.isOverBudget -> pluralStringResource(
                    R.plurals.budgets_days_left,
                    item.window.remainingDays,
                    item.window.remainingDays,
                )
                else -> "${stringResource(R.string.budgets_hero_metric_daily_safe)}: " +
                    stringResource(R.string.budgets_hero_per_day, formattedDailySafe)
            }
            val txCountText = pluralStringResource(
                R.plurals.budgets_card_tx_count,
                item.transactionCount,
                item.transactionCount,
            )
            val rightMeta = if (item.window.isCurrentCycle && !item.isOverBudget && (item.budget.period != BudgetPeriod.DAILY)) {
                "$txCountText · ${pluralStringResource(R.plurals.budgets_days_left, item.window.remainingDays, item.window.remainingDays)}"
            } else {
                txCountText
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = leftMeta,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = spacing.sm),
                )

                Text(
                    text = rightMeta,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
