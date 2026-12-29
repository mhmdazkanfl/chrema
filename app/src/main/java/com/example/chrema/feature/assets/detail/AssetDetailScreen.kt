package com.example.chrema.feature.assets.detail

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.AssetLiquidity
import com.example.chrema.data.repository.Asset
import com.example.chrema.data.repository.AssetValuation
import com.example.chrema.feature.assets.analytics.buildAssetSummary
import com.example.chrema.feature.assets.analytics.prepareValuationSeries
import com.example.chrema.feature.assets.components.AssetValuationChartCard
import com.example.chrema.feature.assets.components.labelRes
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaDeleteConfirmDialog
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AssetDetailScreen(
    uiState: AssetDetailUiState,
    valuationAmountState: TextFieldState,
    valuationNoteState: TextFieldState,
    onNavigateBack: () -> Unit,
    onEditAsset: () -> Unit,
    onOpenValuationSheet: () -> Unit,
    onDismissValuationSheet: () -> Unit,
    onValuationDateSelected: (LocalDate) -> Unit,
    onApplyQuickValuationMultiplier: (BigDecimal) -> Unit,
    onConfirmValuationUpdate: () -> Unit,
    onDeleteValuationEntry: (Long) -> Unit,
    onToggleIncludeInNetWorth: (Boolean) -> Unit,
    onOpenDeleteDialog: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val isScrolled by listState.rememberIsScrolledState()
    val locale = rememberAppLocale()
    val summary = uiState.summary
    val asset = summary?.asset

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = asset?.name ?: stringResource(R.string.asset_detail_title),
            subtitle = asset?.let { stringResource(it.category.labelRes()) },
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
            actions = {
                if (asset != null) {
                    IconButton(
                        onClick = onEditAsset,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit),
                            contentDescription = stringResource(R.string.asset_detail_edit),
                        )
                    }
                    IconButton(
                        onClick = onOpenDeleteDialog,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.padding(end = spacing.xs),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.asset_detail_delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
        )

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator()
                }
            }

            summary == null -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(spacing.screenHorizontal),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.asset_detail_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        top = spacing.screenTop,
                        bottom = spacing.screenBottom,
                    ),
                ) {
                    item(key = "asset_detail_hero", contentType = "detail_hero") {
                        AssetDetailHeroCard(
                            summary = summary,
                            locale = locale,
                            onUpdateValue = onOpenValuationSheet,
                            onEditDetails = onEditAsset,
                            modifier = Modifier.padding(bottom = spacing.sectionGap),
                        )
                    }

                    item(key = "asset_detail_chart", contentType = "valuation_chart") {
                        AssetValuationChartCard(
                            series = uiState.valuationSeries,
                            locale = locale,
                            modifier = Modifier.padding(bottom = spacing.sectionGap),
                        )
                    }

                    item(key = "asset_detail_metadata", contentType = "metadata_card") {
                        AssetDetailMetadataCard(
                            summary = summary,
                            locale = locale,
                            onToggleIncludeInNetWorth = onToggleIncludeInNetWorth,
                            modifier = Modifier.padding(bottom = spacing.sectionGapLarge),
                        )
                    }

                    item(key = "asset_detail_history_header", contentType = "section_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = spacing.sectionHeaderGap),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${stringResource(R.string.asset_detail_history_title)} · ${uiState.historyItems.size}",
                                style = MaterialTheme.typography.titleMediumEmphasized.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = spacing.sectionHeaderInset),
                            )

                            FilledTonalButton(
                                onClick = onOpenValuationSheet,
                                shapes = ButtonDefaults.shapes(),
                                contentPadding = spacing.compactButtonContentPadding,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_add),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(spacing.microGap))
                                Text(text = stringResource(R.string.asset_detail_history_add))
                            }
                        }
                    }

                    itemsIndexed(
                        items = uiState.historyItems,
                        key = { _, entry -> "valuation_${entry.valuation.id}" },
                        contentType = { _, _ -> "valuation_row" },
                    ) { index, historyItem ->
                        AssetValuationHistoryRow(
                            item = historyItem,
                            canDelete = uiState.canDeleteHistoryEntry,
                            shapes = ListItemDefaults.segmentedShapes(
                                index = index,
                                count = uiState.historyItems.size,
                            ),
                            locale = locale,
                            onDelete = { onDeleteValuationEntry(historyItem.valuation.id) },
                            modifier = Modifier
                                .animateItem()
                                .padding(
                                    bottom = if (index == uiState.historyItems.lastIndex) {
                                        spacing.none
                                    } else {
                                        ListItemDefaults.SegmentedGap
                                    },
                                ),
                        )
                    }
                }
            }
        }
    }

    if (uiState.isValuationSheetOpen && (asset != null)) {
        QuickUpdateValuationBottomSheet(
            assetName = asset.name,
            amountState = valuationAmountState,
            noteState = valuationNoteState,
            valuationDate = uiState.valuationDate,
            hasError = uiState.valuationAmountError,
            isSaving = uiState.isSavingValuation,
            locale = locale,
            onDateSelected = onValuationDateSelected,
            onApplyQuickMultiplier = onApplyQuickValuationMultiplier,
            onConfirm = onConfirmValuationUpdate,
            onDismissRequest = onDismissValuationSheet,
        )
    }

    if (uiState.isDeleteDialogOpen) {
        ChremaDeleteConfirmDialog(
            title = stringResource(R.string.asset_delete_dialog_title),
            message = stringResource(R.string.asset_delete_dialog_message),
            isSubmitting = uiState.isDeleting,
            onDismissRequest = onDismissDeleteDialog,
            onConfirm = onConfirmDelete,
        )
    }
}

