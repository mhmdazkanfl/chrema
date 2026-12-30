package com.example.chrema.feature.transactions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.feature.transactions.categories.ManageCategoriesScreen
import com.example.chrema.feature.transactions.categories.ManageCategoriesViewModel
import com.example.chrema.feature.transactions.detail.TransactionDetailScreen
import com.example.chrema.feature.transactions.detail.TransactionDetailViewModel
import com.example.chrema.feature.transactions.editor.AddTransactionScreen
import com.example.chrema.feature.transactions.editor.AddTransactionViewModel
import com.example.chrema.feature.transactions.list.TransactionsActions
import com.example.chrema.feature.transactions.list.TransactionsScreen
import com.example.chrema.feature.transactions.list.TransactionsViewModel
import com.example.chrema.navigation.AddTransactionNavKey
import com.example.chrema.navigation.EditTransactionNavKey
import com.example.chrema.navigation.ManageCategoriesNavKey
import com.example.chrema.navigation.TransactionDetailNavKey
import com.example.chrema.navigation.TransactionsNavKey

fun EntryProviderScope<NavKey>.transactionsEntry(
    onAddTransaction: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onAddAccount: () -> Unit,
    onManageCategories: () -> Unit,
) {
    entry<TransactionsNavKey> {
        val transactionsViewModel: TransactionsViewModel = viewModel(
            factory = TransactionsViewModel.Factory,
        )
        val uiState by transactionsViewModel.uiState.collectAsStateWithLifecycle()
        val actions = remember(
            transactionsViewModel,
            onAddTransaction,
            onTransactionClick,
            onAddAccount,
            onManageCategories,
        ) {
            TransactionsActions(
                onAddTransaction = onAddTransaction,
                onTransactionClick = onTransactionClick,
                onAddAccount = onAddAccount,
                onManageCategories = onManageCategories,
                onClearSearchQuery = transactionsViewModel::onClearSearchQuery,
                onSelectType = transactionsViewModel::onSelectType,
                onApplyFilters = transactionsViewModel::onApplyFilters,
                onRemoveAccountFilter = transactionsViewModel::onRemoveAccountFilter,
                onRemoveCategoryFilter = transactionsViewModel::onRemoveCategoryFilter,
                onClearSheetFilters = transactionsViewModel::onClearSheetFilters,
                onSelectDateFilter = transactionsViewModel::onSelectDateFilter,
                onStepMonth = transactionsViewModel::onStepMonth,
                onSelectSortField = transactionsViewModel::onSelectSortField,
                onToggleSortDirection = transactionsViewModel::onToggleSortDirection,
                onResetSecondaryFilters = transactionsViewModel::onResetSecondaryFilters,
                onViewAllTime = transactionsViewModel::onViewAllTime,
                onDeleteTransaction = transactionsViewModel::onDeleteTransaction,
                onUndoDelete = transactionsViewModel::onUndoDelete,
                onDismissUndoDelete = transactionsViewModel::onDismissUndoDelete,
            )
        }

        TransactionsScreen(
            uiState = uiState,
            searchQueryState = transactionsViewModel.searchQueryState,
            actions = actions,
        )
    }
}

fun EntryProviderScope<NavKey>.manageCategoriesEntry(
    onNavigateBack: () -> Unit,
) {
    entry<ManageCategoriesNavKey> {
        val manageViewModel: ManageCategoriesViewModel = viewModel(
            factory = ManageCategoriesViewModel.Factory,
        )
        val uiState by manageViewModel.uiState.collectAsStateWithLifecycle()

        ManageCategoriesScreen(
            uiState = uiState,
            dialogCategoryNameState = manageViewModel.dialogCategoryNameState,
            onNavigateBack = onNavigateBack,
            onSelectType = manageViewModel::onSelectType,
            onOpenCreateDialog = manageViewModel::onOpenCreateDialog,
            onOpenRenameDialog = manageViewModel::onOpenRenameDialog,
            onOpenDeleteDialog = manageViewModel::onOpenDeleteDialog,
            onDismissDialog = manageViewModel::onDismissDialog,
            onConfirmCreate = manageViewModel::onConfirmCreate,
            onConfirmRename = manageViewModel::onConfirmRename,
            onConfirmDelete = manageViewModel::onConfirmDelete,
        )
    }
}

