package com.example.chrema.feature.liabilities

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.feature.liabilities.detail.LiabilityDetailScreen
import com.example.chrema.feature.liabilities.detail.LiabilityDetailViewModel
import com.example.chrema.feature.liabilities.form.AddLiabilityScreen
import com.example.chrema.feature.liabilities.form.AddLiabilityViewModel
import com.example.chrema.feature.liabilities.list.LiabilitiesScreen
import com.example.chrema.feature.liabilities.list.LiabilitiesViewModel
import com.example.chrema.navigation.AddLiabilityNavKey
import com.example.chrema.navigation.EditLiabilityNavKey
import com.example.chrema.navigation.LiabilitiesNavKey
import com.example.chrema.navigation.LiabilityDetailNavKey

fun EntryProviderScope<NavKey>.liabilitiesEntry(
    onAddLiability: () -> Unit,
    onLiabilityClick: (Long) -> Unit,
) {
    entry<LiabilitiesNavKey> {
        val liabilitiesViewModel: LiabilitiesViewModel = viewModel(factory = LiabilitiesViewModel.Factory)
        val uiState by liabilitiesViewModel.uiState.collectAsStateWithLifecycle()

        LiabilitiesScreen(
            uiState = uiState,
            onAddLiability = onAddLiability,
            onLiabilityClick = onLiabilityClick,
            onToggleValuesVisibility = liabilitiesViewModel::onToggleValuesVisibility,
            onSelectCategory = liabilitiesViewModel::onSelectCategory,
            onSelectStatus = liabilitiesViewModel::onSelectStatus,
            onClearFilters = liabilitiesViewModel::onClearFilters,
            onSelectStrategy = liabilitiesViewModel::onSelectStrategy,
            onSelectSortField = liabilitiesViewModel::onSelectSortField,
            onToggleSortDirection = liabilitiesViewModel::onToggleSortDirection,
        )
    }
}

fun EntryProviderScope<NavKey>.liabilityDetailEntry(
    onNavigateBack: () -> Unit,
    onEditLiability: (Long) -> Unit,
) {
    entry<LiabilityDetailNavKey> { (liabilityId) ->
        val detailViewModel: LiabilityDetailViewModel = viewModel(
            factory = LiabilityDetailViewModel.factory(liabilityId = liabilityId),
        )
        val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()
        val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

        LaunchedEffect(uiState.isDeleted) {
            if (uiState.isDeleted) {
                currentOnNavigateBack()
            }
        }

        LiabilityDetailScreen(
            uiState = uiState,
            paymentAmountState = detailViewModel.paymentAmountState,
            paymentInterestState = detailViewModel.paymentInterestState,
            paymentNoteState = detailViewModel.paymentNoteState,
            adjustAmountState = detailViewModel.adjustAmountState,
            adjustNoteState = detailViewModel.adjustNoteState,
            onNavigateBack = onNavigateBack,
            onEditLiability = { onEditLiability(liabilityId) },
            onOpenPaymentSheet = detailViewModel::onOpenPaymentSheet,
            onDismissPaymentSheet = detailViewModel::onDismissPaymentSheet,
            onApplyPaymentPreset = detailViewModel::onApplyPaymentPreset,
            onPaymentDateSelected = detailViewModel::onPaymentDateSelected,
            onPaymentAccountSelected = detailViewModel::onPaymentAccountSelected,
            onConfirmPayment = detailViewModel::onConfirmPayment,
            onOpenAdjustSheet = detailViewModel::onOpenAdjustSheet,
            onDismissAdjustSheet = detailViewModel::onDismissAdjustSheet,
            onAdjustModeSelected = detailViewModel::onAdjustModeSelected,
            onAdjustDateSelected = detailViewModel::onAdjustDateSelected,
            onConfirmAdjustBalance = detailViewModel::onConfirmAdjustBalance,
            onDeleteHistoryEntry = detailViewModel::onDeleteHistoryEntry,
            onToggleIncludeInNetWorth = detailViewModel::onToggleIncludeInNetWorth,
            onOpenDeleteDialog = detailViewModel::onOpenDeleteDialog,
            onDismissDeleteDialog = detailViewModel::onDismissDeleteDialog,
            onConfirmDelete = detailViewModel::onConfirmDelete,
        )
    }
}

fun EntryProviderScope<NavKey>.addLiabilityEntry(
    onNavigateBack: () -> Unit,
) {
    entry<AddLiabilityNavKey> {
        LiabilityFormRoute(
            editingLiabilityId = null,
            onNavigateBack = onNavigateBack,
        )
    }
}

fun EntryProviderScope<NavKey>.editLiabilityEntry(
    onNavigateBack: () -> Unit,
) {
    entry<EditLiabilityNavKey> { (liabilityId) ->
        LiabilityFormRoute(
            editingLiabilityId = liabilityId,
            onNavigateBack = onNavigateBack,
        )
    }
}

@Composable
private fun LiabilityFormRoute(
    editingLiabilityId: Long?,
    onNavigateBack: () -> Unit,
) {
    val formViewModel: AddLiabilityViewModel = viewModel(
        factory = AddLiabilityViewModel.factory(editingLiabilityId = editingLiabilityId),
    )
    val uiState by formViewModel.uiState.collectAsStateWithLifecycle()
    val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            currentOnNavigateBack()
        }
    }

    AddLiabilityScreen(
        uiState = uiState,
        nameState = formViewModel.nameState,
        lenderState = formViewModel.lenderState,
        currentBalanceState = formViewModel.currentBalanceState,
        originalAmountState = formViewModel.originalAmountState,
        creditLimitState = formViewModel.creditLimitState,
        aprState = formViewModel.aprState,
        minPaymentState = formViewModel.minPaymentState,
        noteState = formViewModel.noteState,
        onNavigateBack = onNavigateBack,
        onCategorySelected = formViewModel::onCategorySelected,
        onTypeSelected = formViewModel::onTypeSelected,
        onDueDaySelected = formViewModel::onDueDaySelected,
        onStartedDateSelected = formViewModel::onStartedDateSelected,
        onTargetPayoffDateSelected = formViewModel::onTargetPayoffDateSelected,
        onIncludeInNetWorthChanged = formViewModel::onIncludeInNetWorthChanged,
        onSaveLiability = formViewModel::onSaveLiability,
    )
}
