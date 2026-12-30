package com.example.chrema.feature.recurring.form

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.core.format.LocaleCurrencyFormatSpec
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.core.format.toCurrencyInputString
import com.example.chrema.data.local.entity.RecurringFrequencyUnit
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountsOverview
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.CreateTransactionCategoryResult
import com.example.chrema.data.repository.RecurringRepository
import com.example.chrema.data.repository.RecurringRuleDraft
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import com.example.chrema.data.repository.advanceScheduledDate
import com.example.chrema.data.repository.endDate
import com.example.chrema.data.repository.nextDueDate
import com.example.chrema.data.repository.startDate
import com.example.chrema.ui.components.NameValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private data class FormDraftState(
    val isLoading: Boolean = false,
    val kind: RecurringKind = RecurringKind.BILL,
    val isVariableAmount: Boolean = false,
    val cadencePreset: CadencePreset = CadencePreset.MONTHLY,
    val frequencyUnit: RecurringFrequencyUnit = RecurringFrequencyUnit.MONTH,
    val intervalCount: Int = 1,
    val weeklyDayOfWeek: Int = LocalDate.now().dayOfWeek.value,
    val monthlyDayOfMonth: Int = LocalDate.now().dayOfMonth,
    val yearlyMonth: Int = LocalDate.now().monthValue,
    val yearlyDay: Int = LocalDate.now().dayOfMonth,
    val startDate: LocalDate = LocalDate.now(),
    val nextDueDate: LocalDate = LocalDate.now(),
    val endMode: RecurringEndMode = RecurringEndMode.NEVER,
    val endDate: LocalDate? = null,
    val selectedAccountId: Long? = null,
    val selectedDestinationAccountId: Long? = null,
    val selectedCategoryId: Long? = null,
    val autoPay: Boolean = false,
    val hasTitleError: Boolean = false,
    val hasAmountError: Boolean = false,
    val hasEndCountError: Boolean = false,
    val hasTransferAccountError: Boolean = false,
    val isCreateCategoryDialogOpen: Boolean = false,
    val createCategoryError: NameValidationError? = null,
    val isCreatingCategory: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

class AddRecurringViewModel(
    private val editingRecurringId: Long?,
    initialKind: RecurringKind?,
    fromTransactionId: Long?,
    private val recurringRepository: RecurringRepository,
    accountsRepository: AccountsRepository,
    private val transactionsRepository: TransactionsRepository,
) : ViewModel() {

    val titleState: TextFieldState = TextFieldState()
    val amountState: TextFieldState = TextFieldState()
    val noteState: TextFieldState = TextFieldState()
    val endCountState: TextFieldState = TextFieldState(initialText = "12")
    val newCategoryNameState: TextFieldState = TextFieldState()

    private val isEditMode: Boolean = editingRecurringId != null
    private var lastExpenseKind: RecurringKind = when (initialKind) {
        RecurringKind.SUBSCRIPTION -> RecurringKind.SUBSCRIPTION
        else -> RecurringKind.BILL
    }
    private val draft = MutableStateFlow(
        FormDraftState(
            isLoading = (editingRecurringId != null) || (fromTransactionId != null),
            kind = initialKind ?: RecurringKind.BILL,
        ),
    )

    private var cachedCategories: List<TransactionCategory> = emptyList()

    val uiState: StateFlow<AddRecurringUiState> = combine(
        draft,
        accountsRepository.observeAccountsOverview(),
        transactionsRepository.observeCategories(),
    ) { form, accountsOverview, allCategories ->
        cachedCategories = allCategories
        val accounts = accountsOverview.flattenAccounts()
        val matchingCategories = if (form.kind == RecurringKind.TRANSFER) {
            emptyList()
        } else {
            allCategories.filter { it.type == form.kind.transactionType }
        }
        val validCategoryId = form.selectedCategoryId?.takeIf { id ->
            matchingCategories.any { it.id == id }
        }
        AddRecurringUiState(
            isEditMode = isEditMode,
            isLoading = form.isLoading,
            kind = form.kind,
            isVariableAmount = form.isVariableAmount,
            cadencePreset = form.cadencePreset,
            frequencyUnit = form.frequencyUnit,
            intervalCount = form.intervalCount,
            weeklyDayOfWeek = form.weeklyDayOfWeek,
            monthlyDayOfMonth = form.monthlyDayOfMonth,
            yearlyMonth = form.yearlyMonth,
            yearlyDay = form.yearlyDay,
            startDate = form.startDate,
            nextDueDate = form.nextDueDate,
            endMode = form.endMode,
            endDate = form.endDate,
            availableAccounts = accounts,
            selectedAccountId = form.selectedAccountId,
            selectedDestinationAccountId = form.selectedDestinationAccountId,
            availableCategories = matchingCategories,
            selectedCategoryId = validCategoryId,
            autoPay = form.autoPay,
            hasTitleError = form.hasTitleError,
            hasAmountError = form.hasAmountError,
            hasEndCountError = form.hasEndCountError,
            hasTransferAccountError = form.hasTransferAccountError,
            isCreateCategoryDialogOpen = form.isCreateCategoryDialogOpen,
            createCategoryError = form.createCategoryError,
            isCreatingCategory = form.isCreatingCategory,
            isSaving = form.isSaving,
            isSaved = form.isSaved,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = AddRecurringUiState(
            isEditMode = isEditMode,
            isLoading = (editingRecurringId != null) || (fromTransactionId != null),
            kind = initialKind ?: RecurringKind.BILL,
        ),
    )

    init {
        when {
            editingRecurringId != null -> loadForEdit(editingRecurringId)
            fromTransactionId != null -> loadFromTransaction(fromTransactionId)
        }
    }

    private fun loadForEdit(recurringId: Long) {
        viewModelScope.launch {
            val rule = recurringRepository.getRecurringRule(recurringId)
            if (rule == null) {
                draft.update { it.copy(isLoading = false) }
                return@launch
            }
            if (rule.kind.isOutflow) {
                lastExpenseKind = rule.kind
            }
            val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
            titleState.setTextAndPlaceCursorAtEnd(rule.title)
            amountState.setTextAndPlaceCursorAtEnd(rule.amount.toCurrencyInputString(spec))
            noteState.setTextAndPlaceCursorAtEnd(rule.note)
            rule.totalOccurrences?.let { count ->
                endCountState.setTextAndPlaceCursorAtEnd(count.toString())
            }
            val preset = detectCadencePreset(rule.frequencyUnit)
            val dueDate = rule.nextDueDate()
            val endDate = rule.endDate()
            val endMode = when {
                endDate != null -> RecurringEndMode.ON_DATE
                rule.totalOccurrences != null -> RecurringEndMode.AFTER_COUNT
                else -> RecurringEndMode.NEVER
            }
            draft.update {
                it.copy(
                    isLoading = false,
                    kind = rule.kind,
                    isVariableAmount = rule.isVariableAmount,
                    cadencePreset = preset,
                    frequencyUnit = rule.frequencyUnit,
                    intervalCount = rule.intervalCount,
                    weeklyDayOfWeek = dueDate.dayOfWeek.value,
                    monthlyDayOfMonth = (rule.anchorDayOfMonth ?: dueDate.dayOfMonth).coerceIn(1, 31),
                    yearlyMonth = dueDate.monthValue,
                    yearlyDay = (rule.anchorDayOfMonth ?: dueDate.dayOfMonth)
                        .coerceIn(1, Month.of(dueDate.monthValue).maxLength()),
                    startDate = rule.startDate(),
                    nextDueDate = dueDate,
                    endMode = endMode,
                    endDate = endDate,
                    selectedAccountId = rule.account?.id,
                    selectedDestinationAccountId = rule.destinationAccount?.id,
                    selectedCategoryId = rule.category?.id,
                    autoPay = rule.autoPay,
                )
            }
        }
    }

    private fun loadFromTransaction(transactionId: Long) {
        viewModelScope.launch {
            val tx = transactionsRepository.getTransaction(transactionId)
            if (tx == null) {
                draft.update { it.copy(isLoading = false) }
                return@launch
            }
            val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
            titleState.setTextAndPlaceCursorAtEnd(tx.title)
            amountState.setTextAndPlaceCursorAtEnd(tx.amount.toCurrencyInputString(spec))
            noteState.setTextAndPlaceCursorAtEnd(tx.note)

            val txDate = Instant.ofEpochMilli(tx.occurredAt)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            val nextMonthDue = advanceScheduledDate(
                current = txDate,
                unit = RecurringFrequencyUnit.MONTH,
                intervalCount = 1,
                anchorDayOfMonth = txDate.dayOfMonth,
            )
            val inferredKind = when (tx.type) {
                TransactionType.INCOME -> RecurringKind.INCOME
                TransactionType.TRANSFER -> RecurringKind.TRANSFER
                TransactionType.EXPENSE -> {
                    val catName = cachedCategories.firstOrNull { it.id == tx.categoryId }?.name
                    if (catName.equals("Subscriptions", ignoreCase = true)) {
                        RecurringKind.SUBSCRIPTION
                    } else {
                        RecurringKind.BILL
                    }
                }
            }
            if (inferredKind.isOutflow) {
                lastExpenseKind = inferredKind
            }
            draft.update {
                it.copy(
                    isLoading = false,
                    kind = inferredKind,
                    weeklyDayOfWeek = nextMonthDue.dayOfWeek.value,
                    monthlyDayOfMonth = nextMonthDue.dayOfMonth,
                    yearlyMonth = nextMonthDue.monthValue,
                    yearlyDay = nextMonthDue.dayOfMonth,
                    startDate = nextMonthDue,
                    nextDueDate = nextMonthDue,
                    selectedAccountId = tx.accountId,
                    selectedDestinationAccountId = tx.destinationAccountId,
                    selectedCategoryId = tx.categoryId,
                )
            }
        }
    }

    fun onTransactionTypeSelected(type: TransactionType) {
        val targetKind = when (type) {
            TransactionType.EXPENSE -> lastExpenseKind
            TransactionType.INCOME -> RecurringKind.INCOME
            TransactionType.TRANSFER -> RecurringKind.TRANSFER
        }
        onKindSelected(targetKind)
    }

    fun onKindSelected(kind: RecurringKind) {
        if (kind.isOutflow) {
            lastExpenseKind = kind
        }
        draft.update { current ->
            val categoryId = if (kind.transactionType == current.kind.transactionType) {
                current.selectedCategoryId
            } else {
                null
            }
            val destId = if (kind == RecurringKind.TRANSFER) current.selectedDestinationAccountId else null
            val keepAutoPay = current.autoPay && !current.isVariableAmount &&
                ((kind != RecurringKind.TRANSFER) ||
                    ((current.selectedAccountId != null) && (destId != null) && (current.selectedAccountId != destId)))
            current.copy(
                kind = kind,
                selectedCategoryId = categoryId,
                selectedDestinationAccountId = destId,
                autoPay = keepAutoPay,
                hasTransferAccountError = false,
            )
        }
    }

    fun onVariableAmountChanged(isVariable: Boolean) {
        draft.update { current ->
            current.copy(
                isVariableAmount = isVariable,
                autoPay = if (isVariable) false else current.autoPay,
            )
        }
    }

    fun onCadencePresetSelected(preset: CadencePreset) {
        draft.update { current ->
            val anchorBase = if (isEditMode) current.nextDueDate else current.startDate
            val alignedNextDue = computeAlignedDueDate(
                preset = preset,
                baseDate = anchorBase,
                weeklyDayOfWeek = current.weeklyDayOfWeek,
                monthlyDayOfMonth = current.monthlyDayOfMonth,
                yearlyMonth = current.yearlyMonth,
                yearlyDay = current.yearlyDay,
            )
            current.copy(
                cadencePreset = preset,
                frequencyUnit = preset.unit,
                intervalCount = preset.intervalCount,
                nextDueDate = alignedNextDue,
            )
        }
    }

    fun onWeeklyDaySelected(dayOfWeek: Int) {
        val safeDay = dayOfWeek.coerceIn(1, 7)
        draft.update { current ->
            val anchorBase = if (isEditMode) LocalDate.now() else current.startDate
            val nextDue = nextWeeklyDueDate(dayOfWeek = safeDay, fromDate = anchorBase)
            current.copy(
                weeklyDayOfWeek = safeDay,
                nextDueDate = nextDue,
            )
        }
    }

    fun onMonthlyDaySelected(dayOfMonth: Int) {
        val safeDay = dayOfMonth.coerceIn(1, 31)
        draft.update { current ->
            val anchorBase = if (isEditMode) LocalDate.now() else current.startDate
            val nextDue = nextMonthlyDueDate(dayOfMonth = safeDay, fromDate = anchorBase)
            current.copy(
                monthlyDayOfMonth = safeDay,
                nextDueDate = nextDue,
            )
        }
    }

    fun onYearlyDateSelected(month: Int, dayOfMonth: Int) {
        val safeMonth = month.coerceIn(1, 12)
        val safeDay = dayOfMonth.coerceIn(1, Month.of(safeMonth).maxLength())
        draft.update { current ->
            val anchorBase = if (isEditMode) LocalDate.now() else current.startDate
            val nextDue = nextYearlyDueDate(month = safeMonth, dayOfMonth = safeDay, fromDate = anchorBase)
            current.copy(
                yearlyMonth = safeMonth,
                yearlyDay = safeDay,
                nextDueDate = nextDue,
            )
        }
    }

    fun onStartDateSelected(date: LocalDate) {
        draft.update { current ->
            current.copy(
                startDate = if (isEditMode) current.startDate else date,
                nextDueDate = date,
                weeklyDayOfWeek = date.dayOfWeek.value,
                monthlyDayOfMonth = date.dayOfMonth,
                yearlyMonth = date.monthValue,
                yearlyDay = date.dayOfMonth,
            )
        }
    }

    fun onEndModeSelected(mode: RecurringEndMode) {
        draft.update { current ->
            val defaultEndDate = current.endDate ?: current.nextDueDate.plusYears(1)
            current.copy(
                endMode = mode,
                endDate = if (mode == RecurringEndMode.ON_DATE) defaultEndDate else null,
                hasEndCountError = false,
            )
        }
    }

    fun onEndDateSelected(date: LocalDate) {
        draft.update { it.copy(endDate = date) }
    }

    fun onAccountSelected(accountId: Long?) {
        draft.update { current ->
            val autoPayStillValid = current.autoPay && (accountId != null) &&
                ((current.kind != RecurringKind.TRANSFER) ||
                    ((current.selectedDestinationAccountId != null) &&
                        (current.selectedDestinationAccountId != accountId)))
            current.copy(
                selectedAccountId = accountId,
                autoPay = autoPayStillValid,
                hasTransferAccountError = false,
            )
        }
    }

    fun onDestinationAccountSelected(accountId: Long?) {
        draft.update { current ->
            val autoPayStillValid = current.autoPay &&
                (current.selectedAccountId != null) &&
                (accountId != null) &&
                (current.selectedAccountId != accountId)
            current.copy(
                selectedDestinationAccountId = accountId,
                autoPay = autoPayStillValid,
                hasTransferAccountError = false,
            )
        }
    }

    fun onSwapTransferAccounts() {
        draft.update { current ->
            current.copy(
                selectedAccountId = current.selectedDestinationAccountId,
                selectedDestinationAccountId = current.selectedAccountId,
                hasTransferAccountError = false,
            )
        }
    }

    fun onCategorySelected(categoryId: Long?) {
        draft.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun onOpenCreateCategoryDialog() {
        newCategoryNameState.setTextAndPlaceCursorAtEnd("")
        draft.update {
            it.copy(
                isCreateCategoryDialogOpen = true,
                createCategoryError = null,
            )
        }
    }

    fun onDismissCreateCategoryDialog() {
        draft.update {
            it.copy(
                isCreateCategoryDialogOpen = false,
                createCategoryError = null,
                isCreatingCategory = false,
            )
        }
    }

    fun onConfirmCreateCategory() {
        val current = draft.value
        if (current.isCreatingCategory || (current.kind == RecurringKind.TRANSFER)) return
        val name = newCategoryNameState.text.toString().trim()
        if (name.isEmpty()) {
            draft.update { it.copy(createCategoryError = NameValidationError.BLANK) }
            return
        }
        draft.update { it.copy(isCreatingCategory = true, createCategoryError = null) }
        viewModelScope.launch {
            when (
                val result = transactionsRepository.createCategory(
                    name = name,
                    type = current.kind.transactionType,
                )
            ) {
                is CreateTransactionCategoryResult.Success -> {
                    draft.update {
                        it.copy(
                            selectedCategoryId = result.category.id,
                            isCreateCategoryDialogOpen = false,
                            isCreatingCategory = false,
                            createCategoryError = null,
                        )
                    }
                }
                CreateTransactionCategoryResult.BlankName -> {
                    draft.update {
                        it.copy(
                            createCategoryError = NameValidationError.BLANK,
                            isCreatingCategory = false,
                        )
                    }
                }
                CreateTransactionCategoryResult.DuplicateName -> {
                    draft.update {
                        it.copy(
                            createCategoryError = NameValidationError.DUPLICATE,
                            isCreatingCategory = false,
                        )
                    }
                }
            }
        }
    }

    fun onAutoPayChanged(enabled: Boolean) {
        draft.update { it.copy(autoPay = enabled) }
    }

    fun onSave() {
        val current = draft.value
        if (current.isSaving) return

        val title = titleState.text.toString().trim()
        val amount = parseCurrencyInput(amountState.text.toString())
        val isTitleInvalid = title.isEmpty()
        val isAmountInvalid = (amount == null) || (amount <= BigDecimal.ZERO)
        val parsedEndCount = if (current.endMode == RecurringEndMode.AFTER_COUNT) {
            endCountState.text.toString().trim().toIntOrNull()
        } else {
            null
        }
        val isEndCountInvalid = (current.endMode == RecurringEndMode.AFTER_COUNT) &&
            ((parsedEndCount == null) || (parsedEndCount <= 0))
        val isTransferAccountInvalid = (current.kind == RecurringKind.TRANSFER) &&
            (current.selectedAccountId != null) &&
            (current.selectedDestinationAccountId != null) &&
            (current.selectedAccountId == current.selectedDestinationAccountId)

        if (isTitleInvalid || isAmountInvalid || isEndCountInvalid || isTransferAccountInvalid) {
            draft.update {
                it.copy(
                    hasTitleError = isTitleInvalid,
                    hasAmountError = isAmountInvalid,
                    hasEndCountError = isEndCountInvalid,
                    hasTransferAccountError = isTransferAccountInvalid,
                )
            }
            return
        }

        val anchorDay = when (current.frequencyUnit) {
            RecurringFrequencyUnit.MONTH -> current.monthlyDayOfMonth
            RecurringFrequencyUnit.YEAR -> current.yearlyDay
            RecurringFrequencyUnit.DAY, RecurringFrequencyUnit.WEEK -> null
        }

        val resolvedDraft = RecurringRuleDraft(
            kind = current.kind,
            title = title,
            amount = amount,
            isVariableAmount = current.isVariableAmount,
            frequencyUnit = current.frequencyUnit,
            intervalCount = current.intervalCount,
            anchorDayOfMonth = anchorDay,
            startDate = current.startDate,
            nextDueDate = current.nextDueDate,
            endDate = if (current.endMode == RecurringEndMode.ON_DATE) current.endDate else null,
            totalOccurrences = parsedEndCount,
            accountId = current.selectedAccountId,
            destinationAccountId = if (current.kind == RecurringKind.TRANSFER) {
                current.selectedDestinationAccountId
            } else {
                null
            },
            categoryId = if (current.kind == RecurringKind.TRANSFER) null else current.selectedCategoryId,
            autoPay = current.autoPay,
            note = noteState.text.toString(),
        )

        draft.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            if (editingRecurringId != null) {
                recurringRepository.updateRecurringRule(
                    recurringId = editingRecurringId,
                    draft = resolvedDraft,
                )
            } else {
                recurringRepository.createRecurringRule(resolvedDraft)
            }
            draft.update { it.copy(isSaving = false, isSaved = true) }
        }
    }

    companion object {
        fun factory(
            editingRecurringId: Long?,
            initialKind: RecurringKind?,
            fromTransactionId: Long?,
        ): ViewModelProvider.Factory = chremaViewModelFactory { container ->
            AddRecurringViewModel(
                editingRecurringId = editingRecurringId,
                initialKind = initialKind,
                fromTransactionId = fromTransactionId,
                recurringRepository = container.recurringRepository,
                accountsRepository = container.accountsRepository,
                transactionsRepository = container.transactionsRepository,
            )
        }
    }
}

private fun detectCadencePreset(unit: RecurringFrequencyUnit): CadencePreset = when (unit) {
    RecurringFrequencyUnit.DAY -> CadencePreset.DAILY
    RecurringFrequencyUnit.WEEK -> CadencePreset.WEEKLY
    RecurringFrequencyUnit.MONTH -> CadencePreset.MONTHLY
    RecurringFrequencyUnit.YEAR -> CadencePreset.YEARLY
}

private fun computeAlignedDueDate(
    preset: CadencePreset,
    baseDate: LocalDate,
    weeklyDayOfWeek: Int,
    monthlyDayOfMonth: Int,
    yearlyMonth: Int,
    yearlyDay: Int,
): LocalDate = when (preset) {
    CadencePreset.DAILY -> baseDate
    CadencePreset.WEEKLY -> nextWeeklyDueDate(weeklyDayOfWeek, baseDate)
    CadencePreset.MONTHLY -> nextMonthlyDueDate(monthlyDayOfMonth, baseDate)
    CadencePreset.YEARLY -> nextYearlyDueDate(yearlyMonth, yearlyDay, baseDate)
}

internal fun nextWeeklyDueDate(dayOfWeek: Int, fromDate: LocalDate): LocalDate {
    val targetDay = DayOfWeek.of(dayOfWeek.coerceIn(1, 7))
    return fromDate.with(TemporalAdjusters.nextOrSame(targetDay))
}

internal fun nextMonthlyDueDate(dayOfMonth: Int, fromDate: LocalDate): LocalDate {
    val clampedDay = dayOfMonth.coerceIn(1, 31)
    val thisMonth = YearMonth.from(fromDate)
    val candidate = thisMonth.atDay(clampedDay.coerceAtMost(thisMonth.lengthOfMonth()))
    if (!candidate.isBefore(fromDate)) return candidate
    val nextMonth = thisMonth.plusMonths(1)
    return nextMonth.atDay(clampedDay.coerceAtMost(nextMonth.lengthOfMonth()))
}

internal fun nextYearlyDueDate(month: Int, dayOfMonth: Int, fromDate: LocalDate): LocalDate {
    val safeMonth = month.coerceIn(1, 12)
    val candidateYear = fromDate.year
    val candidateMonth = YearMonth.of(candidateYear, safeMonth)
    val candidate = candidateMonth.atDay(dayOfMonth.coerceAtMost(candidateMonth.lengthOfMonth()))
    if (!candidate.isBefore(fromDate)) return candidate
    val nextMonth = YearMonth.of(candidateYear + 1, safeMonth)
    return nextMonth.atDay(dayOfMonth.coerceAtMost(nextMonth.lengthOfMonth()))
}

private fun AccountsOverview.flattenAccounts(): List<Account> = buildList {
    groupedSections.forEach { section -> addAll(section.accounts) }
    addAll(ungroupedAccounts)
}