fun EntryProviderScope<NavKey>.addTransactionEntry(
    onNavigateBack: () -> Unit,
    onAddAccount: () -> Unit,
) {
    entry<AddTransactionNavKey> { (initialAccountId, duplicateFromTransactionId, initialCategoryId) ->
        TransactionFormRoute(
            editingTransactionId = null,
            duplicateFromTransactionId = duplicateFromTransactionId,
            initialAccountId = initialAccountId,
            initialCategoryId = initialCategoryId,
            onNavigateBack = onNavigateBack,
            onAddAccount = onAddAccount,
        )
    }
}

fun EntryProviderScope<NavKey>.editTransactionEntry(
    onNavigateBack: () -> Unit,
    onAddAccount: () -> Unit,
) {
    entry<EditTransactionNavKey> { (transactionId) ->
        TransactionFormRoute(
            editingTransactionId = transactionId,
            duplicateFromTransactionId = null,
            initialAccountId = null,
            initialCategoryId = null,
            onNavigateBack = onNavigateBack,
            onAddAccount = onAddAccount,
        )
    }
}

fun EntryProviderScope<NavKey>.transactionDetailEntry(
    onNavigateBack: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onDuplicateTransaction: (Long) -> Unit,
    onMakeRecurring: (Long) -> Unit,
    onAccountClick: (Long) -> Unit,
) {
    entry<TransactionDetailNavKey> { (transactionId) ->
        val detailViewModel: TransactionDetailViewModel = viewModel(
            factory = TransactionDetailViewModel.factory(transactionId = transactionId),
        )
        val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()
        val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

        LaunchedEffect(uiState.isDeleted) {
            if (uiState.isDeleted) {
                currentOnNavigateBack()
            }
        }

        TransactionDetailScreen(
            uiState = uiState,
            onNavigateBack = onNavigateBack,
            onEditTransaction = { onEditTransaction(transactionId) },
            onDuplicateTransaction = { onDuplicateTransaction(transactionId) },
            onMakeRecurring = { onMakeRecurring(transactionId) },
            onAccountClick = onAccountClick,
            onOpenDeleteDialog = detailViewModel::onOpenDeleteDialog,
            onDismissDeleteDialog = detailViewModel::onDismissDeleteDialog,
            onConfirmDelete = detailViewModel::onConfirmDelete,
        )
    }
}

@Composable
private fun TransactionFormRoute(
    editingTransactionId: Long?,
    duplicateFromTransactionId: Long?,
    initialAccountId: Long?,
    initialCategoryId: Long?,
    onNavigateBack: () -> Unit,
    onAddAccount: () -> Unit,
) {
    val formViewModel: AddTransactionViewModel = viewModel(
        factory = AddTransactionViewModel.factory(
            editingTransactionId = editingTransactionId,
            duplicateFromTransactionId = duplicateFromTransactionId,
            initialAccountId = initialAccountId,
            initialCategoryId = initialCategoryId,
        ),
    )
    val uiState by formViewModel.uiState.collectAsStateWithLifecycle()
    val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            currentOnNavigateBack()
        }
    }

    AddTransactionScreen(
        uiState = uiState,
        amountState = formViewModel.amountState,
        titleState = formViewModel.titleState,
        noteState = formViewModel.noteState,
        newCategoryNameState = formViewModel.newCategoryNameState,
        onNavigateBack = onNavigateBack,
        onAddAccount = onAddAccount,
        onTypeSelected = formViewModel::onTypeSelected,
        onCategorySelected = formViewModel::onCategorySelected,
        onOpenCreateCategoryDialog = formViewModel::onOpenCreateCategoryDialog,
        onDismissCreateCategoryDialog = formViewModel::onDismissCreateCategoryDialog,
        onConfirmCreateCategory = formViewModel::onConfirmCreateCategory,
        onAccountSelected = formViewModel::onAccountSelected,
        onDestinationAccountSelected = formViewModel::onDestinationAccountSelected,
        onSwapTransferAccounts = formViewModel::onSwapTransferAccounts,
        onDateSelected = formViewModel::onDateSelected,
        onSaveTransaction = formViewModel::onSaveTransaction,
    )
}
