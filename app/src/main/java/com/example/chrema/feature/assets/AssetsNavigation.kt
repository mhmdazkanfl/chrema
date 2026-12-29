package com.example.chrema.feature.assets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.feature.assets.detail.AssetDetailScreen
import com.example.chrema.feature.assets.detail.AssetDetailViewModel
import com.example.chrema.feature.assets.form.AddAssetScreen
import com.example.chrema.feature.assets.form.AddAssetViewModel
import com.example.chrema.feature.assets.list.AssetsScreen
import com.example.chrema.feature.assets.list.AssetsViewModel
import com.example.chrema.navigation.AddAssetNavKey
import com.example.chrema.navigation.AssetDetailNavKey
import com.example.chrema.navigation.AssetsNavKey
import com.example.chrema.navigation.EditAssetNavKey

fun EntryProviderScope<NavKey>.assetsEntry(
    onAddAsset: () -> Unit,
    onAssetClick: (Long) -> Unit,
) {
    entry<AssetsNavKey> {
        val assetsViewModel: AssetsViewModel = viewModel(factory = AssetsViewModel.Factory)
        val uiState by assetsViewModel.uiState.collectAsStateWithLifecycle()

        AssetsScreen(
            uiState = uiState,
            onAddAsset = onAddAsset,
            onAssetClick = onAssetClick,
            onToggleValuesVisibility = assetsViewModel::onToggleValuesVisibility,
            onSelectCategory = assetsViewModel::onSelectCategory,
            onSelectSortField = assetsViewModel::onSelectSortField,
            onToggleSortDirection = assetsViewModel::onToggleSortDirection,
        )
    }
}

fun EntryProviderScope<NavKey>.assetDetailEntry(
    onNavigateBack: () -> Unit,
    onEditAsset: (Long) -> Unit,
) {
    entry<AssetDetailNavKey> { (assetId) ->
        val detailViewModel: AssetDetailViewModel = viewModel(
            factory = AssetDetailViewModel.factory(assetId = assetId),
        )
        val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()
        val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

        LaunchedEffect(uiState.isDeleted) {
            if (uiState.isDeleted) {
                currentOnNavigateBack()
            }
        }

        AssetDetailScreen(
            uiState = uiState,
            valuationAmountState = detailViewModel.valuationAmountState,
            valuationNoteState = detailViewModel.valuationNoteState,
            onNavigateBack = onNavigateBack,
            onEditAsset = { onEditAsset(assetId) },
            onOpenValuationSheet = detailViewModel::onOpenValuationSheet,
            onDismissValuationSheet = detailViewModel::onDismissValuationSheet,
            onValuationDateSelected = detailViewModel::onValuationDateSelected,
            onApplyQuickValuationMultiplier = detailViewModel::onApplyQuickValuationMultiplier,
            onConfirmValuationUpdate = detailViewModel::onConfirmValuationUpdate,
            onDeleteValuationEntry = detailViewModel::onDeleteValuationEntry,
            onToggleIncludeInNetWorth = detailViewModel::onToggleIncludeInNetWorth,
            onOpenDeleteDialog = detailViewModel::onOpenDeleteDialog,
            onDismissDeleteDialog = detailViewModel::onDismissDeleteDialog,
            onConfirmDelete = detailViewModel::onConfirmDelete,
        )
    }
}

fun EntryProviderScope<NavKey>.addAssetEntry(
    onNavigateBack: () -> Unit,
) {
    entry<AddAssetNavKey> {
        AssetFormRoute(
            editingAssetId = null,
            onNavigateBack = onNavigateBack,
        )
    }
}

fun EntryProviderScope<NavKey>.editAssetEntry(
    onNavigateBack: () -> Unit,
) {
    entry<EditAssetNavKey> { (assetId) ->
        AssetFormRoute(
            editingAssetId = assetId,
            onNavigateBack = onNavigateBack,
        )
    }
}

@Composable
private fun AssetFormRoute(
    editingAssetId: Long?,
    onNavigateBack: () -> Unit,
) {
    val formViewModel: AddAssetViewModel = viewModel(
        factory = AddAssetViewModel.factory(editingAssetId = editingAssetId),
    )
    val uiState by formViewModel.uiState.collectAsStateWithLifecycle()
    val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            currentOnNavigateBack()
        }
    }

    AddAssetScreen(
        uiState = uiState,
        nameState = formViewModel.nameState,
        currentValueState = formViewModel.currentValueState,
        purchaseValueState = formViewModel.purchaseValueState,
        noteState = formViewModel.noteState,
        onNavigateBack = onNavigateBack,
        onCategorySelected = formViewModel::onCategorySelected,
        onLiquiditySelected = formViewModel::onLiquiditySelected,
        onAcquiredDateSelected = formViewModel::onAcquiredDateSelected,
        onIncludeInNetWorthChanged = formViewModel::onIncludeInNetWorthChanged,
        onSaveAsset = formViewModel::onSaveAsset,
    )
}
