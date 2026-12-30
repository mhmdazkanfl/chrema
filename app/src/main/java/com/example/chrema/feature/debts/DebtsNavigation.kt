package com.example.chrema.feature.debts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.feature.debts.detail.DebtDetailScreen
import com.example.chrema.feature.debts.detail.DebtDetailViewModel
import com.example.chrema.feature.debts.form.AddDebtScreen
import com.example.chrema.feature.debts.form.AddDebtViewModel
import com.example.chrema.feature.debts.list.DebtsScreen
import com.example.chrema.feature.debts.list.DebtsViewModel
import com.example.chrema.navigation.AddDebtNavKey
import com.example.chrema.navigation.DebtDetailNavKey
import com.example.chrema.navigation.DebtsReceivablesNavKey
import com.example.chrema.navigation.EditDebtNavKey

fun EntryProviderScope<NavKey>.debtsReceivablesEntry(
    onAddDebt: () -> Unit,
    onDebtClick: (Long) -> Unit,
) {
    entry<DebtsReceivablesNavKey> {
        val debtsViewModel: DebtsViewModel = viewModel(factory = DebtsViewModel.Factory)
        val uiState by debtsViewModel.uiState.collectAsStateWithLifecycle()

        DebtsScreen(
            uiState = uiState,
            onAddDebt = onAddDebt,
            onDebtClick = onDebtClick,
            onToggleValuesVisibility = debtsViewModel::onToggleValuesVisibility,
            onSelectDirection = debtsViewModel::onSelectDirection,
            onSelectStatus = debtsViewModel::onSelectStatus,
            onSelectPerson = debtsViewModel::onSelectPerson,
            onClearFilters = debtsViewModel::onClearFilters,
            onSelectSortField = debtsViewModel::onSelectSortField,
            onToggleSortDirection = debtsViewModel::onToggleSortDirection,
        )
    }
}

fun EntryProviderScope<NavKey>.debtDetailEntry(
    onNavigateBack: () -> Unit,
    onEditDebt: (Long) -> Unit,
    onAddAnotherForPerson: (String) -> Unit,
) {
    entry<DebtDetailNavKey> { (debtId) ->
        val detailViewModel: DebtDetailViewModel = viewModel(
            factory = DebtDetailViewModel.factory(debtId = debtId),
        )
        val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()
        val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

        LaunchedEffect(uiState.isDeleted) {
            if (uiState.isDeleted) {
                currentOnNavigateBack()
            }
        }

        DebtDetailScreen(
            uiState = uiState,
            settlementAmountState = detailViewModel.settlementAmountState,
            settlementNoteState = detailViewModel.settlementNoteState,
            adjustAmountState = detailViewModel.adjustAmountState,
            adjustNoteState = detailViewModel.adjustNoteState,
            onNavigateBack = onNavigateBack,
            onEditDebt = { onEditDebt(debtId) },
            onAddAnotherForPerson = onAddAnotherForPerson,
            onOpenSettlementSheet = detailViewModel::onOpenSettlementSheet,
            onDismissSettlementSheet = detailViewModel::onDismissSettlementSheet,
            onApplySettlementPreset = detailViewModel::onApplySettlementPreset,
            onSettlementDateSelected = detailViewModel::onSettlementDateSelected,
            onSettlementAccountSelected = detailViewModel::onSettlementAccountSelected,
            onConfirmSettlement = detailViewModel::onConfirmSettlement,
            onOpenAdjustSheet = detailViewModel::onOpenAdjustSheet,
            onDismissAdjustSheet = detailViewModel::onDismissAdjustSheet,
            onAdjustModeSelected = detailViewModel::onAdjustModeSelected,
            onAdjustDateSelected = detailViewModel::onAdjustDateSelected,
            onAdjustAccountSelected = detailViewModel::onAdjustAccountSelected,
            onConfirmAdjust = detailViewModel::onConfirmAdjust,
            onDeleteHistoryEntry = detailViewModel::onDeleteHistoryEntry,
            onToggleIncludeInNetWorth = detailViewModel::onToggleIncludeInNetWorth,
            onOpenDeleteDialog = detailViewModel::onOpenDeleteDialog,
            onDismissDeleteDialog = detailViewModel::onDismissDeleteDialog,
            onConfirmDelete = detailViewModel::onConfirmDelete,
        )
    }
}

fun EntryProviderScope<NavKey>.addDebtEntry(
    onNavigateBack: () -> Unit,
) {
    entry<AddDebtNavKey> { navKey ->
        val direction = navKey.initialDirection?.let { raw ->
            runCatching { DebtDirection.valueOf(raw) }.getOrNull()
        }
        DebtFormRoute(
            editingDebtId = null,
            initialDirection = direction,
            initialCounterparty = navKey.initialCounterparty,
            onNavigateBack = onNavigateBack,
        )
    }
}

fun EntryProviderScope<NavKey>.editDebtEntry(
    onNavigateBack: () -> Unit,
) {
    entry<EditDebtNavKey> { (debtId) ->
        DebtFormRoute(
            editingDebtId = debtId,
            initialDirection = null,
            initialCounterparty = null,
            onNavigateBack = onNavigateBack,
        )
    }
}

@Composable
private fun DebtFormRoute(
    editingDebtId: Long?,
    initialDirection: DebtDirection?,
    initialCounterparty: String?,
    onNavigateBack: () -> Unit,
) {
    val formViewModel: AddDebtViewModel = viewModel(
        factory = AddDebtViewModel.factory(
            editingDebtId = editingDebtId,
            initialDirection = initialDirection,
            initialCounterparty = initialCounterparty,
        ),
    )
    val uiState by formViewModel.uiState.collectAsStateWithLifecycle()
    val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            currentOnNavigateBack()
        }
    }

    AddDebtScreen(
        uiState = uiState,
        counterpartyState = formViewModel.counterpartyState,
        titleState = formViewModel.titleState,
        amountState = formViewModel.amountState,
        noteState = formViewModel.noteState,
        onNavigateBack = onNavigateBack,
        onDirectionSelected = formViewModel::onDirectionSelected,
        onSelectRecentPerson = formViewModel::onSelectRecentPerson,
        onCategorySelected = formViewModel::onCategorySelected,
        onOccurredDateSelected = formViewModel::onOccurredDateSelected,
        onDueDateSelected = formViewModel::onDueDateSelected,
        onAccountSelected = formViewModel::onAccountSelected,
        onIncludeInNetWorthChanged = formViewModel::onIncludeInNetWorthChanged,
        onSaveDebt = formViewModel::onSaveDebt,
    )
}
