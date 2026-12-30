package com.example.chrema.feature.liabilities.detail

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
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.LiabilityEntryType
import com.example.chrema.data.local.entity.LiabilityType
import com.example.chrema.data.repository.Liability
import com.example.chrema.data.repository.LiabilityEntry
import com.example.chrema.feature.liabilities.analytics.buildLiabilitySummary
import com.example.chrema.feature.liabilities.analytics.prepareLiabilityBalanceSeries
import com.example.chrema.feature.liabilities.components.LiabilityBalanceChartCard
import com.example.chrema.feature.liabilities.components.labelRes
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
fun LiabilityDetailScreen(
    uiState: LiabilityDetailUiState,
    paymentAmountState: TextFieldState,
    paymentInterestState: TextFieldState,
    paymentNoteState: TextFieldState,
    adjustAmountState: TextFieldState,
    adjustNoteState: TextFieldState,
    onNavigateBack: () -> Unit,
    onEditLiability: () -> Unit,
    onOpenPaymentSheet: () -> Unit,
    onDismissPaymentSheet: () -> Unit,
    onApplyPaymentPreset: (PaymentPreset) -> Unit,
    onPaymentDateSelected: (LocalDate) -> Unit,
    onPaymentAccountSelected: (Long?) -> Unit,
    onConfirmPayment: () -> Unit,
    onOpenAdjustSheet: () -> Unit,
    onDismissAdjustSheet: () -> Unit,
    onAdjustModeSelected: (BalanceAdjustMode) -> Unit,
    onAdjustDateSelected: (LocalDate) -> Unit,
    onConfirmAdjustBalance: () -> Unit,
    onDeleteHistoryEntry: (Long) -> Unit,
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
    val liability = summary?.liability

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = liability?.name ?: stringResource(R.string.liability_detail_title),
            subtitle = liability?.let { stringResource(it.category.labelRes()) },
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
            actions = {
                if (liability != null) {
                    IconButton(
                        onClick = onEditLiability,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit),
                            contentDescription = stringResource(R.string.liability_detail_edit),
                        )
                    }
                    IconButton(
                        onClick = onOpenDeleteDialog,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.padding(end = spacing.xs),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.liability_detail_delete),
                        )
                    }
                }
            },
        )

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator()
                }
            }

            summary == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(spacing.screenHorizontalPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.liability_detail_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        top = spacing.screenTop,
                        bottom = spacing.screenBottom,
                    ),
                ) {
                    item(key = "liability_detail_hero", contentType = "detail_hero") {
                        LiabilityDetailHeroCard(
                            summary = summary,
                            locale = locale,
                            onLogPayment = onOpenPaymentSheet,
                            onUpdateBalance = onOpenAdjustSheet,
                            modifier = Modifier.padding(bottom = spacing.sectionGap),
                        )
                    }

                    if (!summary.isPaidOff) {
                        item(key = "liability_detail_projection", contentType = "detail_projection") {
                            LiabilityPayoffProjectionCard(
                                summary = summary,
                                locale = locale,
                                modifier = Modifier.padding(bottom = spacing.sectionGap),
                            )
                        }
                    }

                    item(key = "liability_detail_chart", contentType = "detail_chart") {
                        LiabilityBalanceChartCard(
                            series = uiState.balanceSeries,
                            locale = locale,
                            modifier = Modifier.padding(bottom = spacing.sectionGap),
                        )
                    }

                    item(key = "liability_detail_metadata", contentType = "detail_metadata") {
                        LiabilityDetailMetadataCard(
                            summary = summary,
                            locale = locale,
                            onToggleIncludeInNetWorth = onToggleIncludeInNetWorth,
                            modifier = Modifier.padding(bottom = spacing.sectionGap),
                        )
                    }

                    item(key = "liability_detail_history_header", contentType = "section_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = spacing.sectionHeaderGap),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.liability_detail_history_title),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            FilledTonalButton(
                                onClick = onOpenPaymentSheet,
                                shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                                contentPadding = PaddingValues(
                                    horizontal = spacing.compactButtonHorizontal,
                                    vertical = spacing.none,
                                ),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_add),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(spacing.microGap))
                                Text(
                                    text = stringResource(R.string.liability_detail_log_payment),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = uiState.historyItems,
                        key = { _, item -> "liability_entry_${item.entry.id}" },
                        contentType = { _, _ -> "history_row" },
                    ) { index, historyItem ->
                        LiabilityHistoryRow(
                            item = historyItem,
                            canDelete = uiState.canDeleteHistoryEntry && !historyItem.isInitial,
                            shapes = ListItemDefaults.segmentedShapes(
                                index = index,
                                count = uiState.historyItems.size,
                            ),
                            locale = locale,
                            onDelete = { onDeleteHistoryEntry(historyItem.entry.id) },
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

    if (uiState.isPaymentSheetOpen && (liability != null)) {
        RecordPaymentBottomSheet(
            liabilityName = liability.name,
            hasRemainingBalance = !summary.isPaidOff,
            hasMinimumPayment = (liability.minimumPayment != null) && (liability.minimumPayment > BigDecimal.ZERO),
            amountState = paymentAmountState,
            interestState = paymentInterestState,
            noteState = paymentNoteState,
            paymentDate = uiState.paymentDate,
            availableAccounts = uiState.availableAccounts,
            selectedAccountId = uiState.selectedPaymentAccountId,
            hasAmountError = uiState.paymentAmountError,
            hasInterestError = uiState.paymentInterestError,
            isSaving = uiState.isSavingPayment,
            locale = locale,
            onApplyPreset = onApplyPaymentPreset,
            onDateSelected = onPaymentDateSelected,
            onAccountSelected = onPaymentAccountSelected,
            onConfirm = onConfirmPayment,
            onDismissRequest = onDismissPaymentSheet,
        )
    }

    if (uiState.isAdjustSheetOpen && (liability != null)) {
        AdjustBalanceBottomSheet(
            liabilityName = liability.name,
            currentBalance = liability.currentBalance,
            mode = uiState.adjustMode,
            amountState = adjustAmountState,
            noteState = adjustNoteState,
            adjustDate = uiState.adjustDate,
            hasError = uiState.adjustAmountError,
            isSaving = uiState.isSavingAdjust,
            locale = locale,
            onModeSelected = onAdjustModeSelected,
            onDateSelected = onAdjustDateSelected,
            onConfirm = onConfirmAdjustBalance,
            onDismissRequest = onDismissAdjustSheet,
        )
    }

    if (uiState.isDeleteDialogOpen) {
        ChremaDeleteConfirmDialog(
            title = stringResource(R.string.liability_delete_dialog_title),
            message = stringResource(R.string.liability_delete_dialog_message),
            isSubmitting = uiState.isDeleting,
            onDismissRequest = onDismissDeleteDialog,
            onConfirm = onConfirmDelete,
        )
    }
}

@Preview(name = "Liability Detail - Light", showBackground = true, heightDp = 1280)
@Preview(
    name = "Liability Detail - Dark",
    showBackground = true,
    heightDp = 1280,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun LiabilityDetailScreenPreview() {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.of(2026, 12, 30)
    val t0 = today.minusMonths(9).atStartOfDay(zone).toInstant().toEpochMilli()
    val t1 = today.minusMonths(6).atStartOfDay(zone).toInstant().toEpochMilli()
    val t2 = today.minusMonths(3).atStartOfDay(zone).toInstant().toEpochMilli()
    val t3 = today.atStartOfDay(zone).toInstant().toEpochMilli()

    val entries = listOf(
        LiabilityEntry(1L, 1L, LiabilityEntryType.INITIAL, BigDecimal("28000"), null, null, BigDecimal("28000"), t0, null, null, "Loan origination", t0),
        LiabilityEntry(2L, 1L, LiabilityEntryType.PAYMENT, BigDecimal("1560"), BigDecimal("1340"), BigDecimal("220"), BigDecimal("21200"), t1, null, null, "Quarterly payments", t1),
        LiabilityEntry(3L, 1L, LiabilityEntryType.PAYMENT, BigDecimal("1560"), BigDecimal("1380"), BigDecimal("180"), BigDecimal("16800"), t2, null, null, "Extra principal", t2),
        LiabilityEntry(4L, 1L, LiabilityEntryType.PAYMENT, BigDecimal("520"), BigDecimal("469"), BigDecimal("51"), BigDecimal("12400"), t3, null, null, "December autopay", t3),
    )
    val liability = Liability(
        id = 1L,
        name = "Hybrid SUV Loan",
        category = LiabilityCategory.AUTO_LOAN,
        type = LiabilityType.INSTALLMENT,
        lender = "Credit Union",
        currentBalance = BigDecimal("12400"),
        originalAmount = BigDecimal("28000"),
        creditLimit = null,
        interestRateApr = BigDecimal("4.90"),
        minimumPayment = BigDecimal("520"),
        dueDayOfMonth = 15,
        startedAt = t0,
        targetPayoffAt = today.plusMonths(26).atStartOfDay(zone).toInstant().toEpochMilli(),
        includeInNetWorth = true,
        note = "Autopay from Main Checking on the 15th",
        updatedAt = t3,
        createdAt = t0,
        entries = entries,
    )
    val summary = buildLiabilitySummary(
        liability = liability,
        totalPortfolioBalance = BigDecimal("233750"),
        today = today,
    )
    val history = listOf(
        LiabilityHistoryItem(entries[3], BigDecimal("-4400"), false),
        LiabilityHistoryItem(entries[2], BigDecimal("-4400"), false),
        LiabilityHistoryItem(entries[1], BigDecimal("-6800"), false),
        LiabilityHistoryItem(entries[0], null, true),
    )

    ChremaTheme {
        Surface {
            LiabilityDetailScreen(
                uiState = LiabilityDetailUiState(
                    isLoading = false,
                    summary = summary,
                    balanceSeries = prepareLiabilityBalanceSeries(liability),
                    historyItems = history,
                ),
                paymentAmountState = rememberTextFieldState("520"),
                paymentInterestState = rememberTextFieldState("51"),
                paymentNoteState = rememberTextFieldState(""),
                adjustAmountState = rememberTextFieldState("12400"),
                adjustNoteState = rememberTextFieldState(""),
                onNavigateBack = {},
                onEditLiability = {},
                onOpenPaymentSheet = {},
                onDismissPaymentSheet = {},
                onApplyPaymentPreset = {},
                onPaymentDateSelected = {},
                onPaymentAccountSelected = {},
                onConfirmPayment = {},
                onOpenAdjustSheet = {},
                onDismissAdjustSheet = {},
                onAdjustModeSelected = {},
                onAdjustDateSelected = {},
                onConfirmAdjustBalance = {},
                onDeleteHistoryEntry = {},
                onToggleIncludeInNetWorth = {},
                onOpenDeleteDialog = {},
                onDismissDeleteDialog = {},
                onConfirmDelete = {},
            )
        }
    }
}