@Preview(name = "Asset Detail - Light", showBackground = true)
@Preview(
    name = "Asset Detail - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AssetDetailScreenPreview() {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val t0 = today.minusMonths(18).atStartOfDay(zone).toInstant().toEpochMilli()
    val t1 = today.minusMonths(12).atStartOfDay(zone).toInstant().toEpochMilli()
    val t2 = today.minusMonths(6).atStartOfDay(zone).toInstant().toEpochMilli()
    val t3 = today.atStartOfDay(zone).toInstant().toEpochMilli()

    val valuations = listOf(
        AssetValuation(1L, 1L, BigDecimal("315000"), t0, "Purchase price", t0),
        AssetValuation(2L, 1L, BigDecimal("332000"), t1, "Annual appraisal", t1),
        AssetValuation(3L, 1L, BigDecimal("348000"), t2, "Neighborhood comps", t2),
        AssetValuation(4L, 1L, BigDecimal("365000"), t3, "Updated market estimate", t3),
    )
    val asset = Asset(
        id = 1L,
        name = "Primary Residence",
        category = AssetCategory.REAL_ESTATE,
        liquidity = AssetLiquidity.ILLIQUID,
        currentValue = BigDecimal("365000"),
        purchaseValue = BigDecimal("315000"),
        acquiredAt = t0,
        includeInNetWorth = true,
        note = "3BR townhouse, annual county appraisal",
        valuedAt = t3,
        createdAt = t0,
        valuations = valuations,
    )
    val summary = buildAssetSummary(asset = asset, totalPortfolioValue = BigDecimal("449900"))
    val history = listOf(
        AssetValuationHistoryItem(valuations[3], BigDecimal("17000"), 4.88, false),
        AssetValuationHistoryItem(valuations[2], BigDecimal("16000"), 4.82, false),
        AssetValuationHistoryItem(valuations[1], BigDecimal("17000"), 5.40, false),
        AssetValuationHistoryItem(valuations[0], null, null, true),
    )

    ChremaTheme {
        Surface {
            AssetDetailScreen(
                uiState = AssetDetailUiState(
                    isLoading = false,
                    summary = summary,
                    valuationSeries = prepareValuationSeries(asset),
                    historyItems = history,
                ),
                valuationAmountState = rememberTextFieldState("365000"),
                valuationNoteState = rememberTextFieldState(""),
                onNavigateBack = {},
                onEditAsset = {},
                onOpenValuationSheet = {},
                onDismissValuationSheet = {},
                onValuationDateSelected = {},
                onApplyQuickValuationMultiplier = {},
                onConfirmValuationUpdate = {},
                onDeleteValuationEntry = {},
                onToggleIncludeInNetWorth = {},
                onOpenDeleteDialog = {},
                onDismissDeleteDialog = {},
                onConfirmDelete = {},
            )
        }
    }
}
