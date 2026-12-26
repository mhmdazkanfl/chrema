package com.example.chrema.feature.budgets

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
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
import com.example.chrema.data.local.entity.BudgetAccentTone
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.repository.BudgetDraft
import com.example.chrema.data.repository.BudgetsRepository
import com.example.chrema.data.repository.CreateTransactionCategoryResult
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import com.example.chrema.feature.transactions.ManageCategoryNameError
import com.example.chrema.feature.transactions.localDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth

enum class BudgetNameError {
    BLANK,
}

enum class BudgetAmountError {
    INVALID,
}

enum class BudgetScopeError {
    CATEGORIES_REQUIRED,
}

@Immutable
data class AddBudgetUiState(
    val isEditMode: Boolean = false,
    val isLoadingBudget: Boolean = false,
    val period: BudgetPeriod = BudgetPeriod.MONTHLY,
    val weeklyResetDayOfWeek: Int = 1,
    val monthlyResetDay: Int = 1,
    val yearlyResetMonth: Int = 1,
    val yearlyResetDay: Int = 1,
    val isAllExpenses: Boolean = false,
    val selectedCategoryIds: Set<Long> = emptySet(),
    val availableCategories: List<TransactionCategory> = emptyList(),
    val rolloverEnabled: Boolean = false,
    val alertThresholdPercent: Int = 80,
    val accentTone: BudgetAccentTone = BudgetAccentTone.EMERALD,
    val customAccentColorArgb: Int? = null,
    val recentSpendEstimate: BigDecimal? = null,
    val suggestedAmounts: List<BigDecimal> = emptyList(),
    val nameError: BudgetNameError? = null,
    val amountError: BudgetAmountError? = null,
    val scopeError: BudgetScopeError? = null,
    val isCreateCategoryDialogOpen: Boolean = false,
    val createCategoryError: ManageCategoryNameError? = null,
    val isCreatingCategory: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

private data class AddBudgetFormState(
    val isLoadingBudget: Boolean = false,
    val period: BudgetPeriod = BudgetPeriod.MONTHLY,
    val weeklyResetDayOfWeek: Int = 1,
    val monthlyResetDay: Int = 1,
    val yearlyResetMonth: Int = 1,
    val yearlyResetDay: Int = 1,
    val isAllExpenses: Boolean = false,
    val selectedCategoryIds: Set<Long> = emptySet(),
    val rolloverEnabled: Boolean = false,
    val alertThresholdPercent: Int = 80,
    val accentTone: BudgetAccentTone = BudgetAccentTone.EMERALD,
    val customAccentColorArgb: Int? = null,
    val hasCustomName: Boolean = false,
    val nameError: BudgetNameError? = null,
    val amountError: BudgetAmountError? = null,
    val scopeError: BudgetScopeError? = null,
    val isCreateCategoryDialogOpen: Boolean = false,
    val createCategoryError: ManageCategoryNameError? = null,
    val isCreatingCategory: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

class AddBudgetViewModel(
    private val budgetsRepository: BudgetsRepository,
    private val transactionsRepository: TransactionsRepository,
    private val editingBudgetId: Long? = null,
    private val initialCategoryId: Long? = null,
    initialAmountText: String? = null,
) : ViewModel() {

    private val isEditMode: Boolean = editingBudgetId != null
    private var didPrefillCategoryName: Boolean = false

    private val formState = MutableStateFlow(
        AddBudgetFormState(
            isLoadingBudget = isEditMode,
            isAllExpenses = false,
            selectedCategoryIds = initialCategoryId?.let { setOf(it) } ?: emptySet(),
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
                .collect {
                    if (formState.value.nameError != null) {
                        formState.update { it.copy(nameError = null) }
                    }
                }
        }

        viewModelScope.launch {
            snapshotFlow { amountState.text.toString() }
                .drop(1)
                .collect {
                    if (formState.value.amountError != null) {
                        formState.update { it.copy(amountError = null) }
                    }
                }
        }

        viewModelScope.launch {
            snapshotFlow { newCategoryNameState.text.toString() }
                .drop(1)
                .collect {
                    if (formState.value.createCategoryError != null) {
                        formState.update { it.copy(createCategoryError = null) }
                    }
                }
        }

        if (editingBudgetId != null) {
            viewModelScope.launch {
                val existing = budgetsRepository.getBudget(editingBudgetId)
                if (existing != null) {
                    nameState.setTextAndPlaceCursorAtEnd(existing.name)
                    amountState.setTextAndPlaceCursorAtEnd(
                        existing.amount.stripTrailingZeros().toPlainString(),
                    )
                    noteState.setTextAndPlaceCursorAtEnd(existing.note)
                }
                formState.update { current ->
                    if (existing != null) {
                        current.copy(
                            isLoadingBudget = false,
                            period = existing.period,
                            weeklyResetDayOfWeek = if (existing.period == BudgetPeriod.WEEKLY) {
                                existing.resetDay.coerceIn(1, 7)
                            } else {
                                current.weeklyResetDayOfWeek
                            },
                            monthlyResetDay = if (existing.period == BudgetPeriod.MONTHLY) {
                                existing.resetDay.coerceIn(1, 31)
                            } else {
                                current.monthlyResetDay
                            },
                            yearlyResetMonth = if (existing.period == BudgetPeriod.YEARLY) {
                                existing.resetMonth.coerceIn(1, 12)
                            } else {
                                current.yearlyResetMonth
                            },
                            yearlyResetDay = if (existing.period == BudgetPeriod.YEARLY) {
                                val maxDay = Month.of(existing.resetMonth.coerceIn(1, 12)).maxLength()
                                existing.resetDay.coerceIn(1, maxDay)
                            } else {
                                current.yearlyResetDay
                            },
                            isAllExpenses = existing.isAllExpenses,
                            selectedCategoryIds = existing.categories.mapTo(linkedSetOf(), TransactionCategory::id),
                            rolloverEnabled = existing.rolloverEnabled,
                            alertThresholdPercent = existing.alertThresholdPercent,
                            accentTone = existing.accentTone,
                            customAccentColorArgb = existing.customAccentColorArgb,
                            hasCustomName = true,
                        )
                    } else {
                        current.copy(isLoadingBudget = false)
                    }
                }
            }
        }
    }

    val uiState: StateFlow<AddBudgetUiState> = combine(
        formState,
        transactionsRepository.observeCategories(),
        transactionsRepository.observeTransactions(),
    ) { form, categories, transactions ->
        val expenseCategories = categories
            .asSequence()
            .filter { it.type == TransactionType.EXPENSE }
            .sortedBy { it.name.lowercase() }
            .toList()

        if ((initialCategoryId != null) && !didPrefillCategoryName && nameState.text.isBlank()) {
            val matched = expenseCategories.firstOrNull { it.id == initialCategoryId }
            if (matched != null) {
                didPrefillCategoryName = true
                nameState.setTextAndPlaceCursorAtEnd(matched.name)
            }
        }

        val recentSpend = computeRecentCycleSpend(
            transactions = transactions,
            isAllExpenses = form.isAllExpenses,
            selectedCategoryIds = form.selectedCategoryIds,
            period = form.period,
        )
        val suggestedAmounts = buildSuggestedAmounts(
            recentSpend = recentSpend,
            period = form.period,
        )

        AddBudgetUiState(
            isEditMode = isEditMode,
            isLoadingBudget = form.isLoadingBudget,
            period = form.period,
            weeklyResetDayOfWeek = form.weeklyResetDayOfWeek,
            monthlyResetDay = form.monthlyResetDay,
            yearlyResetMonth = form.yearlyResetMonth,
            yearlyResetDay = form.yearlyResetDay,
            isAllExpenses = form.isAllExpenses,
            selectedCategoryIds = form.selectedCategoryIds,
            availableCategories = expenseCategories,
            rolloverEnabled = form.rolloverEnabled,
            alertThresholdPercent = form.alertThresholdPercent,
            accentTone = form.accentTone,
            customAccentColorArgb = form.customAccentColorArgb,
            recentSpendEstimate = recentSpend,
            suggestedAmounts = suggestedAmounts,
            nameError = form.nameError,
            amountError = form.amountError,
            scopeError = form.scopeError,
            isCreateCategoryDialogOpen = form.isCreateCategoryDialogOpen,
            createCategoryError = form.createCategoryError,
            isCreatingCategory = form.isCreatingCategory,
            isSaving = form.isSaving,
            isSaved = form.isSaved,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AddBudgetUiState(
            isEditMode = isEditMode,
            isLoadingBudget = isEditMode,
            selectedCategoryIds = initialCategoryId?.let { setOf(it) } ?: emptySet(),
        ),
    )

    fun onPeriodSelected(period: BudgetPeriod) {
        formState.update { it.copy(period = period) }
    }

    fun onWeeklyResetDaySelected(dayOfWeek: Int) {
        formState.update { it.copy(weeklyResetDayOfWeek = dayOfWeek.coerceIn(1, 7)) }
    }

    fun onMonthlyResetDaySelected(dayOfMonth: Int) {
        formState.update { it.copy(monthlyResetDay = dayOfMonth.coerceIn(1, 31)) }
    }

    fun onYearlyResetDateSelected(month: Int, dayOfMonth: Int) {
        val safeMonth = month.coerceIn(1, 12)
        val maxDay = Month.of(safeMonth).maxLength()
        formState.update { current ->
            current.copy(
                yearlyResetMonth = safeMonth,
                yearlyResetDay = dayOfMonth.coerceIn(1, maxDay),
            )
        }
    }

    fun onScopeModeSelected(allExpenses: Boolean) {
        formState.update { current ->
            current.copy(
                isAllExpenses = allExpenses,
                scopeError = null,
            )
        }
        if (allExpenses && nameState.text.isBlank()) {
            nameState.setTextAndPlaceCursorAtEnd("Spending Limit")
        }
    }

    fun onToggleCategory(category: TransactionCategory) {
        val currentIds = formState.value.selectedCategoryIds
        val updatedIds = if (category.id in currentIds) {
            currentIds - category.id
        } else {
            currentIds + category.id
        }
        formState.update { current ->
            current.copy(
                isAllExpenses = false,
                selectedCategoryIds = updatedIds,
                scopeError = null,
            )
        }
        if ((updatedIds.size == 1) && (nameState.text.isBlank() || !formState.value.hasCustomName)) {
            uiState.value.availableCategories
                .firstOrNull { it.id == updatedIds.first() }
                ?.let { single -> nameState.setTextAndPlaceCursorAtEnd(single.name) }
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

    fun onAccentToneSelected(tone: BudgetAccentTone) {
        formState.update { it.copy(accentTone = tone) }
    }

    fun onCustomAccentColorSelected(colorArgb: Int) {
        formState.update { current ->
            current.copy(
                accentTone = BudgetAccentTone.CUSTOM,
                customAccentColorArgb = colorArgb or 0xFF000000.toInt(),
            )
        }
    }

    fun onOpenCreateCategoryDialog() {
        newCategoryNameState.clearText()
        formState.update {
            it.copy(
                isCreateCategoryDialogOpen = true,
                createCategoryError = null,
            )
        }
    }

    fun onDismissCreateCategoryDialog() {
        formState.update {
            if (it.isCreatingCategory) it else it.copy(isCreateCategoryDialogOpen = false)
        }
    }

    fun onConfirmCreateCategory() {
        if (formState.value.isCreatingCategory) return
        val name = newCategoryNameState.text.toString()
        formState.update { it.copy(isCreatingCategory = true, createCategoryError = null) }
        viewModelScope.launch {
            when (val result = transactionsRepository.createCategory(name = name, type = TransactionType.EXPENSE)) {
                is CreateTransactionCategoryResult.Success -> {
                    formState.update { current ->
                        current.copy(
                            isCreatingCategory = false,
                            isCreateCategoryDialogOpen = false,
                            isAllExpenses = false,
                            selectedCategoryIds = current.selectedCategoryIds + result.category.id,
                            scopeError = null,
                        )
                    }
                    if (nameState.text.isBlank()) {
                        nameState.setTextAndPlaceCursorAtEnd(result.category.name)
                    }
                }

                CreateTransactionCategoryResult.BlankName -> {
                    formState.update {
                        it.copy(
                            isCreatingCategory = false,
                            createCategoryError = ManageCategoryNameError.BLANK,
                        )
                    }
                }

                CreateTransactionCategoryResult.DuplicateName -> {
                    formState.update {
                        it.copy(
                            isCreatingCategory = false,
                            createCategoryError = ManageCategoryNameError.DUPLICATE,
                        )
                    }
                }
            }
        }
    }

    fun onSaveBudget() {
        val form = formState.value
        if (form.isSaving || form.isLoadingBudget) return

        val trimmedName = nameState.text.toString().trim()
        val parsedAmount = parseCurrencyInput(amountState.text.toString())

        val nameError = if (trimmedName.isEmpty()) BudgetNameError.BLANK else null
        val amountError = if ((parsedAmount == null) || (parsedAmount <= BigDecimal.ZERO)) {
            BudgetAmountError.INVALID
        } else {
            null
        }
        val scopeError = if (!form.isAllExpenses && form.selectedCategoryIds.isEmpty()) {
            BudgetScopeError.CATEGORIES_REQUIRED
        } else {
            null
        }

        if ((nameError != null) || (amountError != null) || (scopeError != null)) {
            formState.update {
                it.copy(
                    nameError = nameError,
                    amountError = amountError,
                    scopeError = scopeError,
                )
            }
            return
        }

        val validAmount = checkNotNull(parsedAmount)
        formState.update { it.copy(isSaving = true) }

        val activeResetDay = when (form.period) {
            BudgetPeriod.DAILY -> 1
            BudgetPeriod.WEEKLY -> form.weeklyResetDayOfWeek
            BudgetPeriod.MONTHLY -> form.monthlyResetDay
            BudgetPeriod.YEARLY -> form.yearlyResetDay
        }
        val activeResetMonth = if (form.period == BudgetPeriod.YEARLY) form.yearlyResetMonth else 1
        val today = LocalDate.now()
        val initialWindow = BudgetAnalyticsEngine.resolveCycleWindow(
            period = form.period,
            resetDay = activeResetDay,
            resetMonth = activeResetMonth,
            selectedMonth = YearMonth.from(today),
            today = today,
        )

        val draft = BudgetDraft(
            name = trimmedName,
            amount = validAmount,
            period = form.period,
            resetDay = activeResetDay,
            resetMonth = activeResetMonth,
            rolloverEnabled = form.rolloverEnabled,
            alertThresholdPercent = form.alertThresholdPercent,
            accentTone = form.accentTone,
            customAccentColorArgb = if (form.accentTone == BudgetAccentTone.CUSTOM) {
                form.customAccentColorArgb ?: DEFAULT_CUSTOM_ACCENT_COLOR_ARGB
            } else {
                null
            },
            note = noteState.text.toString().trim(),
            categoryIds = if (form.isAllExpenses) emptyList() else form.selectedCategoryIds.toList(),
            startDate = initialWindow.startDate,
        )

        viewModelScope.launch {
            if (editingBudgetId != null) {
                budgetsRepository.updateBudget(budgetId = editingBudgetId, draft = draft)
            } else {
                budgetsRepository.createBudget(draft = draft)
            }
            formState.update {
                it.copy(
                    isSaving = false,
                    isSaved = true,
                )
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
        val total = transactions
            .asSequence()
            .filter { it.type == TransactionType.EXPENSE }
            .filter { tx ->
                if (isAllExpenses) {
                    true
                } else {
                    val catId = tx.category?.id
                    (catId != null) && (catId in selectedCategoryIds)
                }
            }
            .filter { tx ->
                val date = tx.localDate()
                !date.isBefore(startDate) && !date.isAfter(today)
            }
            .fold(BigDecimal.ZERO) { acc, (_, _, amount) -> acc.add(amount) }

        return total.takeIf { it > BigDecimal.ZERO }
    }

    private fun buildSuggestedAmounts(
        recentSpend: BigDecimal?,
        period: BudgetPeriod,
    ): List<BigDecimal> {
        if (recentSpend != null) {
            val tight = BudgetAnalyticsEngine.roundUpToCleanLimit(recentSpend)
            val comfortable = BudgetAnalyticsEngine.roundUpToCleanLimit(
                recentSpend.multiply(BigDecimal("1.15")),
            )
            val generous = BudgetAnalyticsEngine.roundUpToCleanLimit(
                recentSpend.multiply(BigDecimal("1.35")),
            )
            return listOf(tight, comfortable, generous).distinct()
        }
        return when (period) {
            BudgetPeriod.DAILY -> listOf(BigDecimal("15"), BigDecimal("30"), BigDecimal("50"))
            BudgetPeriod.WEEKLY -> listOf(BigDecimal("50"), BigDecimal("100"), BigDecimal("150"))
            BudgetPeriod.MONTHLY -> listOf(BigDecimal("150"), BigDecimal("300"), BigDecimal("500"))
            BudgetPeriod.YEARLY -> listOf(BigDecimal("1000"), BigDecimal("2500"), BigDecimal("5000"))
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(
            editingBudgetId: Long?,
            initialCategoryId: Long?,
            initialAmountText: String?,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY],
                ) as ChremaApplication
                AddBudgetViewModel(
                    budgetsRepository = application.appContainer.budgetsRepository,
                    transactionsRepository = application.appContainer.transactionsRepository,
                    editingBudgetId = editingBudgetId,
                    initialCategoryId = initialCategoryId,
                    initialAmountText = initialAmountText,
                )
            }
        }
    }
}
