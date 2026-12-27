package com.example.chrema.feature.budgets.list

import androidx.compose.runtime.Immutable
import com.example.chrema.feature.budgets.analytics.BudgetHealthFilter
import com.example.chrema.feature.budgets.analytics.BudgetProgressSummary
import com.example.chrema.feature.budgets.analytics.BudgetSortDirection
import com.example.chrema.feature.budgets.analytics.BudgetSortField
import com.example.chrema.feature.budgets.analytics.BudgetsOverviewSummary
import com.example.chrema.feature.budgets.analytics.UnbudgetedCategoryInsight
import java.time.YearMonth

@Immutable
data class BudgetsUiState(
    val isLoading: Boolean = true,
    val selectedMonth: YearMonth = YearMonth.now(),
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedFilter: BudgetHealthFilter = BudgetHealthFilter.ALL,
    val sortField: BudgetSortField = BudgetSortField.PRIORITY,
    val sortDirection: BudgetSortDirection = BudgetSortField.PRIORITY.defaultDirection,
    val overview: BudgetsOverviewSummary? = null,
    val hasBudgets: Boolean = false,
    val visibleBudgets: List<BudgetProgressSummary> = emptyList(),
    val unbudgetedInsights: List<UnbudgetedCategoryInsight> = emptyList(),
) {
    val isViewingCurrentMonth: Boolean
        get() = selectedMonth == currentMonth
}
