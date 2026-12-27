package com.example.chrema.feature.budgets

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chrema.ChremaApplication
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.data.repository.BudgetsRepository
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

@Immutable
data class BudgetDetailUiState(
    val isLoading: Boolean = true,
    val selectedMonth: YearMonth = YearMonth.now(),
    val currentMonth: YearMonth = YearMonth.now(),
    val item: BudgetProgressItem? = null,
    val pacePoints: List<BudgetPacePoint> = emptyList(),
    val cycleHistory: List<BudgetCycleHistoryEntry> = emptyList(),
    val isAdjustSheetOpen: Boolean = false,
    val adjustAmountError: Boolean = false,
    val isSavingAdjustment: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
)

private data class BudgetDetailControlState(
    val selectedMonth: YearMonth,
    val isAdjustSheetOpen: Boolean = false,
    val adjustAmountError: Boolean = false,
    val isSavingAdjustment: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
)

class BudgetDetailViewModel(
    private val budgetId: Long,
    initialYearMonth: YearMonth,
    private val budgetsRepository: BudgetsRepository,
    transactionsRepository: TransactionsRepository,
) : ViewModel() {

    private val controls = MutableStateFlow(
        BudgetDetailControlState(selectedMonth = initialYearMonth),
    )

    val adjustAmountState: TextFieldState = TextFieldState()

    init {
        viewModelScope.launch {
            snapshotFlow { adjustAmountState.text.toString() }
                .drop(1)
                .collect {
                    if (controls.value.adjustAmountError) {
                        controls.update { it.copy(adjustAmountError = false) }
                    }
                }
        }
    }

    val uiState: StateFlow<BudgetDetailUiState> = combine(
        budgetsRepository.observeBudget(budgetId),
        transactionsRepository.observeTransactions(),
        controls,
    ) { budget, transactions, (
            selectedMonth,
            isAdjustSheetOpen,
            adjustAmountError,
            isSavingAdjustment,
            isDeleteDialogOpen,
            isDeleting,
            isDeleted,
        ) ->
        val today = LocalDate.now()
        val currentMonth = YearMonth.from(today)
        if (budget == null) {
            return@combine BudgetDetailUiState(
                isLoading = false,
                selectedMonth = selectedMonth,
                currentMonth = currentMonth,
                isDeleteDialogOpen = isDeleteDialogOpen,
                isDeleting = isDeleting,
                isDeleted = isDeleted,
            )
        }

        val expenseTransactions = transactions.filter { it.type == TransactionType.EXPENSE }
        val item = BudgetAnalyticsEngine.evaluateBudget(
            budget = budget,
            expenseTransactions = expenseTransactions,
            selectedMonth = selectedMonth,
            today = today,
        )
        val pacePoints = BudgetAnalyticsEngine.buildDailyPaceSeries(
            item = item,
            today = today,
        )
        val history = BudgetAnalyticsEngine.buildCycleHistory(
            budget = budget,
            selectedWindow = item.window,
            expenseTransactions = expenseTransactions,
            today = today,
        )

        BudgetDetailUiState(
            isLoading = false,
            selectedMonth = selectedMonth,
            currentMonth = currentMonth,
            item = item,
            pacePoints = pacePoints,
            cycleHistory = history,
            isAdjustSheetOpen = isAdjustSheetOpen,
            adjustAmountError = adjustAmountError,
            isSavingAdjustment = isSavingAdjustment,
            isDeleteDialogOpen = isDeleteDialogOpen,
            isDeleting = isDeleting,
            isDeleted = isDeleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = BudgetDetailUiState(selectedMonth = initialYearMonth),
    )

    fun onPreviousMonth() {
        controls.update { it.copy(selectedMonth = it.selectedMonth.minusMonths(1)) }
    }

    fun onNextMonth() {
        controls.update { it.copy(selectedMonth = it.selectedMonth.plusMonths(1)) }
    }

    fun onOpenAdjustSheet() {
        val currentLimit = uiState.value.item?.baseLimit ?: return
        adjustAmountState.setTextAndPlaceCursorAtEnd(
            currentLimit.stripTrailingZeros().toPlainString(),
        )
        controls.update {
            it.copy(
                isAdjustSheetOpen = true,
                adjustAmountError = false,
            )
        }
    }

    fun onDismissAdjustSheet() {
        controls.update {
            if (it.isSavingAdjustment) it else it.copy(isAdjustSheetOpen = false)
        }
    }

    fun onApplyQuickDelta(multiplier: BigDecimal) {
        val parsed = parseCurrencyInput(adjustAmountState.text.toString())
            ?: uiState.value.item?.baseLimit
            ?: return
        val adjusted = parsed
            .multiply(multiplier)
            .setScale(2, RoundingMode.HALF_UP)
            .coerceAtLeast(BigDecimal.ONE)
        adjustAmountState.setTextAndPlaceCursorAtEnd(
            adjusted.stripTrailingZeros().toPlainString(),
        )
    }

    fun onApplyMatchSpent() {
        val spent = uiState.value.item?.spent ?: return
        if (spent <= BigDecimal.ZERO) return
        adjustAmountState.setTextAndPlaceCursorAtEnd(
            spent.stripTrailingZeros().toPlainString(),
        )
    }

    fun onConfirmAdjustLimit() {
        if (controls.value.isSavingAdjustment) return
        val parsed = parseCurrencyInput(adjustAmountState.text.toString())
        if ((parsed == null) || (parsed <= BigDecimal.ZERO)) {
            controls.update { it.copy(adjustAmountError = true) }
            return
        }
        controls.update { it.copy(isSavingAdjustment = true) }
        viewModelScope.launch {
            budgetsRepository.updateBudgetAmount(budgetId = budgetId, amount = parsed)
            controls.update {
                it.copy(
                    isSavingAdjustment = false,
                    isAdjustSheetOpen = false,
                )
            }
        }
    }

    fun onOpenDeleteDialog() {
        controls.update { it.copy(isDeleteDialogOpen = true) }
    }

    fun onDismissDeleteDialog() {
        controls.update {
            if (it.isDeleting) it else it.copy(isDeleteDialogOpen = false)
        }
    }

    fun onConfirmDelete() {
        if (controls.value.isDeleting) return
        controls.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            budgetsRepository.deleteBudget(budgetId)
            controls.update {
                it.copy(
                    isDeleting = false,
                    isDeleteDialogOpen = false,
                    isDeleted = true,
                )
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(
            budgetId: Long,
            yearMonthIso: String?,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY],
                ) as ChremaApplication
                val initialMonth = yearMonthIso?.let {
                    runCatching { YearMonth.parse(it) }.getOrNull()
                } ?: YearMonth.now()
                BudgetDetailViewModel(
                    budgetId = budgetId,
                    initialYearMonth = initialMonth,
                    budgetsRepository = application.appContainer.budgetsRepository,
                    transactionsRepository = application.appContainer.transactionsRepository,
                )
            }
        }
    }
}
