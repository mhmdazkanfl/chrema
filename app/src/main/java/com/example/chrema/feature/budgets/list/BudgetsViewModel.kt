package com.example.chrema.feature.budgets.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.data.repository.BudgetsRepository
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import com.example.chrema.feature.budgets.analytics.BudgetAnalyticsEngine
import com.example.chrema.feature.budgets.analytics.BudgetCycleCalculator
import com.example.chrema.feature.budgets.analytics.BudgetHealthFilter
import com.example.chrema.feature.budgets.analytics.BudgetHealthStatus
import com.example.chrema.feature.budgets.analytics.BudgetProgressSummary
import com.example.chrema.feature.budgets.analytics.BudgetSortDirection
import com.example.chrema.feature.budgets.analytics.BudgetSortField
import com.example.chrema.feature.budgets.analytics.BudgetsOverviewSummary
import com.example.chrema.feature.budgets.analytics.UnbudgetedCategoryInsight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.YearMonth

private data class BudgetsFilterAndSortState(
    val selectedFilter: BudgetHealthFilter = BudgetHealthFilter.ALL,
    val sortField: BudgetSortField = BudgetSortField.PRIORITY,
    val sortDirection: BudgetSortDirection = BudgetSortField.PRIORITY.defaultDirection,
)

private data class MonthEvaluatedBudgets(
    val selectedMonth: YearMonth,
    val currentMonth: YearMonth,
    val evaluated: List<BudgetProgressSummary>,
    val overview: BudgetsOverviewSummary?,
    val unbudgetedInsights: List<UnbudgetedCategoryInsight>,
)

