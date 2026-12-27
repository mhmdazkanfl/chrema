package com.example.chrema.feature.accounts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.feature.accounts.detail.AccountDetailScreen
import com.example.chrema.feature.accounts.detail.AccountDetailViewModel
import com.example.chrema.feature.accounts.form.AddAccountScreen
import com.example.chrema.feature.accounts.form.AddAccountViewModel
import com.example.chrema.feature.accounts.groups.ManageAccountGroupsScreen
import com.example.chrema.feature.accounts.groups.ManageAccountGroupsViewModel
import com.example.chrema.feature.accounts.list.AccountsScreen
import com.example.chrema.feature.accounts.list.AccountsViewModel
import com.example.chrema.navigation.AccountDetailNavKey
import com.example.chrema.navigation.AccountsNavKey
import com.example.chrema.navigation.AddAccountNavKey
import com.example.chrema.navigation.EditAccountNavKey
import com.example.chrema.navigation.ManageAccountGroupsNavKey

fun EntryProviderScope<NavKey>.accountsEntry(
    onAddAccount: () -> Unit,
    onAccountClick: (Long) -> Unit,
    onManageGroups: () -> Unit,
) {
    entry<AccountsNavKey> {
        val accountsViewModel: AccountsViewModel = viewModel(factory = AccountsViewModel.Factory)
        val uiState by accountsViewModel.uiState.collectAsStateWithLifecycle()

        AccountsScreen(
            uiState = uiState,
            onAddAccount = onAddAccount,
            onAccountClick = onAccountClick,
            onManageGroups = onManageGroups,
        )
    }
}

fun EntryProviderScope<NavKey>.accountDetailEntry(
    onNavigateBack: () -> Unit,
    onEditAccount: (Long) -> Unit,
    onAddTransactionForAccount: (Long) -> Unit,
    onTransactionClick: (Long) -> Unit,
) {
    entry<AccountDetailNavKey> { (accountId) ->
        val detailViewModel: AccountDetailViewModel = viewModel(
            factory = AccountDetailViewModel.factory(accountId = accountId),
        )
        val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()

        AccountDetailScreen(
            uiState = uiState,
            onNavigateBack = onNavigateBack,
            onEditAccount = { onEditAccount(accountId) },
            onAddTransaction = { onAddTransactionForAccount(accountId) },
            onTransactionClick = onTransactionClick,
        )
    }
}

fun EntryProviderScope<NavKey>.addAccountEntry(
    onNavigateBack: () -> Unit,
) {
    entry<AddAccountNavKey> {
        AccountFormRoute(
            accountId = null,
            onNavigateBack = onNavigateBack,
        )
    }
}

fun EntryProviderScope<NavKey>.editAccountEntry(
    onNavigateBack: () -> Unit,
) {
    entry<EditAccountNavKey> { (accountId) ->
        AccountFormRoute(
            accountId = accountId,
            onNavigateBack = onNavigateBack,
        )
    }
}

fun EntryProviderScope<NavKey>.manageAccountGroupsEntry(
    onNavigateBack: () -> Unit,
) {
    entry<ManageAccountGroupsNavKey> {
        val manageViewModel: ManageAccountGroupsViewModel = viewModel(
            factory = ManageAccountGroupsViewModel.Factory,
        )
        val uiState by manageViewModel.uiState.collectAsStateWithLifecycle()

        ManageAccountGroupsScreen(
            uiState = uiState,
            dialogGroupNameState = manageViewModel.dialogGroupNameState,
            onNavigateBack = onNavigateBack,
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

@Composable
private fun AccountFormRoute(
    accountId: Long?,
    onNavigateBack: () -> Unit,
) {
    val addAccountViewModel: AddAccountViewModel = viewModel(
        factory = AddAccountViewModel.factory(accountId = accountId),
    )
    val uiState by addAccountViewModel.uiState.collectAsStateWithLifecycle()
    val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            currentOnNavigateBack()
        }
    }

    AddAccountScreen(
        uiState = uiState,
        nameState = addAccountViewModel.nameState,
        balanceState = addAccountViewModel.balanceState,
        descriptionState = addAccountViewModel.descriptionState,
        newGroupNameState = addAccountViewModel.newGroupNameState,
        onNavigateBack = onNavigateBack,
        onGroupSelected = addAccountViewModel::onGroupSelected,
        onOpenCreateGroupDialog = addAccountViewModel::onOpenCreateGroupDialog,
        onDismissCreateGroupDialog = addAccountViewModel::onDismissCreateGroupDialog,
        onConfirmCreateGroup = addAccountViewModel::onConfirmCreateGroup,
        onSaveAccount = addAccountViewModel::onSaveAccount,
    )
}
