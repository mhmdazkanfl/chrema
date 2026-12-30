package com.example.chrema.feature.budgets.detail

import android.content.res.Configuration
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.repository.Budget
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.feature.budgets.analytics.BudgetCycleWindow
import com.example.chrema.feature.budgets.analytics.BudgetDetailEvaluation
import com.example.chrema.feature.budgets.analytics.BudgetHealthStatus
import com.example.chrema.feature.budgets.analytics.BudgetProgressSummary
import com.example.chrema.feature.budgets.components.BudgetHeroCardShell
import com.example.chrema.feature.budgets.components.BudgetPaceProgressBar
import com.example.chrema.feature.budgets.components.HeroMetricTile
import com.example.chrema.feature.budgets.components.formatBudgetResetSummary
import com.example.chrema.feature.budgets.components.formatCycleWindowCompact
import com.example.chrema.feature.budgets.components.labelRes
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

@Composable
internal fun BudgetDetailActionGroup(
    onLogExpense: () -> Unit,
    onOpenAdjustSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val logExpenseLabel = stringResource(R.string.budget_detail_log_expense)
    val adjustLimitLabel = stringResource(R.string.budget_detail_adjust_limit)

    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier = modifier.fillMaxWidth(),
    ) {
        customItem(
            buttonGroupContent = {
                val interactionSource = remember { MutableInteractionSource() }
                Button(
                    onClick = onLogExpense,
                    shapes = ButtonDefaults.shapes(),
                    interactionSource = interactionSource,
                    modifier = Modifier.weight(1f).animateWidth(interactionSource = interactionSource),
                ) {
                    Icon(painter = painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(spacing.xs))
                    Text(text = logExpenseLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            menuContent = { state ->
                DropdownMenuItem(text = { Text(text = logExpenseLabel) }, onClick = { onLogExpense(); state.dismiss() })
            },
        )
        customItem(
            buttonGroupContent = {
                val interactionSource = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = onOpenAdjustSheet,
                    shapes = ButtonDefaults.shapes(),
                    interactionSource = interactionSource,
                    modifier = Modifier.weight(1f).animateWidth(interactionSource = interactionSource),
                ) {
                    Icon(painter = painterResource(R.drawable.ic_tune), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(spacing.xs))
                    Text(text = adjustLimitLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            menuContent = { state ->
                DropdownMenuItem(text = { Text(text = adjustLimitLabel) }, onClick = { onOpenAdjustSheet(); state.dismiss() })
            },
        )
    }
}

@Composable
internal fun BudgetDetailHeroCard(
    summary: BudgetProgressSummary,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val headlineAmount = remember(summary.remaining, summary.overrunAmount, summary.isOverBudget, locale) {
        formatCurrency(
            amount = if (summary.isOverBudget) summary.overrunAmount else summary.remaining.coerceAtLeast(BigDecimal.ZERO),
            locale = locale,
        )
    }
    val formattedSpent = remember(summary.spent, locale) { formatCurrency(summary.spent, locale) }
    val formattedEffectiveLimit = remember(summary.effectiveLimit, locale) { formatCurrency(summary.effectiveLimit, locale) }
    val formattedBaseLimit = remember(summary.baseLimit, locale) { formatCurrency(summary.baseLimit, locale) }
    val formattedRollover = remember(summary.rolloverAmount, locale) { formatCurrency(summary.rolloverAmount, locale) }
    val formattedDailySafe = remember(summary.dailySafeSpend, locale) { formatCurrency(summary.dailySafeSpend, locale) }

    BudgetHeroCardShell(
        status = summary.status,
        isOverBudget = summary.isOverBudget,
        headlineAmount = headlineAmount,
        spentOfLabel = stringResource(R.string.budgets_hero_spent_of, formattedSpent, formattedEffectiveLimit),
        progressFraction = summary.progressFraction,
        usagePercent = summary.usagePercent,
        isActiveCycle = summary.window.isCurrentCycle,
        modifier = modifier,
    ) { statusPalette ->
        if (summary.rolloverAmount > BigDecimal.ZERO) {
            Surface(
                shape = ChremaTileShapes.BadgeLarge,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_autorenew),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${stringResource(R.string.budget_detail_base_limit_label)} $formattedBaseLimit + $formattedRollover",
                            style = MaterialTheme.typography.labelMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = spacing.sm),
                        )
                        Text(
                            text = formattedEffectiveLimit,
                            style = MaterialTheme.typography.labelLargeEmphasized.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 14.sp),
                        )
                    }
                }
            }
        }

        BudgetPaceProgressBar(
            progress = summary.progressFraction,
            timeProgress = summary.window.timeProgressRatio,
            showPaceMarker = summary.window.isCurrentCycle,
            indicatorColor = statusPalette.indicator,
            trackColor = statusPalette.track,
            thickness = 8.dp,
            animateWave = summary.window.isCurrentCycle,
        )

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
        ) {
            HeroMetricTile(
                label = stringResource(R.string.budgets_hero_metric_daily_safe),
                value = if (summary.window.isPastCycle) "—" else formattedDailySafe,
                supporting = when {
                    summary.window.isCurrentCycle -> pluralStringResource(R.plurals.budgets_days_left, summary.window.remainingDays, summary.window.remainingDays)
                    summary.window.isPastCycle -> stringResource(R.string.budgets_hero_cycle_ended)
                    else -> stringResource(R.string.budgets_hero_cycle_upcoming)
                },
                valueColor = MaterialTheme.colorScheme.primary,
                shape = ChremaTileShapes.ConnectedLeft,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )

            val projectedVariance = summary.projectedVariance
            val projectedIsOver = (projectedVariance != null) && (projectedVariance < BigDecimal.ZERO)
            HeroMetricTile(
                label = stringResource(R.string.budgets_hero_metric_projected),
                value = summary.projectedSpend?.let { formatCurrency(it, locale) } ?: "—",
                supporting = when {
                    summary.window.isPastCycle -> stringResource(R.string.budgets_hero_cycle_ended)
                    summary.window.isFutureCycle -> stringResource(R.string.budgets_hero_cycle_upcoming)
                    summary.window.totalDays <= 1 -> stringResource(R.string.budgets_hero_projected_not_applicable)
                    projectedVariance == null -> stringResource(R.string.budgets_hero_projected_pending)
                    projectedIsOver -> stringResource(R.string.budgets_hero_projected_over, formatCurrency(projectedVariance.abs(), locale))
                    else -> stringResource(R.string.budgets_hero_projected_under, formatCurrency(projectedVariance, locale))
                },
                valueColor = if (projectedIsOver) ChremaThemeDefaults.extendedColors.expense else MaterialTheme.colorScheme.onSurface,
                shape = ChremaTileShapes.ConnectedRight,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
internal fun BudgetRulesSection(
    summary: BudgetProgressSummary,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val budget = summary.budget
    val scopeValue = if (budget.isAllExpenses) {
        stringResource(R.string.budgets_card_all_expenses)
    } else {
        budget.categories.joinToString(separator = ", ", transform = TransactionCategory::name)
    }
    val resetSummary = formatBudgetResetSummary(budget.period, budget.resetDay, budget.resetMonth, locale)
    val cycleWindowText = remember(budget.period, summary.window, locale, budget.resetDay, budget.resetMonth) {
        formatCycleWindowCompact(budget.period, summary.window, locale, budget.resetDay, budget.resetMonth)
    }
    val startDateText = remember(budget.startDate, locale) {
        formatDateSkeleton(budget.startDate, "yMMMd", locale)
    }
    val rows = buildList {
        add(Triple(R.drawable.ic_schedule, stringResource(R.string.budget_detail_rule_cycle), "${stringResource(budget.period.labelRes())} · $resetSummary ($cycleWindowText)"))
        add(Triple(R.drawable.ic_calendar_today, stringResource(R.string.budget_detail_rule_start_date), startDateText))
        add(Triple(R.drawable.ic_category, stringResource(R.string.budget_detail_rule_scope), scopeValue))
        add(Triple(R.drawable.ic_autorenew, stringResource(R.string.budget_detail_rule_rollover), stringResource(if (budget.rolloverEnabled) R.string.budget_detail_rule_rollover_on else R.string.budget_detail_rule_rollover_off)))
        add(Triple(R.drawable.ic_notifications, stringResource(R.string.budget_detail_rule_alert), stringResource(R.string.budget_detail_rule_alert_value, budget.alertThresholdPercent)))
        if (budget.note.isNotBlank()) {
            add(Triple(R.drawable.ic_notes, stringResource(R.string.budget_detail_rule_note), budget.note))
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.sectionHeaderGap)) {
        Text(
            text = stringResource(R.string.budget_detail_rules_title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = spacing.sectionHeaderInset),
        )
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            rows.forEachIndexed { index, (iconRes, label, value) ->
                SegmentedListItem(
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = rows.size),
                    colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    contentPadding = spacing.listItemContentPadding,
                    leadingContent = {
                        Icon(painter = painterResource(iconRes), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    },
                    overlineContent = { Text(text = label, style = MaterialTheme.typography.labelMedium) },
                ) {
                    Text(text = value, style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"))
                }
            }
        }
    }
}

@Preview(name = "Detail - Light", showBackground = true)
@Preview(name = "Detail - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BudgetDetailScreenPreview() {
    val window = BudgetCycleWindow(
        startDate = LocalDate.of(2026, 12, 1),
        endDate = LocalDate.of(2026, 12, 31),
        totalDays = 31,
        elapsedDays = 18,
        remainingDays = 14,
        isCurrentCycle = true,
        isPastCycle = false,
        isFutureCycle = false,
    )
    val budget = Budget(
        id = 1,
        name = "Groceries",
        amount = BigDecimal("450"),
        period = BudgetPeriod.MONTHLY,
        rolloverEnabled = true,
        alertThresholdPercent = 80,
        note = "Weekly fresh produce & household staples",
        startDate = LocalDate.of(2026, 9, 1),
        createdAt = 0L,
        categories = listOf(TransactionCategory(1, "Groceries", TransactionType.EXPENSE)),
    )
    val eval = BudgetDetailEvaluation(
        summary = BudgetProgressSummary(
            budget = budget,
            window = window,
            baseLimit = BigDecimal("450"),
            rolloverAmount = BigDecimal("45"),
            effectiveLimit = BigDecimal("495"),
            spent = BigDecimal("265.00"),
            remaining = BigDecimal("230.00"),
            usageRatio = 0.535f,
            progressFraction = 0.535f,
            usagePercent = 54,
            dailySafeSpend = BigDecimal("16.42"),
            projectedSpend = BigDecimal("456.39"),
            projectedVariance = BigDecimal("38.61"),
            status = BudgetHealthStatus.ON_TRACK,
            transactionCount = 0,
        ),
        matchingTransactions = emptyList(),
    )

    ChremaTheme {
        Surface {
            BudgetDetailScreen(
                uiState = BudgetDetailUiState(
                    isLoading = false,
                    relativeCycleDelta = 0,
                    item = eval,
                ),
                adjustAmountState = rememberTextFieldState("450"),
                onNavigateBack = {},
                onEditBudget = {},
                onLogExpense = {},
                onTransactionClick = {},
                onPreviousCycle = {},
                onNextCycle = {},
                onOpenAdjustSheet = {},
                onDismissAdjustSheet = {},
                onApplyQuickDelta = {},
                onApplyMatchSpent = {},
                onConfirmAdjustLimit = {},
                onOpenDeleteDialog = {},
                onDismissDeleteDialog = {},
                onConfirmDelete = {},
            )
        }
    }
}
