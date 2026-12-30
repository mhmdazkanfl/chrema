package com.example.chrema.feature.budgets.form

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.repository.BudgetDraft
import com.example.chrema.data.repository.BudgetsRepository
import com.example.chrema.data.repository.CreateTransactionCategoryResult
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import com.example.chrema.data.repository.localDate
import com.example.chrema.feature.budgets.analytics.BudgetAnalyticsEngine
import com.example.chrema.feature.budgets.analytics.BudgetCycleCalculator
import com.example.chrema.ui.components.NameValidationError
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth

private data class AddBudgetFormState(
    val isLoadingBudget: Boolean = false,
    val period: BudgetPeriod = BudgetPeriod.MONTHLY,
    val weeklyResetDayOfWeek: Int = 1,
    val monthlyResetDay: Int = 1,
    val yearlyResetMonth: Int = 1,
    val yearlyResetDay: Int = 1,
    val startDate: LocalDate = LocalDate.now().withDayOfMonth(1),
    val hasCustomStartDate: Boolean = false,
    val isAllExpenses: Boolean = false,
    val selectedCategoryIds: Set<Long> = emptySet(),
    val rolloverEnabled: Boolean = false,
    val alertThresholdPercent: Int = 80,
    val hasCustomName: Boolean = false,
    val nameError: BudgetNameError? = null,
    val amountError: BudgetAmountError? = null,
    val scopeError: BudgetScopeError? = null,
    val isCreateCategoryDialogOpen: Boolean = false,
    val createCategoryError: NameValidationError? = null,
    val isCreatingCategory: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

private data class BudgetEstimateInput(
    val period: BudgetPeriod,
    val isAllExpenses: Boolean,
    val selectedCategoryIds: Set<Long>,
)

private data class BudgetSuggestions(
    val recentSpendEstimate: BigDecimal?,
    val suggestedAmounts: List<BigDecimal>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AddBudgetViewModel(
    private val budgetsRepository: BudgetsRepository,
    private val transactionsRepository: TransactionsRepository,
    private val editingBudgetId: Long? = null,
    initialCategoryId: Long? = null,
    initialAmountText: String? = null,
) : ViewModel() {

    private val isEditMode: Boolean = editingBudgetId != null
    private var lastProgrammaticName: String? = null

    private val formState = MutableStateFlow(
        AddBudgetFormState(
            isLoadingBudget = isEditMode,
            startDate = resolveCurrentCycleStartDate(
                period = BudgetPeriod.MONTHLY,
                weeklyResetDayOfWeek = 1,
                monthlyResetDay = 1,
                yearlyResetMonth = 1,
                yearlyResetDay = 1,
            ),
            hasCustomStartDate = isEditMode,
            isAllExpenses = false,
            selectedCategoryIds = initialCategoryId?.let(::setOf) ?: emptySet(),
            hasCustomName = isEditMode,
        ),
    )

    val nameState: TextFieldState = TextFieldState()
    val amountState: TextFieldState = TextFieldState(initialText = initialAmountText.orEmpty())
    val noteState: TextFieldState = TextFieldState()
    val newCategoryNameState: TextFieldState = TextFieldState()

    init {
        viewModelScope.launch {
            snapshotFlow { nameState.text.toString() }
                .drop(1)
                .collect { text ->
                    val isUserEdit = text != lastProgrammaticName
                    if (isUserEdit) {
                        lastProgrammaticName = null
                    }
                    formState.update { current ->
                        val nextHasCustom = if (isUserEdit) text.isNotBlank() else current.hasCustomName
                        val nextNameError = if (current.nameError != null) null else current.nameError
                        if (nextHasCustom == current.hasCustomName && nextNameError == current.nameError) {
                            current
                        } else {
                            current.copy(hasCustomName = nextHasCustom, nameError = nextNameError)
                        }
                    }
                }
        }
        observeAndClearError(amountState, { it.amountError != null }) { it.copy(amountError = null) }
        observeAndClearError(newCategoryNameState, { it.createCategoryError != null }) { it.copy(createCategoryError = null) }

        if (editingBudgetId != null) {
            viewModelScope.launch {
                val existing = try {
                    budgetsRepository.getBudget(editingBudgetId)
                } finally {
                    formState.update { current -> current.copy(isLoadingBudget = false) }
                }
                if (existing != null) {
                    setNameProgrammatically(existing.name)
                    amountState.setTextAndPlaceCursorAtEnd(existing.amount.stripTrailingZeros().toPlainString())
                    noteState.setTextAndPlaceCursorAtEnd(existing.note)
                    formState.update { current ->
                        current.copy(
                            period = existing.period,
                            weeklyResetDayOfWeek = if (existing.period == BudgetPeriod.WEEKLY) existing.resetDay.coerceIn(1, 7) else current.weeklyResetDayOfWeek,
                            monthlyResetDay = if (existing.period == BudgetPeriod.MONTHLY) existing.resetDay.coerceIn(1, 31) else current.monthlyResetDay,
                            yearlyResetMonth = if (existing.period == BudgetPeriod.YEARLY) existing.resetMonth.coerceIn(1, 12) else current.yearlyResetMonth,
                            yearlyResetDay = if (existing.period == BudgetPeriod.YEARLY) {
                                existing.resetDay.coerceIn(1, Month.of(existing.resetMonth.coerceIn(1, 12)).maxLength())
                            } else {
                                current.yearlyResetDay
                            },
                            startDate = existing.startDate,
                            hasCustomStartDate = true,
                            isAllExpenses = existing.isAllExpenses,
                            selectedCategoryIds = existing.categories.mapTo(linkedSetOf(), TransactionCategory::id),
                            rolloverEnabled = existing.rolloverEnabled,
                            alertThresholdPercent = existing.alertThresholdPercent,
                            hasCustomName = true,
                        )
                    }
                }
            }
        } else if (initialCategoryId != null) {
            viewModelScope.launch {
                val categories = transactionsRepository.observeCategories().first()
                val matched = categories.firstOrNull { it.id == initialCategoryId && it.type == TransactionType.EXPENSE }
                if (matched != null && nameState.text.isBlank()) {
                    setNameProgrammatically(matched.name)
                }
            }
        }
    }

    private val expenseCategoriesFlow: Flow<List<TransactionCategory>> =
        transactionsRepository.observeCategories()
            .map { categories ->
                categories
                    .asSequence()
                    .filter { it.type == TransactionType.EXPENSE }
                    .sortedBy { it.name.lowercase() }
                    .toList()
            }
            .flowOn(Dispatchers.Default)

    private val estimateInputFlow: Flow<BudgetEstimateInput> = formState
        .map { form ->
            BudgetEstimateInput(
                period = form.period,
                isAllExpenses = form.isAllExpenses,
                selectedCategoryIds = form.selectedCategoryIds,
            )
        }
        .distinctUntilChanged()

    private val suggestionsFlow: Flow<BudgetSuggestions> = combine(
        estimateInputFlow,
        transactionsRepository.observeTransactions(),
    ) { input, transactions ->
        val recentSpend = computeRecentCycleSpend(
            transactions = transactions,
            isAllExpenses = input.isAllExpenses,
            selectedCategoryIds = input.selectedCategoryIds,
            period = input.period,
        )
        BudgetSuggestions(
            recentSpendEstimate = recentSpend,
            suggestedAmounts = buildSuggestedAmounts(recentSpend, input.period),
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<AddBudgetUiState> = combine(
        formState,
        expenseCategoriesFlow,
        suggestionsFlow,
    ) { form, expenseCategories, suggestions ->
        AddBudgetUiState(
            isEditMode = isEditMode,
            isLoadingBudget = form.isLoadingBudget,
            period = form.period,
            weeklyResetDayOfWeek = form.weeklyResetDayOfWeek,
            monthlyResetDay = form.monthlyResetDay,
            yearlyResetMonth = form.yearlyResetMonth,
            yearlyResetDay = form.yearlyResetDay,
            startDate = form.startDate,
            isAllExpenses = form.isAllExpenses,
            selectedCategoryIds = form.selectedCategoryIds,
            availableCategories = expenseCategories,
            rolloverEnabled = form.rolloverEnabled,
            alertThresholdPercent = form.alertThresholdPercent,
            recentSpendEstimate = suggestions.recentSpendEstimate,
            suggestedAmounts = suggestions.suggestedAmounts,
            nameError = form.nameError,
            amountError = form.amountError,
            scopeError = form.scopeError,
            isCreateCategoryDialogOpen = form.isCreateCategoryDialogOpen,
            createCategoryError = form.createCategoryError,
            isCreatingCategory = form.isCreatingCategory,
            isSaving = form.isSaving,
            isSaved = form.isSaved,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = AddBudgetUiState(
            isEditMode = isEditMode,
            isLoadingBudget = isEditMode,
            startDate = formState.value.startDate,
            selectedCategoryIds = initialCategoryId?.let(::setOf) ?: emptySet(),
        ),
    )

    fun onPeriodSelected(period: BudgetPeriod) {
        updateSchedule { it.copy(period = period) }
    }

    fun onWeeklyResetDaySelected(dayOfWeek: Int) {
        updateSchedule { it.copy(weeklyResetDayOfWeek = dayOfWeek.coerceIn(1, 7)) }
    }

    fun onMonthlyResetDaySelected(dayOfMonth: Int) {
        updateSchedule { it.copy(monthlyResetDay = dayOfMonth.coerceIn(1, 31)) }
    }

    fun onYearlyResetDateSelected(month: Int, dayOfMonth: Int) {
        val safeMonth = month.coerceIn(1, 12)
        val maxDay = Month.of(safeMonth).maxLength()
        updateSchedule { it.copy(yearlyResetMonth = safeMonth, yearlyResetDay = dayOfMonth.coerceIn(1, maxDay)) }
    }

    fun onStartDateSelected(date: LocalDate) {
        formState.update { it.copy(startDate = date, hasCustomStartDate = true) }
    }

    fun onScopeModeSelected(allExpenses: Boolean) {
        formState.update { current ->
            current.copy(isAllExpenses = allExpenses, scopeError = null)
        }
    }

    fun onToggleCategory(category: TransactionCategory) {
        val current = formState.value
        val updatedIds = if (category.id in current.selectedCategoryIds) {
            current.selectedCategoryIds - category.id
        } else {
            current.selectedCategoryIds + category.id
        }
        formState.update { it.copy(isAllExpenses = false, selectedCategoryIds = updatedIds, scopeError = null) }
        if ((updatedIds.size == 1) && (nameState.text.isBlank() || !current.hasCustomName)) {
            uiState.value.availableCategories
                .firstOrNull { it.id == updatedIds.first() }
                ?.let { single -> setNameProgrammatically(single.name) }
        }
    }

    fun onApplySuggestedAmount(amount: BigDecimal) {
        amountState.setTextAndPlaceCursorAtEnd(amount.stripTrailingZeros().toPlainString())
    }

    fun onRolloverChanged(enabled: Boolean) {
        formState.update { it.copy(rolloverEnabled = enabled) }
    }

    fun onAlertThresholdChanged(percent: Int) {
        formState.update { it.copy(alertThresholdPercent = percent.coerceIn(50, 95)) }
    }

    fun onOpenCreateCategoryDialog() {
        newCategoryNameState.clearText()
        formState.update { it.copy(isCreateCategoryDialogOpen = true, createCategoryError = null) }
    }

    fun onDismissCreateCategoryDialog() {
        formState.update { if (it.isCreatingCategory) it else it.copy(isCreateCategoryDialogOpen = false) }
    }

    fun onConfirmCreateCategory() {
        if (formState.value.isCreatingCategory) return
        val name = newCategoryNameState.text.toString()
        viewModelScope.launch {
            formState.update { it.copy(isCreatingCategory = true, createCategoryError = null) }
            val result = try {
                transactionsRepository.createCategory(name = name, type = TransactionType.EXPENSE)
            } finally {
                formState.update { it.copy(isCreatingCategory = false) }
            }
            when (result) {
                is CreateTransactionCategoryResult.Success -> {
                    formState.update { current ->
                        current.copy(
                            isCreateCategoryDialogOpen = false,
                            isAllExpenses = false,
                            selectedCategoryIds = current.selectedCategoryIds + result.category.id,
                            scopeError = null,
                        )
                    }
                    if (nameState.text.isBlank()) {
                        setNameProgrammatically(result.category.name)
                    }
                }
                CreateTransactionCategoryResult.BlankName ->
                    formState.update { it.copy(createCategoryError = NameValidationError.BLANK) }
                CreateTransactionCategoryResult.DuplicateName ->
                    formState.update { it.copy(createCategoryError = NameValidationError.DUPLICATE) }
            }
        }
    }

    fun onSaveBudget(defaultAllExpensesName: String) {
        val form = formState.value
        if (form.isSaving || form.isLoadingBudget) return

        val rawName = nameState.text.toString().trim()
        val resolvedName = if (rawName.isEmpty() && form.isAllExpenses) defaultAllExpensesName.trim() else rawName
        val parsedAmount = parseCurrencyInput(amountState.text.toString())

        val nameError = if (resolvedName.isEmpty()) BudgetNameError.BLANK else null
        val amountError = if ((parsedAmount == null) || (parsedAmount <= BigDecimal.ZERO)) BudgetAmountError.INVALID else null
        val scopeError = if (!form.isAllExpenses && form.selectedCategoryIds.isEmpty()) BudgetScopeError.CATEGORIES_REQUIRED else null
        if ((nameError != null) || (amountError != null) || (scopeError != null)) {
            formState.update { it.copy(nameError = nameError, amountError = amountError, scopeError = scopeError) }
            return
        }

        val activeResetDay = when (form.period) {
            BudgetPeriod.DAILY -> 1
            BudgetPeriod.WEEKLY -> form.weeklyResetDayOfWeek
            BudgetPeriod.MONTHLY -> form.monthlyResetDay
            BudgetPeriod.YEARLY -> form.yearlyResetDay
        }
        val activeResetMonth = if (form.period == BudgetPeriod.YEARLY) form.yearlyResetMonth else 1
        val draft = BudgetDraft(
            name = resolvedName,
            amount = checkNotNull(parsedAmount),
            period = form.period,
            resetDay = activeResetDay,
            resetMonth = activeResetMonth,
            rolloverEnabled = form.rolloverEnabled,
            alertThresholdPercent = form.alertThresholdPercent,
            note = noteState.text.toString().trim(),
            categoryIds = if (form.isAllExpenses) emptyList() else form.selectedCategoryIds.toList(),
            startDate = form.startDate,
        )

        viewModelScope.launch {
            formState.update { it.copy(isSaving = true) }
            var saved = false
            try {
                if (editingBudgetId != null) {
                    budgetsRepository.updateBudget(editingBudgetId, draft)
                } else {
                    budgetsRepository.createBudget(draft)
                }
                saved = true
            } finally {
                formState.update { it.copy(isSaving = false, isSaved = saved || it.isSaved) }
            }
        }
    }

    private fun updateSchedule(transform: (AddBudgetFormState) -> AddBudgetFormState) {
        formState.update { current ->
            val updated = transform(current)
            if (updated.hasCustomStartDate) {
                updated
            } else {
                updated.copy(
                    startDate = resolveCurrentCycleStartDate(
                        period = updated.period,
                        weeklyResetDayOfWeek = updated.weeklyResetDayOfWeek,
                        monthlyResetDay = updated.monthlyResetDay,
                        yearlyResetMonth = updated.yearlyResetMonth,
                        yearlyResetDay = updated.yearlyResetDay,
                    ),
                )
            }
        }
    }

    private fun resolveCurrentCycleStartDate(
        period: BudgetPeriod,
        weeklyResetDayOfWeek: Int,
        monthlyResetDay: Int,
        yearlyResetMonth: Int,
        yearlyResetDay: Int,
        today: LocalDate = LocalDate.now(),
    ): LocalDate {
        val activeResetDay = when (period) {
            BudgetPeriod.DAILY -> 1
            BudgetPeriod.WEEKLY -> weeklyResetDayOfWeek
            BudgetPeriod.MONTHLY -> monthlyResetDay
            BudgetPeriod.YEARLY -> yearlyResetDay
        }
        val activeResetMonth = if (period == BudgetPeriod.YEARLY) yearlyResetMonth else 1
        return BudgetCycleCalculator.resolveCycleWindow(
            period = period,
            resetDay = activeResetDay,
            resetMonth = activeResetMonth,
            selectedMonth = YearMonth.from(today),
            today = today,
        ).startDate
    }

    private fun setNameProgrammatically(value: String) {
        lastProgrammaticName = value
        nameState.setTextAndPlaceCursorAtEnd(value)
    }

    private fun observeAndClearError(
        field: TextFieldState,
        hasError: (AddBudgetFormState) -> Boolean,
        clear: (AddBudgetFormState) -> AddBudgetFormState,
    ) {
        viewModelScope.launch {
            formState
                .map(hasError)
                .distinctUntilChanged()
                .flatMapLatest { active -> if (active) snapshotFlow { field.text.toString() }.drop(1) else emptyFlow() }
                .collect {
                    formState.update { current -> if (hasError(current)) clear(current) else current }
                }
        }
    }

    private fun computeRecentCycleSpend(
        transactions: List<TransactionRecord>,
        isAllExpenses: Boolean,
        selectedCategoryIds: Set<Long>,
        period: BudgetPeriod,
    ): BigDecimal? {
        if (!isAllExpenses && selectedCategoryIds.isEmpty()) return null
        val today = LocalDate.now()
        val lookbackDays = when (period) {
            BudgetPeriod.DAILY -> 1L
            BudgetPeriod.WEEKLY -> 7L
            BudgetPeriod.MONTHLY -> 30L
            BudgetPeriod.YEARLY -> 365L
        }
        val startDate = today.minusDays(lookbackDays - 1)
        var total = BigDecimal.ZERO
        for (tx in transactions) {
            if (tx.type != TransactionType.EXPENSE) continue
            if (!isAllExpenses) {
                val catId = tx.category?.id ?: continue
                if (catId !in selectedCategoryIds) continue
            }
            val date = tx.localDate()
            if (!date.isBefore(startDate) && !date.isAfter(today)) {
                total = total.add(tx.amount)
            }
        }
        return total.takeIf { it > BigDecimal.ZERO }
    }

    private fun buildSuggestedAmounts(recentSpend: BigDecimal?, period: BudgetPeriod): List<BigDecimal> {
        if (recentSpend != null) {
            return listOf(
                BudgetAnalyticsEngine.roundUpToCleanLimit(recentSpend),
                BudgetAnalyticsEngine.roundUpToCleanLimit(recentSpend.multiply(BigDecimal("1.15"))),
                BudgetAnalyticsEngine.roundUpToCleanLimit(recentSpend.multiply(BigDecimal("1.35"))),
            ).distinct()
        }
        return when (period) {
            BudgetPeriod.DAILY -> listOf(BigDecimal("15"), BigDecimal("30"), BigDecimal("50"))
            BudgetPeriod.WEEKLY -> listOf(BigDecimal("50"), BigDecimal("100"), BigDecimal("150"))
            BudgetPeriod.MONTHLY -> listOf(BigDecimal("150"), BigDecimal("300"), BigDecimal("500"))
            BudgetPeriod.YEARLY -> listOf(BigDecimal("1000"), BigDecimal("2500"), BigDecimal("5000"))
        }
    }

    companion object {
        fun factory(
            editingBudgetId: Long?,
            initialCategoryId: Long?,
            initialAmountText: String?,
        ): ViewModelProvider.Factory = chremaViewModelFactory { container ->
            AddBudgetViewModel(
                budgetsRepository = container.budgetsRepository,
                transactionsRepository = container.transactionsRepository,
                editingBudgetId = editingBudgetId,
                initialCategoryId = initialCategoryId,
                initialAmountText = initialAmountText,
            )
        }
    }
}
