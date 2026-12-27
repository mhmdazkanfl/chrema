package com.example.chrema.feature.transactions.editor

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
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.CreateTransactionCategoryResult
import com.example.chrema.data.repository.TransactionDraft
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import com.example.chrema.ui.components.NameValidationError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private data class AddTransactionFormState(
    val isLoadingTransaction: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val selectedCategoryId: Long? = null,
    val selectedAccountId: Long? = null,
    val selectedDestinationAccountId: Long? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val preservedTime: LocalTime? = null,
    val amountError: TransactionAmountError? = null,
    val accountError: TransactionAccountError? = null,
    val destinationAccountError: TransactionDestinationAccountError? = null,
    val isCreateCategoryDialogOpen: Boolean = false,
    val createCategoryError: NameValidationError? = null,
    val isCreatingCategory: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AddTransactionViewModel(
    accountsRepository: AccountsRepository,
    private val transactionsRepository: TransactionsRepository,
    private val editingTransactionId: Long? = null,
    duplicateFromTransactionId: Long? = null,
    initialAccountId: Long? = null,
    initialCategoryId: Long? = null,
) : ViewModel() {

    private val isEditMode: Boolean = editingTransactionId != null
    private val shouldLoadSource: Boolean = (editingTransactionId != null) || (duplicateFromTransactionId != null)

    private val formState = MutableStateFlow(
        AddTransactionFormState(
            isLoadingTransaction = shouldLoadSource,
            selectedCategoryId = initialCategoryId,
            selectedAccountId = initialAccountId,
        ),
    )

    val amountState: TextFieldState = TextFieldState()
    val titleState: TextFieldState = TextFieldState()
    val noteState: TextFieldState = TextFieldState()
    val newCategoryNameState: TextFieldState = TextFieldState()

    init {
        observeAndClearError(
            field = amountState,
            hasError = { it.amountError != null },
            clear = { it.copy(amountError = null) },
        )
        observeAndClearError(
            field = newCategoryNameState,
            hasError = { it.createCategoryError != null },
            clear = { it.copy(createCategoryError = null) },
        )

        val sourceId = editingTransactionId ?: duplicateFromTransactionId
        if (sourceId != null) {
            viewModelScope.launch {
                val existing = try {
                    transactionsRepository.getTransaction(sourceId)
                } finally {
                    formState.update { current -> current.copy(isLoadingTransaction = false) }
                }
                if (existing != null) {
                    amountState.setTextAndPlaceCursorAtEnd(
                        existing.amount.stripTrailingZeros().toPlainString(),
                    )
                    titleState.setTextAndPlaceCursorAtEnd(existing.title)
                    noteState.setTextAndPlaceCursorAtEnd(existing.note)
                    val zoned = Instant.ofEpochMilli(existing.occurredAt)
                        .atZone(ZoneId.systemDefault())
                    formState.update { current ->
                        current.copy(
                            type = existing.type,
                            selectedCategoryId = existing.categoryId,
                            selectedAccountId = existing.accountId,
                            selectedDestinationAccountId = existing.destinationAccountId,
                            selectedDate = if (isEditMode) zoned.toLocalDate() else LocalDate.now(),
                            preservedTime = if (isEditMode) zoned.toLocalTime() else null,
                        )
                    }
                }
            }
        }
    }

    val uiState: StateFlow<AddTransactionUiState> = combine(
        formState,
        accountsRepository.observeAllAccounts(),
        transactionsRepository.observeCategories(),
    ) { form, accounts, allCategories ->
        val availableCategories = if (form.type == TransactionType.TRANSFER) {
            emptyList()
        } else {
            allCategories.filter { category -> category.type == form.type }
        }
        val resolvedCategory = form.selectedCategoryId?.let { selectedId ->
            availableCategories.firstOrNull { category -> category.id == selectedId }
        }
        val resolvedAccount = when {
            form.selectedAccountId != null -> accounts.firstOrNull { it.id == form.selectedAccountId }
                ?: if (!form.isLoadingTransaction) accounts.firstOrNull() else null
            !form.isLoadingTransaction -> accounts.firstOrNull()
            else -> null
        }
        val resolvedDestination = when {
            form.type != TransactionType.TRANSFER ->
                accounts.firstOrNull { it.id == form.selectedDestinationAccountId }
            form.selectedDestinationAccountId != null ->
                accounts.firstOrNull { it.id == form.selectedDestinationAccountId }
                    ?: if (!form.isLoadingTransaction) {
                        accounts.firstOrNull { it.id != resolvedAccount?.id }
                    } else {
                        null
                    }
            !form.isLoadingTransaction -> accounts.firstOrNull { it.id != resolvedAccount?.id }
            else -> null
        }
        val canRecordTransfer = accounts.size >= 2
        val canSave = !form.isSaving &&
            !form.isLoadingTransaction &&
            accounts.isNotEmpty() &&
            ((form.type != TransactionType.TRANSFER) || canRecordTransfer)

        AddTransactionUiState(
            isEditMode = isEditMode,
            isLoadingTransaction = form.isLoadingTransaction,
            type = form.type,
            selectedCategoryId = resolvedCategory?.id,
            selectedAccountId = resolvedAccount?.id,
            selectedDestinationAccountId = resolvedDestination?.id,
            selectedCategory = resolvedCategory,
            selectedAccount = resolvedAccount,
            selectedDestinationAccount = resolvedDestination,
            selectedDate = form.selectedDate,
            accounts = accounts,
            availableCategories = availableCategories,
            canRecordTransfer = canRecordTransfer,
            canSave = canSave,
            amountError = form.amountError,
            accountError = form.accountError,
            destinationAccountError = form.destinationAccountError,
            isCreateCategoryDialogOpen = form.isCreateCategoryDialogOpen,
            createCategoryError = form.createCategoryError,
            isCreatingCategory = form.isCreatingCategory,
            isSaving = form.isSaving,
            isSaved = form.isSaved,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = AddTransactionUiState(
            isEditMode = isEditMode,
            isLoadingTransaction = shouldLoadSource,
            selectedAccountId = initialAccountId,
        ),
    )

    fun onTypeSelected(type: TransactionType) {
        formState.update { current ->
            if (current.type == type) {
                current
            } else {
                current.copy(
                    type = type,
                    selectedCategoryId = null,
                    destinationAccountError = null,
                )
            }
        }
    }

    fun onCategorySelected(categoryId: Long?) {
        formState.update { current -> current.copy(selectedCategoryId = categoryId) }
    }

    fun onOpenCreateCategoryDialog() {
        newCategoryNameState.clearText()
        formState.update { current ->
            current.copy(isCreateCategoryDialogOpen = true, createCategoryError = null)
        }
    }

    fun onDismissCreateCategoryDialog() {
        if (formState.value.isCreatingCategory) return
        newCategoryNameState.clearText()
        formState.update { current ->
            current.copy(isCreateCategoryDialogOpen = false, createCategoryError = null)
        }
    }

    fun onConfirmCreateCategory() {
        val current = formState.value
        if (current.isCreatingCategory || current.type == TransactionType.TRANSFER) return

        val trimmedName = newCategoryNameState.text.toString().trim()
        if (trimmedName.isEmpty()) {
            formState.update { state -> state.copy(createCategoryError = NameValidationError.BLANK) }
            return
        }

        viewModelScope.launch {
            formState.update { state ->
                state.copy(isCreatingCategory = true, createCategoryError = null)
            }
            val result = try {
                transactionsRepository.createCategory(name = trimmedName, type = current.type)
            } finally {
                formState.update { state -> state.copy(isCreatingCategory = false) }
            }

            when (result) {
                is CreateTransactionCategoryResult.Success -> {
                    newCategoryNameState.clearText()
                    formState.update { state ->
                        state.copy(
                            selectedCategoryId = result.category.id,
                            isCreateCategoryDialogOpen = false,
                            createCategoryError = null,
                        )
                    }
                }

                CreateTransactionCategoryResult.BlankName -> formState.update { state ->
                    state.copy(createCategoryError = NameValidationError.BLANK)
                }

                CreateTransactionCategoryResult.DuplicateName -> formState.update { state ->
                    state.copy(createCategoryError = NameValidationError.DUPLICATE)
                }
            }
        }
    }

    fun onAccountSelected(accountId: Long) {
        val knownAccounts = uiState.value.accounts
        formState.update { current ->
            val nextDest = if ((current.type == TransactionType.TRANSFER) &&
                (current.selectedDestinationAccountId == accountId)
            ) {
                knownAccounts.firstOrNull { it.id != accountId }?.id
            } else {
                current.selectedDestinationAccountId
            }
            current.copy(
                selectedAccountId = accountId,
                selectedDestinationAccountId = nextDest,
                accountError = null,
                destinationAccountError = null,
            )
        }
    }

    fun onDestinationAccountSelected(accountId: Long) {
        formState.update { current ->
            current.copy(selectedDestinationAccountId = accountId, destinationAccountError = null)
        }
    }

    fun onSwapTransferAccounts() {
        val snapshot = uiState.value
        val sourceId = snapshot.selectedAccountId ?: return
        val destId = snapshot.selectedDestinationAccountId ?: return
        formState.update { current ->
            current.copy(
                selectedAccountId = destId,
                selectedDestinationAccountId = sourceId,
                accountError = null,
                destinationAccountError = null,
            )
        }
    }

    fun onDateSelected(date: LocalDate) {
        formState.update { current -> current.copy(selectedDate = date) }
    }

    fun onSaveTransaction() {
        val snapshot = uiState.value
        if (snapshot.isLoadingTransaction || snapshot.isSaving || snapshot.isSaved) return

        val parsedAmount = parseCurrencyInput(amountState.text.toString())
        val amountError = if ((parsedAmount == null) || (parsedAmount <= BigDecimal.ZERO)) {
            TransactionAmountError.INVALID
        } else {
            null
        }
        val accountId = snapshot.selectedAccountId
        val accountError = if (accountId == null) TransactionAccountError.REQUIRED else null
        val destinationAccountId = snapshot.selectedDestinationAccountId
        val destinationError = if (snapshot.type == TransactionType.TRANSFER) {
            when (destinationAccountId) {
                null -> TransactionDestinationAccountError.REQUIRED
                accountId -> TransactionDestinationAccountError.SAME_AS_SOURCE
                else -> null
            }
        } else {
            null
        }

        if ((amountError != null) || (accountError != null) || (destinationError != null)) {
            formState.update { current ->
                current.copy(
                    amountError = amountError,
                    accountError = accountError,
                    destinationAccountError = destinationError,
                )
            }
            return
        }

        val timeOfDay = formState.value.preservedTime ?: LocalTime.now()
        val occurredAtMillis = snapshot.selectedDate
            .atTime(timeOfDay)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val draft = TransactionDraft(
            type = snapshot.type,
            amount = checkNotNull(parsedAmount),
            title = titleState.text.toString().trim(),
            note = noteState.text.toString().trim(),
            categoryId = if (snapshot.type == TransactionType.TRANSFER) null else snapshot.selectedCategoryId,
            accountId = checkNotNull(accountId),
            destinationAccountId = if (snapshot.type == TransactionType.TRANSFER) destinationAccountId else null,
            occurredAt = occurredAtMillis,
        )

        viewModelScope.launch {
            formState.update { current -> current.copy(isSaving = true) }
            var saved = false
            try {
                if (editingTransactionId != null) {
                    transactionsRepository.updateTransaction(editingTransactionId, draft)
                } else {
                    transactionsRepository.createTransaction(draft)
                }
                saved = true
            } finally {
                formState.update { current ->
                    current.copy(isSaving = false, isSaved = saved || current.isSaved)
                }
            }
        }
    }

    private fun observeAndClearError(
        field: TextFieldState,
        hasError: (AddTransactionFormState) -> Boolean,
        clear: (AddTransactionFormState) -> AddTransactionFormState,
    ) {
        viewModelScope.launch {
            formState
                .map(hasError)
                .distinctUntilChanged()
                .flatMapLatest { active ->
                    if (active) snapshotFlow { field.text.toString() }.drop(1) else emptyFlow()
                }
                .collect {
                    formState.update { current -> if (hasError(current)) clear(current) else current }
                }
        }
    }

    companion object {
        fun factory(
            editingTransactionId: Long? = null,
            duplicateFromTransactionId: Long? = null,
            initialAccountId: Long? = null,
            initialCategoryId: Long? = null,
        ): ViewModelProvider.Factory = chremaViewModelFactory { container ->
            AddTransactionViewModel(
                accountsRepository = container.accountsRepository,
                transactionsRepository = container.transactionsRepository,
                editingTransactionId = editingTransactionId,
                duplicateFromTransactionId = duplicateFromTransactionId,
                initialAccountId = initialAccountId,
                initialCategoryId = initialCategoryId,
            )
        }
    }
}
