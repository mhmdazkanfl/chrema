package com.example.chrema.feature.recurring

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.feature.recurring.detail.RecurringDetailScreen
import com.example.chrema.feature.recurring.detail.RecurringDetailViewModel
import com.example.chrema.feature.recurring.form.AddRecurringScreen
import com.example.chrema.feature.recurring.form.AddRecurringViewModel
import com.example.chrema.feature.recurring.list.RecurringBillsScreen
import com.example.chrema.feature.recurring.list.RecurringBillsViewModel
import com.example.chrema.navigation.AddRecurringNavKey
import com.example.chrema.navigation.EditRecurringNavKey
import com.example.chrema.navigation.RecurringBillsNavKey
import com.example.chrema.navigation.RecurringDetailNavKey

fun EntryProviderScope<NavKey>.recurringBillsEntry(
    onAddRecurring: () -> Unit,
    onRecurringClick: (Long) -> Unit,
) {
    entry<RecurringBillsNavKey> {
        val billsViewModel: RecurringBillsViewModel = viewModel(
            factory = RecurringBillsViewModel.Factory,
        )
        val uiState by billsViewModel.uiState.collectAsStateWithLifecycle()

        RecurringBillsScreen(
            uiState = uiState,
            quickAmountState = billsViewModel.quickAmountState,
            quickNoteState = billsViewModel.quickNoteState,
            onAddRecurring = onAddRecurring,
            onRecurringClick = onRecurringClick,
            onToggleValuesVisibility = billsViewModel::onToggleValuesVisibility,
            onDismissAutoPayBanner = billsViewModel::onDismissAutoPayBanner,
            onSelectViewMode = billsViewModel::onSelectViewMode,
            onSelectKind = billsViewModel::onSelectKind,
            onSelectStatus = billsViewModel::onSelectStatus,
            onClearFilters = billsViewModel::onClearFilters,
            onSelectSortField = billsViewModel::onSelectSortField,
            onToggleSortDirection = billsViewModel::onToggleSortDirection,
            onStepCalendarMonth = billsViewModel::onStepCalendarMonth,
            onSelectCalendarDate = billsViewModel::onSelectCalendarDate,
            onOpenQuickRecord = billsViewModel::onOpenQuickRecord,
            onOpenQuickRecordById = billsViewModel::onOpenQuickRecordById,
            onDismissQuickRecord = billsViewModel::onDismissQuickRecord,
            onQuickRecordDateSelected = billsViewModel::onQuickRecordDateSelected,
            onQuickRecordAccountSelected = billsViewModel::onQuickRecordAccountSelected,
            onQuickRecordDestinationAccountSelected =
                billsViewModel::onQuickRecordDestinationAccountSelected,
            onConfirmQuickRecord = billsViewModel::onConfirmQuickRecord,
            onSkipQuickRecordCycle = billsViewModel::onSkipQuickRecordCycle,
        )
    }
}

fun EntryProviderScope<NavKey>.recurringDetailEntry(
    onNavigateBack: () -> Unit,
    onEditRecurring: (Long) -> Unit,
    onOpenTransaction: (Long) -> Unit,
) {
    entry<RecurringDetailNavKey> { (recurringId) ->
        val detailViewModel: RecurringDetailViewModel = viewModel(
            factory = RecurringDetailViewModel.factory(recurringId = recurringId),
        )
        val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()
        val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

        LaunchedEffect(uiState.isDeleted) {
            if (uiState.isDeleted) {
                currentOnNavigateBack()
            }
        }

        RecurringDetailScreen(
            uiState = uiState,
            recordAmountState = detailViewModel.recordAmountState,
            recordNoteState = detailViewModel.recordNoteState,
            onNavigateBack = onNavigateBack,
            onEditRecurring = { onEditRecurring(recurringId) },
            onOpenTransaction = onOpenTransaction,
            onOpenRecordSheet = detailViewModel::onOpenRecordSheet,
            onDismissRecordSheet = detailViewModel::onDismissRecordSheet,
            onRecordDateSelected = detailViewModel::onRecordDateSelected,
            onRecordAccountSelected = detailViewModel::onRecordAccountSelected,
            onRecordDestinationAccountSelected = detailViewModel::onRecordDestinationAccountSelected,
            onConfirmRecord = detailViewModel::onConfirmRecord,
            onSkipNextCycle = detailViewModel::onSkipNextCycle,
            onPause = detailViewModel::onPause,
            onResume = detailViewModel::onResume,
            onToggleAutoPay = detailViewModel::onToggleAutoPay,
            onDeleteOccurrence = detailViewModel::onDeleteOccurrence,
            onOpenDeleteDialog = detailViewModel::onOpenDeleteDialog,
            onDismissDeleteDialog = detailViewModel::onDismissDeleteDialog,
            onConfirmDelete = detailViewModel::onConfirmDelete,
        )
    }
}

