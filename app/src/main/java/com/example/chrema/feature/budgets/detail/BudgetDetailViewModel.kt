package com.example.chrema.feature.budgets.detail

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.data.repository.BudgetsRepository
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import com.example.chrema.feature.budgets.analytics.BudgetAnalyticsEngine
import com.example.chrema.feature.budgets.analytics.BudgetCycleCalculator
import com.example.chrema.feature.budgets.analytics.BudgetCycleHistoryEntry
import com.example.chrema.feature.budgets.analytics.BudgetDetailEvaluation
import com.example.chrema.feature.budgets.analytics.BudgetPacePoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth

@Immutable
data class BudgetDetailUiState(
    val isLoading: Boolean = true,
    val relativeCycleDelta: Int = 0,
    val item: BudgetDetailEvaluation? = null,
    val pacePoints: List<BudgetPacePoint> = emptyList(),
    val cycleHistory: List<BudgetCycleHistoryEntry> = emptyList(),
    val isAdjustSheetOpen: Boolean = false,
    val adjustAmountError: Boolean = false,
    val isSavingAdjustment: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
)

private data class BudgetDetailModalState(
    val isAdjustSheetOpen: Boolean = false,
    val adjustAmountError: Boolean = false,
    val isSavingAdjustment: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
)

private data class CycleDetailData(
    val relativeCycleDelta: Int,
    val item: BudgetDetailEvaluation?,
    val pacePoints: List<BudgetPacePoint>,
    val cycleHistory: List<BudgetCycleHistoryEntry>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetDetailViewModel(
    private val budgetId: Long,
    private val initialYearMonth: YearMonth,
    private val budgetsRepository: BudgetsRepository,
    transactionsRepository: TransactionsRepository,
) : ViewModel() {

    private val anchorToCurrentMonth: Boolean = initialYearMonth == YearMonth.now()
    private val cycleStepOffset = MutableStateFlow(0)
    private val modalState = MutableStateFlow(BudgetDetailModalState())

    val adjustAmountState: TextFieldState = TextFieldState()

    init {
        viewModelScope.launch {
            modalState
                .map { it.adjustAmountError }
                .distinctUntilChanged()
                .flatMapLatest { hasError ->
                    if (hasError) snapshotFlow { adjustAmountState.text.toString() }.drop(1) else emptyFlow()
                }
                .collect {
                    modalState.update { if (it.adjustAmountError) it.copy(adjustAmountError = false) else it }
                }
        }
    }

    private val cycleDetailFlow: Flow<CycleDetailData> = combine(
        budgetsRepository.observeBudget(budgetId),
        transactionsRepository.observeTransactions(),
        cycleStepOffset,
        BudgetCycleCalculator.observeToday(),
    ) { budget, transactions, offset, today ->
        val currentMonth = YearMonth.from(today)
        if (budget == null) {
            return@combine CycleDetailData(
                relativeCycleDelta = 0,
                item = null,
                pacePoints = emptyList(),
                cycleHistory = emptyList(),
            )
        }
        val anchorMonth = if (anchorToCurrentMonth) currentMonth else initialYearMonth
        val baseWindow = BudgetCycleCalculator.resolveCycleWindow(
            period = budget.period,
            resetDay = budget.resetDay,
            resetMonth = budget.resetMonth,
            selectedMonth = anchorMonth,
            today = today,
        )
        val targetWindow = BudgetCycleCalculator.shiftCycleWindow(
            period = budget.period,
            resetDay = budget.resetDay,
            resetMonth = budget.resetMonth,
            base = baseWindow,
            offset = offset,
            today = today,
        )
        val currentWindow = BudgetCycleCalculator.resolveCycleWindow(
            period = budget.period,
            resetDay = budget.resetDay,
            resetMonth = budget.resetMonth,
            selectedMonth = currentMonth,
            today = today,
        )
        val relativeCycleDelta = BudgetCycleCalculator.cycleOffsetBetween(
            period = budget.period,
            fromWindow = currentWindow,
            toWindow = targetWindow,
        )
        val expenseTransactions = transactions.filter { it.type == TransactionType.EXPENSE }
        val detail = BudgetAnalyticsEngine.evaluateBudgetDetail(
            budget = budget,
            expenseTransactions = expenseTransactions,
            window = targetWindow,
            today = today,
        )
        val pacePoints = BudgetAnalyticsEngine.buildDailyPaceSeries(
            summary = detail.summary,
            matchingTransactions = detail.matchingTransactions,
            today = today,
        )
        val history = BudgetAnalyticsEngine.buildCycleHistory(
            budget = budget,
            selectedWindow = detail.summary.window,
            expenseTransactions = expenseTransactions,
            today = today,
        )
        CycleDetailData(
            relativeCycleDelta = relativeCycleDelta,
            item = detail,
            pacePoints = pacePoints,
            cycleHistory = history,
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<BudgetDetailUiState> = combine(
        cycleDetailFlow,
        modalState,
    ) { detail, modals ->
        BudgetDetailUiState(
            isLoading = false,
            relativeCycleDelta = detail.relativeCycleDelta,
            item = detail.item,
            pacePoints = detail.pacePoints,
            cycleHistory = detail.cycleHistory,
            isAdjustSheetOpen = modals.isAdjustSheetOpen,
            adjustAmountError = modals.adjustAmountError,
            isSavingAdjustment = modals.isSavingAdjustment,
            isDeleteDialogOpen = modals.isDeleteDialogOpen,
            isDeleting = modals.isDeleting,
            isDeleted = modals.isDeleted,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = BudgetDetailUiState(),
    )

    fun onPreviousCycle() {
        cycleStepOffset.update { it - 1 }
    }

    fun onNextCycle() {
        cycleStepOffset.update { it + 1 }
    }

    fun onOpenAdjustSheet() {
        val currentLimit = uiState.value.item?.summary?.baseLimit ?: return
        adjustAmountState.setTextAndPlaceCursorAtEnd(currentLimit.stripTrailingZeros().toPlainString())
        modalState.update { it.copy(isAdjustSheetOpen = true, adjustAmountError = false) }
    }

    fun onDismissAdjustSheet() {
        modalState.update { if (it.isSavingAdjustment) it else it.copy(isAdjustSheetOpen = false) }
    }

    fun onApplyQuickDelta(multiplier: BigDecimal) {
        val parsed = parseCurrencyInput(adjustAmountState.text.toString())
            ?: uiState.value.item?.summary?.baseLimit
            ?: return
        val adjusted = parsed
            .multiply(multiplier)
            .setScale(2, RoundingMode.HALF_UP)
            .coerceAtLeast(BigDecimal.ONE)
        adjustAmountState.setTextAndPlaceCursorAtEnd(adjusted.stripTrailingZeros().toPlainString())
    }

    fun onApplyMatchSpent() {
        val spent = uiState.value.item?.summary?.spent ?: return
        if (spent <= BigDecimal.ZERO) return
        adjustAmountState.setTextAndPlaceCursorAtEnd(spent.stripTrailingZeros().toPlainString())
    }

    fun onConfirmAdjustLimit() {
        if (modalState.value.isSavingAdjustment) return
        val parsed = parseCurrencyInput(adjustAmountState.text.toString())
        if ((parsed == null) || (parsed <= BigDecimal.ZERO)) {
            modalState.update { it.copy(adjustAmountError = true) }
            return
        }
        viewModelScope.launch {
            modalState.update { it.copy(isSavingAdjustment = true) }
            var saved = false
            try {
                budgetsRepository.updateBudgetAmount(budgetId = budgetId, amount = parsed)
                saved = true
            } finally {
                modalState.update {
                    it.copy(
                        isSavingAdjustment = false,
                        isAdjustSheetOpen = if (saved) false else it.isAdjustSheetOpen,
                    )
                }
            }
        }
    }

    fun onOpenDeleteDialog() {
        modalState.update { it.copy(isDeleteDialogOpen = true) }
    }

    fun onDismissDeleteDialog() {
        modalState.update { if (it.isDeleting) it else it.copy(isDeleteDialogOpen = false) }
    }

    fun onConfirmDelete() {
        if (modalState.value.isDeleting) return
        viewModelScope.launch {
            modalState.update { it.copy(isDeleting = true) }
            var deleted = false
            try {
                budgetsRepository.deleteBudget(budgetId)
                deleted = true
            } finally {
                modalState.update {
                    it.copy(
                        isDeleting = false,
                        isDeleteDialogOpen = if (deleted) false else it.isDeleteDialogOpen,
                        isDeleted = deleted || it.isDeleted,
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            budgetId: Long,
            yearMonthIso: String?,
        ): ViewModelProvider.Factory = chremaViewModelFactory { container ->
            val initialMonth = yearMonthIso?.let {
                runCatching { YearMonth.parse(it) }.getOrNull()
            } ?: YearMonth.now()
            BudgetDetailViewModel(
                budgetId = budgetId,
                initialYearMonth = initialMonth,
                budgetsRepository = container.budgetsRepository,
                transactionsRepository = container.transactionsRepository,
            )
        }
    }
}
