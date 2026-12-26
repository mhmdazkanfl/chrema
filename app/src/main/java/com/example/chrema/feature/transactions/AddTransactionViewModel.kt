package com.example.chrema.feature.transactions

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
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.CreateTransactionCategoryResult
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionDraft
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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class TransactionAmountError {
    INVALID,
}

enum class TransactionAccountError {
    REQUIRED,
}

enum class TransactionDestinationAccountError {
    REQUIRED,
    SAME_AS_SOURCE,
}

@Immutable
data class AddTransactionUiState(
    val isEditMode: Boolean = false,
    val isLoadingTransaction: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val selectedCategoryId: Long? = null,
    val selectedAccountId: Long? = null,
    val selectedDestinationAccountId: Long? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val accounts: List<Account> = emptyList(),
    val availableCategories: List<TransactionCategory> = emptyList(),
    val amountError: TransactionAmountError? = null,
    val accountError: TransactionAccountError? = null,
    val destinationAccountError: TransactionDestinationAccountError? = null,
    val isCreateCategoryDialogOpen: Boolean = false,
    val createCategoryError: ManageCategoryNameError? = null,
    val isCreatingCategory: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
) {
    val selectedCategory: TransactionCategory?
        get() = availableCategories.firstOrNull { (id) -> id == selectedCategoryId }

    val selectedAccount: Account?
        get() = accounts.firstOrNull { (id) -> id == selectedAccountId }

    val selectedDestinationAccount: Account?
        get() = accounts.firstOrNull { (id) -> id == selectedDestinationAccountId }

    val canRecordTransfer: Boolean
        get() = accounts.size >= 2
}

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
    val createCategoryError: ManageCategoryNameError? = null,
    val isCreatingCategory: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

