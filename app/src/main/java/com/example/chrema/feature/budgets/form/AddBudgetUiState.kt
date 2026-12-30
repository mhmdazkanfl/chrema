package com.example.chrema.feature.budgets.form

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.ui.components.NameValidationError
import java.math.BigDecimal
import java.time.LocalDate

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
    val startDate: LocalDate = LocalDate.now().withDayOfMonth(1),
    val isAllExpenses: Boolean = false,
    val selectedCategoryIds: Set<Long> = emptySet(),
    val availableCategories: List<TransactionCategory> = emptyList(),
    val rolloverEnabled: Boolean = false,
    val alertThresholdPercent: Int = 80,
    val recentSpendEstimate: BigDecimal? = null,
    val suggestedAmounts: List<BigDecimal> = emptyList(),
    val nameError: BudgetNameError? = null,
    val amountError: BudgetAmountError? = null,
    val scopeError: BudgetScopeError? = null,
    val isCreateCategoryDialogOpen: Boolean = false,
    val createCategoryError: NameValidationError? = null,
    val isCreatingCategory: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)