fun EntryProviderScope<NavKey>.addRecurringEntry(
    onNavigateBack: () -> Unit,
) {
    entry<AddRecurringNavKey> { navKey ->
        val initialKind = navKey.initialKind?.let { raw ->
            runCatching { RecurringKind.valueOf(raw) }.getOrNull()
        }
        RecurringFormRoute(
            editingRecurringId = null,
            initialKind = initialKind,
            fromTransactionId = navKey.fromTransactionId,
            onNavigateBack = onNavigateBack,
        )
    }
}

fun EntryProviderScope<NavKey>.editRecurringEntry(
    onNavigateBack: () -> Unit,
) {
    entry<EditRecurringNavKey> { (recurringId) ->
        RecurringFormRoute(
            editingRecurringId = recurringId,
            initialKind = null,
            fromTransactionId = null,
            onNavigateBack = onNavigateBack,
        )
    }
}

@Composable
private fun RecurringFormRoute(
    editingRecurringId: Long?,
    initialKind: RecurringKind?,
    fromTransactionId: Long?,
    onNavigateBack: () -> Unit,
) {
    val formViewModel: AddRecurringViewModel = viewModel(
        factory = AddRecurringViewModel.factory(
            editingRecurringId = editingRecurringId,
            initialKind = initialKind,
            fromTransactionId = fromTransactionId,
        ),
    )
    val uiState by formViewModel.uiState.collectAsStateWithLifecycle()
    val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            currentOnNavigateBack()
        }
    }

    AddRecurringScreen(
        uiState = uiState,
        titleState = formViewModel.titleState,
        amountState = formViewModel.amountState,
        noteState = formViewModel.noteState,
        endCountState = formViewModel.endCountState,
        newCategoryNameState = formViewModel.newCategoryNameState,
        onNavigateBack = onNavigateBack,
        onTransactionTypeSelected = formViewModel::onTransactionTypeSelected,
        onKindSelected = formViewModel::onKindSelected,
        onVariableAmountChanged = formViewModel::onVariableAmountChanged,
        onCadencePresetSelected = formViewModel::onCadencePresetSelected,
        onWeeklyDaySelected = formViewModel::onWeeklyDaySelected,
        onMonthlyDaySelected = formViewModel::onMonthlyDaySelected,
        onYearlyDateSelected = formViewModel::onYearlyDateSelected,
        onStartDateSelected = formViewModel::onStartDateSelected,
        onEndModeSelected = formViewModel::onEndModeSelected,
        onEndDateSelected = formViewModel::onEndDateSelected,
        onAccountSelected = formViewModel::onAccountSelected,
        onDestinationAccountSelected = formViewModel::onDestinationAccountSelected,
        onSwapTransferAccounts = formViewModel::onSwapTransferAccounts,
        onCategorySelected = formViewModel::onCategorySelected,
        onOpenCreateCategoryDialog = formViewModel::onOpenCreateCategoryDialog,
        onDismissCreateCategoryDialog = formViewModel::onDismissCreateCategoryDialog,
        onConfirmCreateCategory = formViewModel::onConfirmCreateCategory,
        onAutoPayChanged = formViewModel::onAutoPayChanged,
        onSave = formViewModel::onSave,
    )
}