class AddTransactionViewModel(
    accountsRepository: AccountsRepository,
    private val transactionsRepository: TransactionsRepository,
    private val editingTransactionId: Long? = null,
    private val duplicateFromTransactionId: Long? = null,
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
        viewModelScope.launch {
            snapshotFlow { amountState.text.toString() }
                .drop(1)
                .collect {
                    if (formState.value.amountError != null) {
                        formState.update { current -> current.copy(amountError = null) }
                    }
                }
        }

        viewModelScope.launch {
            snapshotFlow { newCategoryNameState.text.toString() }
                .drop(1)
                .collect {
                    if (formState.value.createCategoryError != null) {
                        formState.update { current -> current.copy(createCategoryError = null) }
                    }
                }
        }

        val sourceId = editingTransactionId ?: duplicateFromTransactionId
        if (sourceId != null) {
            viewModelScope.launch {
                val existing = transactionsRepository.getTransaction(sourceId)
                if (existing != null) {
                    amountState.setTextAndPlaceCursorAtEnd(
                        existing.amount.stripTrailingZeros().toPlainString(),
                    )
                    titleState.setTextAndPlaceCursorAtEnd(existing.title)
                    noteState.setTextAndPlaceCursorAtEnd(existing.note)
                }
                formState.update { current ->
                    if (existing != null) {
                        val zoned = Instant.ofEpochMilli(existing.occurredAt)
                            .atZone(ZoneId.systemDefault())
                        val targetDate = if (isEditMode) zoned.toLocalDate() else LocalDate.now()
                        val targetTime = if (isEditMode) zoned.toLocalTime() else null
                        current.copy(
                            isLoadingTransaction = false,
                            type = existing.type,
                            selectedCategoryId = existing.categoryId,
                            selectedAccountId = existing.accountId,
                            selectedDestinationAccountId = existing.destinationAccountId,
                            selectedDate = targetDate,
                            preservedTime = targetTime,
                        )
                    } else {
                        current.copy(isLoadingTransaction = false)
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
        val resolvedCategoryId = form.selectedCategoryId?.takeIf { selectedId ->
            availableCategories.any { category -> category.id == selectedId }
        }

        val resolvedAccountId = when {
            (form.selectedAccountId != null) && accounts.any { it.id == form.selectedAccountId } ->
                form.selectedAccountId
            !form.isLoadingTransaction -> accounts.firstOrNull()?.id
            else -> form.selectedAccountId
        }
        val resolvedDestinationId = when {
            form.type != TransactionType.TRANSFER -> form.selectedDestinationAccountId
            (form.selectedDestinationAccountId != null) &&
                accounts.any { it.id == form.selectedDestinationAccountId } ->
                form.selectedDestinationAccountId
            !form.isLoadingTransaction ->
                accounts.firstOrNull { it.id != resolvedAccountId }?.id
            else -> form.selectedDestinationAccountId
        }

        AddTransactionUiState(
            isEditMode = isEditMode,
            isLoadingTransaction = form.isLoadingTransaction,
            type = form.type,
            selectedCategoryId = resolvedCategoryId,
            selectedAccountId = resolvedAccountId,
            selectedDestinationAccountId = resolvedDestinationId,
            selectedDate = form.selectedDate,
            accounts = accounts,
            availableCategories = availableCategories,
            amountError = form.amountError,
            accountError = form.accountError,
            destinationAccountError = form.destinationAccountError,
            isCreateCategoryDialogOpen = form.isCreateCategoryDialogOpen,
            createCategoryError = form.createCategoryError,
            isCreatingCategory = form.isCreatingCategory,
            isSaving = form.isSaving,
            isSaved = form.isSaved,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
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
        formState.update { current ->
            current.copy(selectedCategoryId = categoryId)
        }
    }

    fun onOpenCreateCategoryDialog() {
        newCategoryNameState.clearText()
        formState.update { current ->
            current.copy(
                isCreateCategoryDialogOpen = true,
                createCategoryError = null,
            )
        }
    }

    fun onDismissCreateCategoryDialog() {
        if (formState.value.isCreatingCategory) return
        newCategoryNameState.clearText()
        formState.update { current ->
            current.copy(
                isCreateCategoryDialogOpen = false,
                createCategoryError = null,
            )
        }
    }

    fun onConfirmCreateCategory() {
        val current = formState.value
        if (current.isCreatingCategory || current.type == TransactionType.TRANSFER) return

        val trimmedName = newCategoryNameState.text.toString().trim()
        if (trimmedName.isEmpty()) {
            formState.update { state ->
                state.copy(createCategoryError = ManageCategoryNameError.BLANK)
            }
            return
        }

        viewModelScope.launch {
            formState.update { state ->
                state.copy(
                    isCreatingCategory = true,
                    createCategoryError = null,
                )
            }

            when (
                val result = transactionsRepository.createCategory(
                    name = trimmedName,
                    type = current.type,
                )
            ) {
                is CreateTransactionCategoryResult.Success -> {
                    newCategoryNameState.clearText()
                    formState.update { state ->
                        state.copy(
                            selectedCategoryId = result.category.id,
                            isCreateCategoryDialogOpen = false,
                            createCategoryError = null,
                            isCreatingCategory = false,
                        )
                    }
                }

                CreateTransactionCategoryResult.BlankName -> {
                    formState.update { state ->
                        state.copy(
                            createCategoryError = ManageCategoryNameError.BLANK,
                            isCreatingCategory = false,
                        )
                    }
                }

                CreateTransactionCategoryResult.DuplicateName -> {
                    formState.update { state ->
                        state.copy(
                            createCategoryError = ManageCategoryNameError.DUPLICATE,
                            isCreatingCategory = false,
                        )
                    }
                }
            }
        }
    }

    fun onAccountSelected(accountId: Long) {
        formState.update { current ->
            val currentDest = current.selectedDestinationAccountId
            val nextDest = if ((current.type == TransactionType.TRANSFER) && (currentDest == accountId)) {
                uiState.value.accounts.firstOrNull { it.id != accountId }?.id
            } else {
                currentDest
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
            current.copy(
                selectedDestinationAccountId = accountId,
                destinationAccountError = null,
            )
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

        val validAmount = checkNotNull(parsedAmount)
        val validAccountId = checkNotNull(accountId)
        val timeOfDay = formState.value.preservedTime ?: LocalTime.now()
        val occurredAtMillis = snapshot.selectedDate
            .atTime(timeOfDay)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val draft = TransactionDraft(
            type = snapshot.type,
            amount = validAmount,
            title = titleState.text.toString().trim(),
            note = noteState.text.toString().trim(),
            categoryId = if (snapshot.type == TransactionType.TRANSFER) {
                null
            } else {
                snapshot.selectedCategoryId
            },
            accountId = validAccountId,
            destinationAccountId = if (snapshot.type == TransactionType.TRANSFER) {
                destinationAccountId
            } else {
                null
            },
            occurredAt = occurredAtMillis,
        )

        viewModelScope.launch {
            formState.update { current -> current.copy(isSaving = true) }
            if (editingTransactionId != null) {
                transactionsRepository.updateTransaction(
                    transactionId = editingTransactionId,
                    draft = draft,
                )
            } else {
                transactionsRepository.createTransaction(draft)
            }
            formState.update { current ->
                current.copy(
                    isSaving = false,
                    isSaved = true,
                )
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(
            editingTransactionId: Long? = null,
            duplicateFromTransactionId: Long? = null,
            initialAccountId: Long? = null,
            initialCategoryId: Long? = null,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY],
                ) as ChremaApplication
                AddTransactionViewModel(
                    accountsRepository = application.appContainer.accountsRepository,
                    transactionsRepository = application.appContainer.transactionsRepository,
                    editingTransactionId = editingTransactionId,
                    duplicateFromTransactionId = duplicateFromTransactionId,
                    initialAccountId = initialAccountId,
                    initialCategoryId = initialCategoryId,
                )
            }
        }
    }
}
