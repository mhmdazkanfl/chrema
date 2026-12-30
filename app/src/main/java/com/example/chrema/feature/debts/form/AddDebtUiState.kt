package com.example.chrema.feature.debts.form

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.DebtCategory
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.repository.Account
import java.time.LocalDate

enum class DebtFormError {
    BLANK,
    INVALID,
}

@Immutable
data class AddDebtUiState(
    val isEditMode: Boolean = false,
    val isLoadingDebt: Boolean = false,
    val direction: DebtDirection = DebtDirection.RECEIVABLE,
    val selectedCategory: DebtCategory = DebtCategory.SHARED_EXPENSE,
    val occurredDate: LocalDate = LocalDate.now(),
    val dueDate: LocalDate? = null,
    val includeInNetWorth: Boolean = true,
    val selectedAccountId: Long? = null,
    val availableAccounts: List<Account> = emptyList(),
    val recentPeople: List<String> = emptyList(),
    val counterpartyError: DebtFormError? = null,
    val titleError: DebtFormError? = null,
    val amountError: DebtFormError? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)
