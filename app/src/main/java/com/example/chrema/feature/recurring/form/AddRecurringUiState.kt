package com.example.chrema.feature.recurring.form

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.RecurringFrequencyUnit
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.ui.components.NameValidationError
import java.time.LocalDate

enum class CadencePreset(
    val unit: RecurringFrequencyUnit,
    val intervalCount: Int = 1,
) {
    DAILY(RecurringFrequencyUnit.DAY),
    WEEKLY(RecurringFrequencyUnit.WEEK),
    MONTHLY(RecurringFrequencyUnit.MONTH),
    YEARLY(RecurringFrequencyUnit.YEAR),
}

enum class RecurringEndMode {
    NEVER,
    ON_DATE,
    AFTER_COUNT,
}

@Immutable
data class AddRecurringUiState(
    val isEditMode: Boolean = false,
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
    val availableAccounts: List<Account> = emptyList(),
    val selectedAccountId: Long? = null,
    val selectedDestinationAccountId: Long? = null,
    val availableCategories: List<TransactionCategory> = emptyList(),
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
) {
    val selectedAccount: Account?
        get() = selectedAccountId?.let { id -> availableAccounts.firstOrNull { it.id == id } }

    val selectedDestinationAccount: Account?
        get() = selectedDestinationAccountId?.let { id ->
            availableAccounts.firstOrNull { it.id == id }
        }

    val canEnableAutoPay: Boolean
        get() {
            if (isVariableAmount) return false
            return when (kind) {
                RecurringKind.TRANSFER -> (selectedAccountId != null) &&
                    (selectedDestinationAccountId != null) &&
                    (selectedAccountId != selectedDestinationAccountId)
                RecurringKind.BILL, RecurringKind.SUBSCRIPTION, RecurringKind.INCOME ->
                    selectedAccountId != null
            }
        }
}
