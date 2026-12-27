package com.example.chrema.feature.transactions.editor

import androidx.compose.runtime.Immutable
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.components.NameValidationError
import java.time.LocalDate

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
    val selectedCategory: TransactionCategory? = null,
    val selectedAccount: Account? = null,
    val selectedDestinationAccount: Account? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val accounts: List<Account> = emptyList(),
    val availableCategories: List<TransactionCategory> = emptyList(),
    val canRecordTransfer: Boolean = false,
    val canSave: Boolean = false,
    val amountError: TransactionAmountError? = null,
    val accountError: TransactionAccountError? = null,
    val destinationAccountError: TransactionDestinationAccountError? = null,
    val isCreateCategoryDialogOpen: Boolean = false,
    val createCategoryError: NameValidationError? = null,
    val isCreatingCategory: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)