class BudgetsViewModel(
    budgetsRepository: BudgetsRepository,
    transactionsRepository: TransactionsRepository,
) : ViewModel() {

    private val initialMonth = YearMonth.now()
    private val selectedMonth = MutableStateFlow(initialMonth)
    private val filterAndSort = MutableStateFlow(BudgetsFilterAndSortState())

    private val monthEvaluatedFlow: Flow<MonthEvaluatedBudgets> = combine(
        budgetsRepository.observeBudgets(),
        transactionsRepository.observeTransactions(),
        selectedMonth,
        BudgetCycleCalculator.observeToday(),
    ) { budgets, transactions, month, today ->
        val currentMonth = YearMonth.from(today)
        val expenseTransactions = transactions.filter { it.type == TransactionType.EXPENSE }
        val evaluated = budgets.map { budget ->
            BudgetAnalyticsEngine.evaluateBudgetSummary(
                budget = budget,
                expenseTransactions = expenseTransactions,
                selectedMonth = month,
                today = today,
            )
        }
        val overview = if (evaluated.isNotEmpty()) {
            BudgetAnalyticsEngine.buildOverviewSummary(
                summaries = evaluated,
                expenseTransactions = expenseTransactions,
                selectedMonth = month,
                today = today,
            )
        } else {
            null
        }
        val unbudgeted = BudgetAnalyticsEngine.findUnbudgetedInsights(
            budgets = budgets,
            expenseTransactions = expenseTransactions,
            selectedMonth = month,
        )
        MonthEvaluatedBudgets(
            selectedMonth = month,
            currentMonth = currentMonth,
            evaluated = evaluated,
            overview = overview,
            unbudgetedInsights = unbudgeted,
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<BudgetsUiState> = combine(
        monthEvaluatedFlow,
        filterAndSort,
    ) { monthState, controls ->
        val sorted = sortItems(monthState.evaluated, controls.sortField, controls.sortDirection)
        val filtered = filterItems(sorted, controls.selectedFilter)
        BudgetsUiState(
            isLoading = false,
            selectedMonth = monthState.selectedMonth,
            currentMonth = monthState.currentMonth,
            selectedFilter = controls.selectedFilter,
            sortField = controls.sortField,
            sortDirection = controls.sortDirection,
            overview = monthState.overview,
            hasBudgets = monthState.evaluated.isNotEmpty(),
            visibleBudgets = filtered,
            unbudgetedInsights = monthState.unbudgetedInsights,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = BudgetsUiState(selectedMonth = initialMonth, currentMonth = initialMonth),
    )

    fun onPreviousMonth() {
        selectedMonth.update { it.minusMonths(1) }
    }

    fun onNextMonth() {
        selectedMonth.update { it.plusMonths(1) }
    }

    fun onJumpToCurrentMonth() {
        selectedMonth.value = YearMonth.now()
    }

    fun onSelectFilter(filter: BudgetHealthFilter) {
        filterAndSort.update { it.copy(selectedFilter = filter) }
    }

    fun onSelectSortField(field: BudgetSortField) {
        filterAndSort.update { current ->
            if (current.sortField == field) {
                current
            } else {
                current.copy(sortField = field, sortDirection = field.defaultDirection)
            }
        }
    }

    fun onToggleSortDirection() {
        filterAndSort.update { current ->
            current.copy(sortDirection = current.sortDirection.toggled())
        }
    }

    private fun filterItems(
        items: List<BudgetProgressSummary>,
        filter: BudgetHealthFilter,
    ): List<BudgetProgressSummary> = when (filter) {
        BudgetHealthFilter.ALL -> items
        BudgetHealthFilter.OVER_BUDGET -> items.filter { it.status == BudgetHealthStatus.OVER_BUDGET }
        BudgetHealthFilter.ATTENTION -> items.filter {
            (it.status == BudgetHealthStatus.NEAR_LIMIT) || (it.status == BudgetHealthStatus.PACING_FAST)
        }
        BudgetHealthFilter.ON_TRACK -> items.filter { it.status == BudgetHealthStatus.ON_TRACK }
    }

    private fun sortItems(
        items: List<BudgetProgressSummary>,
        sortField: BudgetSortField,
        sortDirection: BudgetSortDirection,
    ): List<BudgetProgressSummary> {
        val comparator: Comparator<BudgetProgressSummary> = when (sortField) {
            BudgetSortField.PRIORITY -> if (sortDirection == BudgetSortDirection.DESCENDING) {
                compareBy<BudgetProgressSummary> { it.status.severityRank }
                    .thenByDescending { it.usageRatio }
                    .thenBy { it.budget.name.lowercase() }
            } else {
                compareByDescending<BudgetProgressSummary> { it.status.severityRank }
                    .thenBy { it.usageRatio }
                    .thenBy { it.budget.name.lowercase() }
            }

            BudgetSortField.USAGE -> if (sortDirection == BudgetSortDirection.DESCENDING) {
                compareByDescending<BudgetProgressSummary> { it.usageRatio }
                    .thenByDescending { it.spent }
                    .thenBy { it.budget.name.lowercase() }
            } else {
                compareBy<BudgetProgressSummary> { it.usageRatio }
                    .thenBy { it.spent }
                    .thenBy { it.budget.name.lowercase() }
            }

            BudgetSortField.SPENT -> if (sortDirection == BudgetSortDirection.DESCENDING) {
                compareByDescending<BudgetProgressSummary> { it.spent }
                    .thenByDescending { it.usageRatio }
                    .thenBy { it.budget.name.lowercase() }
            } else {
                compareBy<BudgetProgressSummary> { it.spent }
                    .thenBy { it.usageRatio }
                    .thenBy { it.budget.name.lowercase() }
            }

            BudgetSortField.REMAINING -> if (sortDirection == BudgetSortDirection.ASCENDING) {
                compareBy<BudgetProgressSummary> { it.remaining }
                    .thenByDescending { it.usageRatio }
                    .thenBy { it.budget.name.lowercase() }
            } else {
                compareByDescending<BudgetProgressSummary> { it.remaining }
                    .thenBy { it.usageRatio }
                    .thenBy { it.budget.name.lowercase() }
            }

            BudgetSortField.NAME -> if (sortDirection == BudgetSortDirection.ASCENDING) {
                compareBy { it.budget.name.lowercase() }
            } else {
                compareByDescending { it.budget.name.lowercase() }
            }
        }
        return items.sortedWith(comparator)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = chremaViewModelFactory { container ->
            BudgetsViewModel(
                budgetsRepository = container.budgetsRepository,
                transactionsRepository = container.transactionsRepository,
            )
        }
    }
}
