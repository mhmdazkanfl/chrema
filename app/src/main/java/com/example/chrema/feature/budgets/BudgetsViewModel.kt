package com.example.chrema.feature.budgets

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chrema.ChremaApplication
import com.example.chrema.data.repository.Budget
import com.example.chrema.data.repository.BudgetsRepository
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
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
    val allBudgets: List<BudgetProgressItem> = emptyList(),
    val visibleBudgets: List<BudgetProgressItem> = emptyList(),
    val unbudgetedInsights: List<UnbudgetedCategoryInsight> = emptyList(),
) {
    val hasBudgets: Boolean
        get() = allBudgets.isNotEmpty()

    val isViewingCurrentMonth: Boolean
        get() = selectedMonth == currentMonth
}

private data class BudgetsControlState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedFilter: BudgetHealthFilter = BudgetHealthFilter.ALL,
    val sortField: BudgetSortField = BudgetSortField.PRIORITY,
    val sortDirection: BudgetSortDirection = BudgetSortField.PRIORITY.defaultDirection,
)

class BudgetsViewModel(
    budgetsRepository: BudgetsRepository,
    transactionsRepository: TransactionsRepository,
) : ViewModel() {

    private val controlState = MutableStateFlow(BudgetsControlState())

    val uiState: StateFlow<BudgetsUiState> = combine(
        budgetsRepository.observeBudgets(),
        transactionsRepository.observeTransactions(),
        controlState,
    ) { budgets, transactions, controls ->
        buildUiState(
            budgets = budgets,
            transactions = transactions,
            controls = controls,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = BudgetsUiState(),
    )

    fun onPreviousMonth() {
        controlState.update { current ->
            current.copy(selectedMonth = current.selectedMonth.minusMonths(1))
        }
    }

    fun onNextMonth() {
        controlState.update { current ->
            current.copy(selectedMonth = current.selectedMonth.plusMonths(1))
        }
    }

    fun onJumpToCurrentMonth() {
        controlState.update { current ->
            current.copy(selectedMonth = YearMonth.now())
        }
    }

    fun onSelectFilter(filter: BudgetHealthFilter) {
        controlState.update { current ->
            current.copy(selectedFilter = filter)
        }
    }

    fun onSelectSortField(field: BudgetSortField) {
        controlState.update { current ->
            if (current.sortField == field) {
                current
            } else {
                current.copy(
                    sortField = field,
                    sortDirection = field.defaultDirection,
                )
            }
        }
    }

    fun onToggleSortDirection() {
        controlState.update { current ->
            current.copy(sortDirection = current.sortDirection.toggled())
        }
    }

    private fun buildUiState(
        budgets: List<Budget>,
        transactions: List<TransactionRecord>,
        controls: BudgetsControlState,
    ): BudgetsUiState {
        val today = LocalDate.now()
        val currentMonth = YearMonth.from(today)
        val expenseTransactions = transactions.filter { it.type == TransactionType.EXPENSE }

        val evaluated = budgets.map { budget ->
            BudgetAnalyticsEngine.evaluateBudget(
                budget = budget,
                expenseTransactions = expenseTransactions,
                selectedMonth = controls.selectedMonth,
                today = today,
            )
        }

        val sorted = sortItems(
            items = evaluated,
            sortField = controls.sortField,
            sortDirection = controls.sortDirection,
        )
        val filtered = filterItems(items = sorted, filter = controls.selectedFilter)

        val overview = if (evaluated.isNotEmpty()) {
            BudgetAnalyticsEngine.buildOverviewSummary(
                items = evaluated,
                expenseTransactions = expenseTransactions,
                selectedMonth = controls.selectedMonth,
                today = today,
            )
        } else {
            null
        }

        val unbudgeted = BudgetAnalyticsEngine.findUnbudgetedInsights(
            budgets = budgets,
            expenseTransactions = expenseTransactions,
            selectedMonth = controls.selectedMonth,
        )

        return BudgetsUiState(
            isLoading = false,
            selectedMonth = controls.selectedMonth,
            currentMonth = currentMonth,
            selectedFilter = controls.selectedFilter,
            sortField = controls.sortField,
            sortDirection = controls.sortDirection,
            overview = overview,
            allBudgets = sorted,
            visibleBudgets = filtered,
            unbudgetedInsights = unbudgeted,
        )
    }

    private fun filterItems(
        items: List<BudgetProgressItem>,
        filter: BudgetHealthFilter,
    ): List<BudgetProgressItem> = when (filter) {
        BudgetHealthFilter.ALL -> items
        BudgetHealthFilter.OVER_BUDGET -> items.filter { it.status == BudgetHealthStatus.OVER_BUDGET }
        BudgetHealthFilter.ATTENTION -> items.filter {
            (it.status == BudgetHealthStatus.NEAR_LIMIT) || (it.status == BudgetHealthStatus.PACING_FAST)
        }

        BudgetHealthFilter.ON_TRACK -> items.filter { it.status == BudgetHealthStatus.ON_TRACK }
    }

    private fun sortItems(
        items: List<BudgetProgressItem>,
        sortField: BudgetSortField,
        sortDirection: BudgetSortDirection,
    ): List<BudgetProgressItem> = when (sortField) {
        BudgetSortField.PRIORITY -> when (sortDirection) {
            BudgetSortDirection.DESCENDING -> items.sortedWith(
                compareBy<BudgetProgressItem> { it.status.severityRank }
                    .thenByDescending { it.usageRatio }
                    .thenBy { it.budget.name.lowercase() },
            )

            BudgetSortDirection.ASCENDING -> items.sortedWith(
                compareByDescending<BudgetProgressItem> { it.status.severityRank }
                    .thenBy { it.usageRatio }
                    .thenBy { it.budget.name.lowercase() },
            )
        }

        BudgetSortField.USAGE -> when (sortDirection) {
            BudgetSortDirection.DESCENDING -> items.sortedWith(
                compareByDescending<BudgetProgressItem> { it.usageRatio }
                    .thenByDescending { it.spent }
                    .thenBy { it.budget.name.lowercase() },
            )

            BudgetSortDirection.ASCENDING -> items.sortedWith(
                compareBy<BudgetProgressItem> { it.usageRatio }
                    .thenBy { it.spent }
                    .thenBy { it.budget.name.lowercase() },
            )
        }

        BudgetSortField.SPENT -> when (sortDirection) {
            BudgetSortDirection.DESCENDING -> items.sortedWith(
                compareByDescending<BudgetProgressItem> { it.spent }
                    .thenByDescending { it.usageRatio }
                    .thenBy { it.budget.name.lowercase() },
            )

            BudgetSortDirection.ASCENDING -> items.sortedWith(
                compareBy<BudgetProgressItem> { it.spent }
                    .thenBy { it.usageRatio }
                    .thenBy { it.budget.name.lowercase() },
            )
        }

        BudgetSortField.REMAINING -> when (sortDirection) {
            BudgetSortDirection.ASCENDING -> items.sortedWith(
                compareBy<BudgetProgressItem> { it.remaining }
                    .thenByDescending { it.usageRatio }
                    .thenBy { it.budget.name.lowercase() },
            )

            BudgetSortDirection.DESCENDING -> items.sortedWith(
                compareByDescending<BudgetProgressItem> { it.remaining }
                    .thenBy { it.usageRatio }
                    .thenBy { it.budget.name.lowercase() },
            )
        }

        BudgetSortField.NAME -> when (sortDirection) {
            BudgetSortDirection.ASCENDING -> items.sortedBy { it.budget.name.lowercase() }
            BudgetSortDirection.DESCENDING -> items.sortedByDescending { it.budget.name.lowercase() }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY],
                ) as ChremaApplication
                BudgetsViewModel(
                    budgetsRepository = application.appContainer.budgetsRepository,
                    transactionsRepository = application.appContainer.transactionsRepository,
                )
            }
        }
    }
}
