package com.example.chrema.feature.debts.detail

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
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
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.data.local.entity.DebtCategory
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.local.entity.DebtEntryType
import com.example.chrema.data.local.entity.DebtStatus
import com.example.chrema.data.repository.DebtEntry
import com.example.chrema.data.repository.DebtRecord
import com.example.chrema.feature.debts.analytics.buildDebtSummary
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaDeleteConfirmDialog
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DebtDetailScreen(
    uiState: DebtDetailUiState,
    settlementAmountState: TextFieldState,
    settlementNoteState: TextFieldState,
    adjustAmountState: TextFieldState,
    adjustNoteState: TextFieldState,
    onNavigateBack: () -> Unit,
    onEditDebt: () -> Unit,
    onAddAnotherForPerson: (String) -> Unit,
    onOpenSettlementSheet: () -> Unit,
    onDismissSettlementSheet: () -> Unit,
    onApplySettlementPreset: (SettlementPreset) -> Unit,
    onSettlementDateSelected: (LocalDate) -> Unit,
    onSettlementAccountSelected: (Long?) -> Unit,
    onConfirmSettlement: () -> Unit,
    onOpenAdjustSheet: () -> Unit,
    onDismissAdjustSheet: () -> Unit,
    onAdjustModeSelected: (AdjustDebtMode) -> Unit,
    onAdjustDateSelected: (LocalDate) -> Unit,
    onAdjustAccountSelected: (Long?) -> Unit,
    onConfirmAdjust: () -> Unit,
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

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = summary?.debt?.title ?: stringResource(R.string.debt_detail_title),
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
            actions = {
                if (summary != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = spacing.topBarActionEnd),
                    ) {
                        FilledTonalIconButton(
                            onClick = onEditDebt,
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = stringResource(R.string.debt_detail_edit),
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onOpenDeleteDialog,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = stringResource(R.string.debt_detail_delete),
                            )
                        }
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

            summary == null -> Unit

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        top = spacing.screenTop,
                        bottom = spacing.screenBottom,
                    ),
                ) {
                    item(key = "debt_detail_hero", contentType = "debt_detail_hero") {
                        DebtDetailHeroCard(
                            summary = summary,
                            locale = locale,
                            onOpenSettlementSheet = onOpenSettlementSheet,
                            onOpenAdjustSheet = onOpenAdjustSheet,
                            modifier = Modifier
                                .padding(spacing.screenHorizontalPadding)
                                .padding(bottom = spacing.sectionGap),
                        )
                    }

                    uiState.peerSummary?.let { peer ->
                        item(key = "debt_detail_peer", contentType = "debt_detail_peer") {
                            DebtCounterpartyPeerCard(
                                peerSummary = peer,
                                locale = locale,
                                onAddAnotherForPerson = { onAddAnotherForPerson(peer.counterpartyName) },
                                modifier = Modifier
                                    .padding(spacing.screenHorizontalPadding)
                                    .padding(bottom = spacing.sectionGap),
                            )
                        }
                    }

                    item(key = "debt_detail_meta_header", contentType = "section_header") {
                        Text(
                            text = stringResource(R.string.debt_detail_details_title),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding(horizontal = spacing.screenHorizontal)
                                .padding(bottom = spacing.sectionHeaderGap),
                        )
                    }

                    item(key = "debt_detail_meta", contentType = "debt_detail_meta") {
                        DebtDetailMetadataSection(
                            summary = summary,
                            locale = locale,
                            onToggleIncludeInNetWorth = onToggleIncludeInNetWorth,
                            modifier = Modifier
                                .padding(spacing.screenHorizontalPadding)
                                .padding(bottom = spacing.sectionGap),
                        )
                    }

                    if (uiState.history.isNotEmpty()) {
                        item(key = "debt_detail_history_header", contentType = "section_header") {
                            Text(
                                text = stringResource(R.string.debt_detail_history_title),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .padding(horizontal = spacing.screenHorizontal)
                                    .padding(bottom = spacing.sectionHeaderGap),
                            )
                        }

                        itemsIndexed(
                            items = uiState.history,
                            key = { _, item -> "debt_entry_${item.entry.id}" },
                            contentType = { _, _ -> "debt_history_row" },
                        ) { index, historyItem ->
                            DebtHistoryEntryRow(
                                item = historyItem,
                                direction = summary.debt.direction,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = uiState.history.size,
                                ),
                                locale = locale,
                                onDeleteEntry = onDeleteHistoryEntry,
                                modifier = Modifier
                                    .animateItem()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = if (index == uiState.history.lastIndex) {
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
    }

    if (uiState.isSettlementSheetOpen && (summary != null)) {
        RecordSettlementBottomSheet(
            direction = summary.debt.direction,
            counterpartyName = summary.debt.counterpartyName,
            title = summary.debt.title,
            remainingAmount = summary.debt.remainingAmount,
            amountState = settlementAmountState,
            noteState = settlementNoteState,
            settlementDate = uiState.settlementDate,
            availableAccounts = uiState.availableAccounts,
            selectedAccountId = uiState.settlementAccountId,
            hasAmountError = uiState.hasSettlementAmountError,
            isSaving = uiState.isSavingSettlement,
            locale = locale,
            onApplyPreset = onApplySettlementPreset,
            onDateSelected = onSettlementDateSelected,
            onAccountSelected = onSettlementAccountSelected,
            onConfirm = onConfirmSettlement,
            onDismissRequest = onDismissSettlementSheet,
        )
    }

    if (uiState.isAdjustSheetOpen && (summary != null)) {
        AdjustDebtBottomSheet(
            direction = summary.debt.direction,
            counterpartyName = summary.debt.counterpartyName,
            title = summary.debt.title,
            currentRemaining = summary.debt.remainingAmount,
            mode = uiState.adjustMode,
            amountState = adjustAmountState,
            noteState = adjustNoteState,
            adjustDate = uiState.adjustDate,
            availableAccounts = uiState.availableAccounts,
            selectedAccountId = uiState.adjustAccountId,
            hasAmountError = uiState.hasAdjustAmountError,
            isSaving = uiState.isSavingAdjust,
            locale = locale,
            onModeSelected = onAdjustModeSelected,
            onDateSelected = onAdjustDateSelected,
            onAccountSelected = onAdjustAccountSelected,
            onConfirm = onConfirmAdjust,
            onDismissRequest = onDismissAdjustSheet,
        )
    }

    if (uiState.isDeleteDialogOpen) {
        ChremaDeleteConfirmDialog(
            title = stringResource(R.string.debt_delete_dialog_title),
            message = stringResource(R.string.debt_delete_dialog_message),
            onDismissRequest = onDismissDeleteDialog,
            onConfirm = onConfirmDelete,
            isSubmitting = uiState.isDeleting,
        )
    }
}

@Preview(name = "Debt Detail Light", showSystemUi = true)
@Preview(
    name = "Debt Detail Dark",
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun DebtDetailScreenPreview() {
    val today = LocalDate.of(2026, 12, 30)
    val occurred = today.minusDays(20).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val settledPart = today.minusDays(5).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val due = today.plusDays(3).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    val entries = listOf(
        DebtEntry(
            id = 1L,
            debtId = 1L,
            entryType = DebtEntryType.INITIAL,
            amount = BigDecimal("640.00"),
            balanceAfter = BigDecimal("640.00"),
            recordedAt = occurred,
            accountId = 1L,
            transactionId = 10L,
            note = "Paid on card",
            createdAt = occurred,
        ),
        DebtEntry(
            id = 2L,
            debtId = 1L,
            entryType = DebtEntryType.SETTLEMENT,
            amount = BigDecimal("320.00"),
            balanceAfter = BigDecimal("320.00"),
            recordedAt = settledPart,
            accountId = 1L,
            transactionId = 11L,
            note = "First half via bank transfer",
            createdAt = settledPart,
        ),
    )
    val record = DebtRecord(
        id = 1L,
        direction = DebtDirection.RECEIVABLE,
        counterpartyName = "Alex Rivera",
        title = "Tokyo Flight Split",
        category = DebtCategory.SHARED_EXPENSE,
        originalAmount = BigDecimal("640.00"),
        remainingAmount = BigDecimal("320.00"),
        status = DebtStatus.OPEN,
        occurredAt = occurred,
        dueAt = due,
        includeInNetWorth = true,
        note = "Second half after bonus",
        settledAt = null,
        updatedAt = settledPart,
        createdAt = occurred,
        entries = entries,
    )
    val summary = buildDebtSummary(debt = record, today = today, zoneId = ZoneOffset.UTC)

    ChremaTheme {
        Surface {
            DebtDetailScreen(
                uiState = DebtDetailUiState(
                    isLoading = false,
                    summary = summary,
                    peerSummary = CounterpartyPeerSummary(
                        counterpartyName = "Alex Rivera",
                        otherOpenCount = 1,
                        totalNetWithPerson = BigDecimal("405.00"),
                    ),
                    history = entries.asReversed().mapIndexed { index, entry ->
                        DebtHistoryItem(
                            entry = entry,
                            accountName = "Checking",
                            canDelete = index == 0,
                        )
                    },
                ),
                settlementAmountState = rememberTextFieldState(),
                settlementNoteState = rememberTextFieldState(),
                adjustAmountState = rememberTextFieldState(),
                adjustNoteState = rememberTextFieldState(),
                onNavigateBack = {},
                onEditDebt = {},
                onAddAnotherForPerson = {},
                onOpenSettlementSheet = {},
                onDismissSettlementSheet = {},
                onApplySettlementPreset = {},
                onSettlementDateSelected = {},
                onSettlementAccountSelected = {},
                onConfirmSettlement = {},
                onOpenAdjustSheet = {},
                onDismissAdjustSheet = {},
                onAdjustModeSelected = {},
                onAdjustDateSelected = {},
                onAdjustAccountSelected = {},
                onConfirmAdjust = {},
                onDeleteHistoryEntry = {},
                onToggleIncludeInNetWorth = {},
                onOpenDeleteDialog = {},
                onDismissDeleteDialog = {},
                onConfirmDelete = {},
            )
        }
    }
}
