package com.example.chrema.feature.budgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.feature.budgets.detail.BudgetDetailScreen
import com.example.chrema.feature.budgets.detail.BudgetDetailViewModel
import com.example.chrema.feature.budgets.form.AddBudgetScreen
import com.example.chrema.feature.budgets.form.AddBudgetViewModel
import com.example.chrema.feature.budgets.list.BudgetsScreen
import com.example.chrema.feature.budgets.list.BudgetsViewModel
import com.example.chrema.navigation.AddBudgetNavKey
import com.example.chrema.navigation.BudgetDetailNavKey
import com.example.chrema.navigation.BudgetsNavKey
import com.example.chrema.navigation.EditBudgetNavKey

fun EntryProviderScope<NavKey>.budgetsEntry(
    onAddBudget: (categoryId: Long?, amountText: String?) -> Unit,
    onBudgetClick: (budgetId: Long, yearMonthIso: String) -> Unit,
) {
    entry<BudgetsNavKey> {
        val budgetsViewModel: BudgetsViewModel = viewModel(factory = BudgetsViewModel.Factory)
        val uiState by budgetsViewModel.uiState.collectAsStateWithLifecycle()

        BudgetsScreen(
            uiState = uiState,
            onAddBudget = { onAddBudget(null, null) },
            onCreateBudgetForCategory = { categoryId, suggestedAmount ->
                onAddBudget(
                    categoryId,
                    suggestedAmount.stripTrailingZeros().toPlainString(),
                )
            },
            onBudgetClick = { budgetId ->
                onBudgetClick(budgetId, uiState.selectedMonth.toString())
            },
            onPreviousMonth = budgetsViewModel::onPreviousMonth,
            onNextMonth = budgetsViewModel::onNextMonth,
            onJumpToCurrentMonth = budgetsViewModel::onJumpToCurrentMonth,
            onSelectFilter = budgetsViewModel::onSelectFilter,
            onSelectSortField = budgetsViewModel::onSelectSortField,
            onToggleSortDirection = budgetsViewModel::onToggleSortDirection,
        )
    }
}

fun EntryProviderScope<NavKey>.budgetDetailEntry(
    onNavigateBack: () -> Unit,
    onEditBudget: (Long) -> Unit,
    onAddExpenseForCategory: (Long?) -> Unit,
    onTransactionClick: (Long) -> Unit,
) {
    entry<BudgetDetailNavKey> { (budgetId, yearMonthIso) ->
        val detailViewModel: BudgetDetailViewModel = viewModel(
            factory = BudgetDetailViewModel.factory(
                budgetId = budgetId,
                yearMonthIso = yearMonthIso,
            ),
        )
        val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()
        val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

        LaunchedEffect(uiState.isDeleted) {
            if (uiState.isDeleted) {
                currentOnNavigateBack()
            }
        }

        BudgetDetailScreen(
            uiState = uiState,
            adjustAmountState = detailViewModel.adjustAmountState,
            onNavigateBack = onNavigateBack,
            onEditBudget = { onEditBudget(budgetId) },
            onLogExpense = {
                val categoryId = uiState.item?.summary?.budget?.categories?.firstOrNull()?.id
                onAddExpenseForCategory(categoryId)
            },
            onTransactionClick = onTransactionClick,
            onPreviousCycle = detailViewModel::onPreviousCycle,
            onNextCycle = detailViewModel::onNextCycle,
            onOpenAdjustSheet = detailViewModel::onOpenAdjustSheet,
            onDismissAdjustSheet = detailViewModel::onDismissAdjustSheet,
            onApplyQuickDelta = detailViewModel::onApplyQuickDelta,
            onApplyMatchSpent = detailViewModel::onApplyMatchSpent,
            onConfirmAdjustLimit = detailViewModel::onConfirmAdjustLimit,
            onOpenDeleteDialog = detailViewModel::onOpenDeleteDialog,
            onDismissDeleteDialog = detailViewModel::onDismissDeleteDialog,
            onConfirmDelete = detailViewModel::onConfirmDelete,
        )
    }
}

fun EntryProviderScope<NavKey>.addBudgetEntry(
    onNavigateBack: () -> Unit,
) {
    entry<AddBudgetNavKey> { (initialCategoryId, initialAmountText) ->
        BudgetFormRoute(
            editingBudgetId = null,
            initialCategoryId = initialCategoryId,
            initialAmountText = initialAmountText,
            onNavigateBack = onNavigateBack,
        )
    }
}

fun EntryProviderScope<NavKey>.editBudgetEntry(
    onNavigateBack: () -> Unit,
) {
    entry<EditBudgetNavKey> { (budgetId) ->
        BudgetFormRoute(
            editingBudgetId = budgetId,
            initialCategoryId = null,
            initialAmountText = null,
            onNavigateBack = onNavigateBack,
        )
    }
}

@Composable
private fun BudgetFormRoute(
    editingBudgetId: Long?,
    initialCategoryId: Long?,
    initialAmountText: String?,
    onNavigateBack: () -> Unit,
) {
    val formViewModel: AddBudgetViewModel = viewModel(
        factory = AddBudgetViewModel.factory(
            editingBudgetId = editingBudgetId,
            initialCategoryId = initialCategoryId,
            initialAmountText = initialAmountText,
        ),
    )
    val uiState by formViewModel.uiState.collectAsStateWithLifecycle()
    val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            currentOnNavigateBack()
        }
    }

    AddBudgetScreen(
        uiState = uiState,
        nameState = formViewModel.nameState,
        amountState = formViewModel.amountState,
        noteState = formViewModel.noteState,
        newCategoryNameState = formViewModel.newCategoryNameState,
        onNavigateBack = onNavigateBack,
        onPeriodSelected = formViewModel::onPeriodSelected,
        onWeeklyResetDaySelected = formViewModel::onWeeklyResetDaySelected,
        onMonthlyResetDaySelected = formViewModel::onMonthlyResetDaySelected,
        onYearlyResetDateSelected = formViewModel::onYearlyResetDateSelected,
        onStartDateSelected = formViewModel::onStartDateSelected,
        onScopeModeSelected = formViewModel::onScopeModeSelected,
        onToggleCategory = formViewModel::onToggleCategory,
        onApplySuggestedAmount = formViewModel::onApplySuggestedAmount,
        onRolloverChanged = formViewModel::onRolloverChanged,
        onAlertThresholdChanged = formViewModel::onAlertThresholdChanged,
        onOpenCreateCategoryDialog = formViewModel::onOpenCreateCategoryDialog,
        onDismissCreateCategoryDialog = formViewModel::onDismissCreateCategoryDialog,
        onConfirmCreateCategory = formViewModel::onConfirmCreateCategory,
        onSaveBudget = formViewModel::onSaveBudget,
    )
}
