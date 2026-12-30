package com.example.chrema.feature.debts.form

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
import com.example.chrema.data.local.entity.DebtCategory
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.DebtsRepository
import com.example.chrema.data.repository.dueDate
import com.example.chrema.data.repository.occurredDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

private const val MAX_RECENT_PEOPLE = 30

private data class DebtFormDraftState(
    val isLoadingDebt: Boolean = false,
    val direction: DebtDirection = DebtDirection.RECEIVABLE,
    val selectedCategory: DebtCategory = DebtCategory.SHARED_EXPENSE,
    val occurredDate: LocalDate = LocalDate.now(),
    val dueDate: LocalDate? = null,
    val includeInNetWorth: Boolean = true,
    val selectedAccountId: Long? = null,
    val counterpartyError: DebtFormError? = null,
    val titleError: DebtFormError? = null,
    val amountError: DebtFormError? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

class AddDebtViewModel(
    private val editingDebtId: Long?,
    initialDirection: DebtDirection?,
    initialCounterparty: String?,
    private val debtsRepository: DebtsRepository,
    accountsRepository: AccountsRepository,
) : ViewModel() {

    val counterpartyState: TextFieldState = TextFieldState(initialText = initialCounterparty.orEmpty())
    val titleState: TextFieldState = TextFieldState()
    val amountState: TextFieldState = TextFieldState()
    val noteState: TextFieldState = TextFieldState()

    private val isEditMode: Boolean = editingDebtId != null
    private val draft = MutableStateFlow(
        DebtFormDraftState(
            isLoadingDebt = isEditMode,
            direction = initialDirection ?: DebtDirection.RECEIVABLE,
        ),
    )

    init {
        if (editingDebtId != null) {
            viewModelScope.launch {
                val existing = debtsRepository.getDebt(editingDebtId)
                if (existing != null) {
                    val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
                    counterpartyState.setTextAndPlaceCursorAtEnd(existing.counterpartyName)
                    titleState.setTextAndPlaceCursorAtEnd(existing.title)
                    amountState.setTextAndPlaceCursorAtEnd(
                        existing.remainingAmount.toCurrencyInputString(spec),
                    )
                    noteState.setTextAndPlaceCursorAtEnd(existing.note)
                    draft.update {
                        it.copy(
                            isLoadingDebt = false,
                            direction = existing.direction,
                            selectedCategory = existing.category,
                            occurredDate = existing.occurredDate(),
                            dueDate = existing.dueDate(),
                            includeInNetWorth = existing.includeInNetWorth,
                        )
                    }
                } else {
                    draft.update { it.copy(isLoadingDebt = false) }
                }
            }
        }
    }

    val uiState: StateFlow<AddDebtUiState> = combine(
        draft,
        accountsRepository.observeAccountsOverview(),
        debtsRepository.observeDebts(),
    ) { form, accountsOverview, allDebts ->
        val accounts = buildList {
            accountsOverview.groupedSections.forEach { addAll(it.accounts) }
            addAll(accountsOverview.ungroupedAccounts)
        }
        val recentPeople = allDebts
            .sortedByDescending { it.updatedAt }
            .map { it.counterpartyName.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(MAX_RECENT_PEOPLE)

        AddDebtUiState(
            isEditMode = isEditMode,
            isLoadingDebt = form.isLoadingDebt,
            direction = form.direction,
            selectedCategory = form.selectedCategory,
            occurredDate = form.occurredDate,
            dueDate = form.dueDate,
            includeInNetWorth = form.includeInNetWorth,
            selectedAccountId = form.selectedAccountId,
            availableAccounts = accounts,
            recentPeople = recentPeople,
            counterpartyError = form.counterpartyError,
            titleError = form.titleError,
            amountError = form.amountError,
            isSaving = form.isSaving,
            isSaved = form.isSaved,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = AddDebtUiState(
            isEditMode = isEditMode,
            isLoadingDebt = isEditMode,
            direction = initialDirection ?: DebtDirection.RECEIVABLE,
        ),
    )

    fun onDirectionSelected(direction: DebtDirection) {
        draft.update { it.copy(direction = direction) }
    }

    fun onSelectRecentPerson(name: String) {
        counterpartyState.setTextAndPlaceCursorAtEnd(name)
        draft.update { it.copy(counterpartyError = null) }
    }

    fun onCategorySelected(category: DebtCategory) {
        draft.update { it.copy(selectedCategory = category) }
    }

    fun onOccurredDateSelected(date: LocalDate) {
        draft.update { it.copy(occurredDate = date) }
    }

    fun onDueDateSelected(date: LocalDate?) {
        draft.update { it.copy(dueDate = date) }
    }

    fun onAccountSelected(accountId: Long?) {
        draft.update { it.copy(selectedAccountId = accountId) }
    }

    fun onIncludeInNetWorthChanged(include: Boolean) {
        draft.update { it.copy(includeInNetWorth = include) }
    }

    fun onSaveDebt() {
        val current = draft.value
        if (current.isSaving || current.isLoadingDebt) return

        val trimmedCounterparty = counterpartyState.text.toString().trim()
        val trimmedTitle = titleState.text.toString().trim()
        val parsedAmount = parseCurrencyInput(amountState.text.toString())

        val counterpartyErr = if (trimmedCounterparty.isEmpty()) DebtFormError.BLANK else null
        val titleErr = if (trimmedTitle.isEmpty()) DebtFormError.BLANK else null
        val amountErr = when {
            parsedAmount == null -> DebtFormError.INVALID
            isEditMode && (parsedAmount < BigDecimal.ZERO) -> DebtFormError.INVALID
            !isEditMode && (parsedAmount <= BigDecimal.ZERO) -> DebtFormError.INVALID
            else -> null
        }

        if ((counterpartyErr != null) || (titleErr != null) || (amountErr != null)) {
            draft.update {
                it.copy(
                    counterpartyError = counterpartyErr,
                    titleError = titleErr,
                    amountError = amountErr,
                )
            }
            return
        }

        val amount = requireNotNull(parsedAmount)
        val occurredMillis = current.occurredDate.toStoredEpochMillis()
        val dueMillis = current.dueDate?.toStoredEpochMillis()
        val trimmedNote = noteState.text.toString().trim()

        draft.update {
            it.copy(
                counterpartyError = null,
                titleError = null,
                amountError = null,
                isSaving = true,
            )
        }

        viewModelScope.launch {
            if (editingDebtId == null) {
                debtsRepository.createDebt(
                    direction = current.direction,
                    counterpartyName = trimmedCounterparty,
                    title = trimmedTitle,
                    category = current.selectedCategory,
                    amount = amount,
                    occurredAt = occurredMillis,
                    dueAt = dueMillis,
                    includeInNetWorth = current.includeInNetWorth,
                    accountId = current.selectedAccountId,
                    note = trimmedNote,
                )
            } else {
                debtsRepository.updateDebt(
                    debtId = editingDebtId,
                    direction = current.direction,
                    counterpartyName = trimmedCounterparty,
                    title = trimmedTitle,
                    category = current.selectedCategory,
                    remainingAmount = amount,
                    occurredAt = occurredMillis,
                    dueAt = dueMillis,
                    includeInNetWorth = current.includeInNetWorth,
                    note = trimmedNote,
                )
            }

            draft.update {
                it.copy(
                    isSaving = false,
                    isSaved = true,
                )
            }
        }
    }

    companion object {
        fun factory(
            editingDebtId: Long? = null,
            initialDirection: DebtDirection? = null,
            initialCounterparty: String? = null,
        ): ViewModelProvider.Factory = chremaViewModelFactory { container ->
            AddDebtViewModel(
                editingDebtId = editingDebtId,
                initialDirection = initialDirection,
                initialCounterparty = initialCounterparty,
                debtsRepository = container.debtsRepository,
                accountsRepository = container.accountsRepository,
            )
        }
    }
}

private fun LocalDate.toStoredEpochMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long {
    val today = LocalDate.now(zoneId)
    return if (this == today) {
        System.currentTimeMillis()
    } else {
        atTime(LocalTime.NOON).atZone(zoneId).toInstant().toEpochMilli()
    }
}
