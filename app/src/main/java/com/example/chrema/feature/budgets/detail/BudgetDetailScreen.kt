package com.example.chrema.feature.budgets.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.feature.budgets.analytics.BudgetCycleWindow
import com.example.chrema.feature.budgets.components.BudgetCycleHistoryCard
import com.example.chrema.feature.budgets.components.BudgetPaceChartCard
import com.example.chrema.feature.budgets.components.formatCycleStepperHeader
import com.example.chrema.feature.budgets.components.formatCycleWindowCompact
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaDeleteConfirmDialog
import com.example.chrema.ui.components.ChremaPeriodStepperHeader
import com.example.chrema.ui.components.ChremaTransactionRow
import com.example.chrema.ui.components.TransactionRowSubtitleMode
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal

@Immutable
private data class CycleStepperState(
    val window: BudgetCycleWindow,
    val relativeDelta: Int,
) : Comparable<CycleStepperState> {
    override fun compareTo(other: CycleStepperState): Int = window.startDate.compareTo(other.window.startDate)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BudgetDetailScreen(
    uiState: BudgetDetailUiState,
    adjustAmountState: TextFieldState,
    onNavigateBack: () -> Unit,
    onEditBudget: () -> Unit,
    onLogExpense: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onPreviousCycle: () -> Unit,
    onNextCycle: () -> Unit,
    onOpenAdjustSheet: () -> Unit,
    onDismissAdjustSheet: () -> Unit,
    onApplyQuickDelta: (BigDecimal) -> Unit,
    onApplyMatchSpent: () -> Unit,
    onConfirmAdjustLimit: () -> Unit,
    onOpenDeleteDialog: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val isScrolled by listState.rememberIsScrolledState()
    val locale = rememberAppLocale()
    val detail = uiState.item
    val summary = detail?.summary

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = summary?.budget?.name ?: stringResource(R.string.budget_detail_title),
            subtitle = summary?.let { s ->
                remember(s.budget.period, s.window, locale, s.budget.resetDay, s.budget.resetMonth) {
                    formatCycleWindowCompact(s.budget.period, s.window, locale, s.budget.resetDay, s.budget.resetMonth)
                }
            },
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
            actions = {
                if (summary != null) {
                    IconButton(onClick = onEditBudget, shapes = IconButtonDefaults.shapes()) {
                        Icon(painter = painterResource(R.drawable.ic_edit), contentDescription = stringResource(R.string.budget_detail_edit))
                    }
                    IconButton(
                        onClick = onOpenDeleteDialog,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.padding(end = spacing.xs),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.budget_detail_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
        )

        when {
            uiState.isLoading -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    LoadingIndicator()
                }
            }

            summary == null -> {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(spacing.screenHorizontal),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.budget_detail_not_found),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                val transactions = detail.matchingTransactions
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        top = spacing.sm,
                        bottom = spacing.screenBottom,
                    ),
                ) {
                    item(key = "cycle_stepper", contentType = "cycle_stepper") {
                        val stepperState = remember(summary.window, uiState.relativeCycleDelta) {
                            CycleStepperState(
                                window = summary.window,
                                relativeDelta = uiState.relativeCycleDelta,
                            )
                        }
                        ChremaPeriodStepperHeader(
                            selectedPeriod = stepperState,
                            periodLabelProvider = { state ->
                                formatCycleStepperHeader(
                                    period = summary.budget.period,
                                    window = state.window,
                                    locale = locale,
                                    resetDay = summary.budget.resetDay,
                                    resetMonth = summary.budget.resetMonth,
                                )
                            },
                            relativeLabelProvider = { state ->
                                formatRelativeCycleLabel(
                                    period = summary.budget.period,
                                    resetDay = summary.budget.resetDay,
                                    resetMonth = summary.budget.resetMonth,
                                    delta = state.relativeDelta,
                                )
                            },
                            isCurrentPeriod = { state -> state.window.isCurrentCycle },
                            previousLabel = stringResource(R.string.budgets_previous_cycle),
                            nextLabel = stringResource(R.string.budgets_next_cycle),
                            onPrevious = onPreviousCycle,
                            onNext = onNextCycle,
                            modifier = Modifier.padding(bottom = spacing.sectionGap),
                        )
                    }

                    item(key = "detail_hero", contentType = "hero_card") {
                        BudgetDetailHeroCard(
                            summary = summary,
                            locale = locale,
                            modifier = Modifier.padding(bottom = spacing.sectionGap),
                        )
                    }

                    item(key = "detail_actions", contentType = "action_group") {
                        BudgetDetailActionGroup(
                            onLogExpense = onLogExpense,
                            onOpenAdjustSheet = onOpenAdjustSheet,
                            modifier = Modifier.padding(bottom = spacing.sectionGap),
                        )
                    }

                    item(key = "pace_chart", contentType = "pace_chart") {
                        BudgetPaceChartCard(
                            points = uiState.pacePoints,
                            window = summary.window,
                            effectiveLimit = summary.effectiveLimit,
                            projectedSpend = summary.projectedSpend,
                            status = summary.status,
                            locale = locale,
                            modifier = Modifier.padding(bottom = spacing.sectionGap),
                        )
                    }

                    if (uiState.cycleHistory.isNotEmpty()) {
                        item(key = "cycle_history", contentType = "history_chart") {
                            BudgetCycleHistoryCard(
                                period = summary.budget.period,
                                history = uiState.cycleHistory,
                                locale = locale,
                                modifier = Modifier.padding(bottom = spacing.sectionGap),
                            )
                        }
                    }

                    item(key = "budget_rules", contentType = "rules_section") {
                        BudgetRulesSection(
                            summary = summary,
                            locale = locale,
                            modifier = Modifier.padding(bottom = spacing.sectionGap),
                        )
                    }

                    item(key = "transactions_header", contentType = "section_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.sectionHeaderInset)
                                .padding(bottom = spacing.sectionHeaderGap),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.budget_detail_transactions_title),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = pluralStringResource(R.plurals.budgets_card_tx_count, transactions.size, transactions.size),
                                style = MaterialTheme.typography.labelMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (transactions.isEmpty()) {
                        item(key = "transactions_empty", contentType = "empty_state") {
                            ChremaEmptyState(
                                iconRes = R.drawable.ic_transactions_outlined,
                                title = stringResource(R.string.budget_detail_transactions_empty_title),
                                description = stringResource(R.string.budget_detail_transactions_empty_subtitle),
                                size = ChremaEmptyStateSize.Compact,
                                colors = ChremaEmptyStateDefaults.secondaryColors(),
                                badgePolygons = ChremaEmptyStateDefaults.SecondaryPolygons,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = transactions,
                            key = { _, tx -> "budget_tx_${tx.id}" },
                            contentType = { _, _ -> "transaction_row" },
                        ) { index, transaction ->
                            ChremaTransactionRow(
                                transaction = transaction,
                                shapes = ListItemDefaults.segmentedShapes(index = index, count = transactions.size),
                                locale = locale,
                                subtitleMode = TransactionRowSubtitleMode.DATE_AND_ACCOUNT,
                                onClick = { onTransactionClick(transaction.id) },
                                modifier = Modifier
                                    .animateItem()
                                    .padding(
                                        bottom = if (index == transactions.lastIndex) spacing.none else ListItemDefaults.SegmentedGap,
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.isAdjustSheetOpen && (summary != null)) {
        QuickAdjustLimitBottomSheet(
            budgetName = summary.budget.name,
            spent = summary.spent,
            amountState = adjustAmountState,
            hasError = uiState.adjustAmountError,
            isSaving = uiState.isSavingAdjustment,
            locale = locale,
            onApplyQuickDelta = onApplyQuickDelta,
            onApplyMatchSpent = onApplyMatchSpent,
            onConfirm = onConfirmAdjustLimit,
            onDismissRequest = onDismissAdjustSheet,
        )
    }

    if (uiState.isDeleteDialogOpen) {
        ChremaDeleteConfirmDialog(
            title = stringResource(R.string.budget_delete_dialog_title),
            message = stringResource(R.string.budget_delete_dialog_message),
            isSubmitting = uiState.isDeleting,
            onDismissRequest = onDismissDeleteDialog,
            onConfirm = onConfirmDelete,
        )
    }
}

@Composable
private fun formatRelativeCycleLabel(
    period: BudgetPeriod,
    resetDay: Int,
    resetMonth: Int,
    delta: Int,
): String = when (period) {
    BudgetPeriod.DAILY -> when {
        delta == 0 -> stringResource(R.string.budgets_day_current)
        delta == -1 -> stringResource(R.string.budgets_day_previous)
        delta == 1 -> stringResource(R.string.budgets_day_next)
        delta < -1 -> pluralStringResource(R.plurals.budgets_days_ago, -delta, -delta)
        else -> pluralStringResource(R.plurals.budgets_days_ahead, delta, delta)
    }

    BudgetPeriod.WEEKLY -> when {
        delta == 0 -> stringResource(R.string.budgets_week_current)
        delta == -1 -> stringResource(R.string.budgets_week_previous)
        delta == 1 -> stringResource(R.string.budgets_week_next)
        delta < -1 -> pluralStringResource(R.plurals.budgets_weeks_ago, -delta, -delta)
        else -> pluralStringResource(R.plurals.budgets_weeks_ahead, delta, delta)
    }

    BudgetPeriod.MONTHLY -> if (resetDay <= 1) {
        when {
            delta == 0 -> stringResource(R.string.budgets_month_current)
            delta == -1 -> stringResource(R.string.budgets_month_previous)
            delta == 1 -> stringResource(R.string.budgets_month_next)
            delta < -1 -> pluralStringResource(R.plurals.budgets_months_ago, -delta, -delta)
            else -> pluralStringResource(R.plurals.budgets_months_ahead, delta, delta)
        }
    } else {
        when {
            delta == 0 -> stringResource(R.string.budgets_cycle_current)
            delta == -1 -> stringResource(R.string.budgets_cycle_previous)
            delta == 1 -> stringResource(R.string.budgets_cycle_next)
            delta < -1 -> pluralStringResource(R.plurals.budgets_cycles_ago, -delta, -delta)
            else -> pluralStringResource(R.plurals.budgets_cycles_ahead, delta, delta)
        }
    }

    BudgetPeriod.YEARLY -> if ((resetMonth <= 1) && (resetDay <= 1)) {
        when {
            delta == 0 -> stringResource(R.string.budgets_year_current)
            delta == -1 -> stringResource(R.string.budgets_year_previous)
            delta == 1 -> stringResource(R.string.budgets_year_next)
            delta < -1 -> pluralStringResource(R.plurals.budgets_years_ago, -delta, -delta)
            else -> pluralStringResource(R.plurals.budgets_years_ahead, delta, delta)
        }
    } else {
        when {
            delta == 0 -> stringResource(R.string.budgets_cycle_current)
            delta == -1 -> stringResource(R.string.budgets_cycle_previous)
            delta == 1 -> stringResource(R.string.budgets_cycle_next)
            delta < -1 -> pluralStringResource(R.plurals.budgets_cycles_ago, -delta, -delta)
            else -> pluralStringResource(R.plurals.budgets_cycles_ahead, delta, delta)
        }
    }
}
