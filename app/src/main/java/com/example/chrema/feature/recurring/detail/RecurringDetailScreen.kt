package com.example.chrema.feature.recurring.detail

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
import com.example.chrema.data.local.entity.RecurringFrequencyUnit
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.local.entity.RecurringOccurrenceAction
import com.example.chrema.data.local.entity.RecurringStatus
import com.example.chrema.data.repository.RecurringOccurrence
import com.example.chrema.data.repository.RecurringRule
import com.example.chrema.data.repository.TransactionAccountRef
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.projectUpcomingDates
import com.example.chrema.data.repository.toStartOfDayEpochMillis
import com.example.chrema.feature.recurring.analytics.buildRecurringRuleSummary
import com.example.chrema.feature.recurring.components.RecordOccurrenceBottomSheet
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaDeleteConfirmDialog
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecurringDetailScreen(
    uiState: RecurringDetailUiState,
    recordAmountState: TextFieldState,
    recordNoteState: TextFieldState,
    onNavigateBack: () -> Unit,
    onEditRecurring: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onOpenRecordSheet: () -> Unit,
    onDismissRecordSheet: () -> Unit,
    onRecordDateSelected: (LocalDate) -> Unit,
    onRecordAccountSelected: (Long?) -> Unit,
    onRecordDestinationAccountSelected: (Long?) -> Unit,
    onConfirmRecord: () -> Unit,
    onSkipNextCycle: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onToggleAutoPay: (Boolean) -> Unit,
    onDeleteOccurrence: (Long) -> Unit,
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
            title = summary?.rule?.title ?: stringResource(R.string.recurring_detail_title),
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
                            onClick = onEditRecurring,
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = stringResource(R.string.recurring_detail_edit),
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
                                contentDescription = stringResource(R.string.recurring_detail_delete),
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

            summary == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(spacing.screenHorizontalPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.recurring_detail_not_found),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                val rule = summary.rule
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
                    item(key = "detail_hero", contentType = "detail_hero") {
                        RecurringDetailHeroCard(
                            summary = summary,
                            locale = locale,
                            onOpenRecordSheet = onOpenRecordSheet,
                            onSkipCycle = onSkipNextCycle,
                            onPause = onPause,
                            onResume = onResume,
                            modifier = Modifier
                                .padding(spacing.screenHorizontalPadding)
                                .padding(bottom = spacing.sectionGap),
                        )
                    }

                    if (uiState.upcomingDates.isNotEmpty()) {
                        item(key = "detail_upcoming", contentType = "upcoming_forecast") {
                            RecurringUpcomingForecastCard(
                                upcomingDates = uiState.upcomingDates,
                                locale = locale,
                                modifier = Modifier
                                    .padding(spacing.screenHorizontalPadding)
                                    .padding(bottom = spacing.sectionGap),
                            )
                        }
                    }

                    item(key = "detail_setup_header", contentType = "section_header") {
                        Text(
                            text = stringResource(R.string.recurring_detail_details_title),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = spacing.screenHorizontal + spacing.xs,
                                    end = spacing.screenHorizontal,
                                    bottom = spacing.sectionHeaderGap,
                                ),
                        )
                    }

                    item(key = "detail_setup_group", contentType = "details_group") {
                        RecurringDetailsGroup(
                            rule = rule,
                            locale = locale,
                            onToggleAutoPay = onToggleAutoPay,
                            modifier = Modifier
                                .padding(spacing.screenHorizontalPadding)
                                .padding(bottom = spacing.sectionGap),
                        )
                    }

                    item(key = "detail_history_header", contentType = "section_header") {
                        Text(
                            text = stringResource(R.string.recurring_detail_history_title),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = spacing.screenHorizontal + spacing.xs,
                                    end = spacing.screenHorizontal,
                                    bottom = spacing.sectionHeaderGap,
                                ),
                        )
                    }

                    if (uiState.stats.paidCount > 0) {
                        item(key = "detail_stats", contentType = "stats_row") {
                            RecurringStatsRow(
                                stats = uiState.stats,
                                locale = locale,
                                modifier = Modifier
                                    .padding(spacing.screenHorizontalPadding)
                                    .padding(bottom = spacing.md),
                            )
                        }
                    }

                    if (rule.occurrences.isEmpty()) {
                        item(key = "detail_history_empty", contentType = "history_empty") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.screenHorizontalPadding),
                            ) {
                                Text(
                                    text = stringResource(R.string.recurring_detail_history_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(spacing.cardContentPadding),
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = rule.occurrences,
                            key = { _, occ -> "occ_${occ.id}" },
                            contentType = { _, _ -> "occurrence_row" },
                        ) { index, occ ->
                            RecurringOccurrenceRow(
                                occurrence = occ,
                                kind = rule.kind,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = rule.occurrences.size,
                                ),
                                locale = locale,
                                onOpenTransaction = onOpenTransaction,
                                onDelete = { onDeleteOccurrence(occ.id) },
                                modifier = Modifier
                                    .animateItem()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = if (index == rule.occurrences.lastIndex) {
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

    if (uiState.isRecordSheetOpen && (summary != null)) {
        RecordOccurrenceBottomSheet(
            rule = summary.rule,
            amountState = recordAmountState,
            noteState = recordNoteState,
            processedDate = uiState.recordDate,
            availableAccounts = uiState.availableAccounts,
            selectedAccountId = uiState.recordAccountId,
            selectedDestinationAccountId = uiState.recordDestinationAccountId,
            hasAmountError = uiState.hasRecordAmountError,
            hasSameTransferAccountError = uiState.hasSameTransferAccountError,
            isSaving = uiState.isSavingRecord,
            locale = locale,
            onDateSelected = onRecordDateSelected,
            onAccountSelected = onRecordAccountSelected,
            onDestinationAccountSelected = onRecordDestinationAccountSelected,
            onConfirm = onConfirmRecord,
            onSkipCycle = onSkipNextCycle,
            onDismissRequest = onDismissRecordSheet,
        )
    }

    if (uiState.isDeleteDialogOpen) {
        ChremaDeleteConfirmDialog(
            title = stringResource(R.string.recurring_delete_dialog_title),
            message = stringResource(R.string.recurring_delete_dialog_message),
            isSubmitting = uiState.isDeleting,
            onDismissRequest = onDismissDeleteDialog,
            onConfirm = onConfirmDelete,
        )
    }
}

@Preview(name = "Recurring Detail - Light", showBackground = true)
@Preview(
    name = "Recurring Detail - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun RecurringDetailScreenPreview() {
    val today = LocalDate.of(2026, 12, 30)
    val rule = RecurringRule(
        id = 1L,
        kind = RecurringKind.BILL,
        title = "Apartment Rent",
        amount = BigDecimal("1650.00"),
        isVariableAmount = false,
        frequencyUnit = RecurringFrequencyUnit.MONTH,
        intervalCount = 1,
        anchorDayOfMonth = 1,
        startAt = LocalDate.of(2026, 1, 1).toStartOfDayEpochMillis(),
        nextDueAt = LocalDate.of(2027, 1, 1).toStartOfDayEpochMillis(),
        endAt = null,
        totalOccurrences = 12,
        completedOccurrences = 5,
        account = TransactionAccountRef(1L, "Main Checking"),
        destinationAccount = null,
        category = TransactionCategory(1L, "Housing", TransactionType.EXPENSE),
        autoPay = true,
        status = RecurringStatus.ACTIVE,
        note = "Unit 204B lease agreement",
        updatedAt = today.toStartOfDayEpochMillis(),
        createdAt = today.toStartOfDayEpochMillis(),
        occurrences = listOf(
            RecurringOccurrence(
                id = 1L,
                recurringId = 1L,
                action = RecurringOccurrenceAction.AUTO_POSTED,
                scheduledAt = LocalDate.of(2026, 12, 1).toStartOfDayEpochMillis(),
                processedAt = LocalDate.of(2026, 12, 1).toStartOfDayEpochMillis(),
                amount = BigDecimal("1650.00"),
                accountId = 1L,
                destinationAccountId = null,
                transactionId = 55L,
                note = "",
                createdAt = today.toStartOfDayEpochMillis(),
            ),
            RecurringOccurrence(
                id = 2L,
                recurringId = 1L,
                action = RecurringOccurrenceAction.PAID,
                scheduledAt = LocalDate.of(2026, 11, 1).toStartOfDayEpochMillis(),
                processedAt = LocalDate.of(2026, 11, 1).toStartOfDayEpochMillis(),
                amount = BigDecimal("1650.00"),
                accountId = 1L,
                destinationAccountId = null,
                transactionId = 44L,
                note = "Bank transfer",
                createdAt = today.toStartOfDayEpochMillis(),
            ),
        ),
    )
    ChremaTheme {
        Surface {
            RecurringDetailScreen(
                uiState = RecurringDetailUiState(
                    isLoading = false,
                    summary = buildRecurringRuleSummary(rule, today = today),
                    upcomingDates = projectUpcomingDates(rule, maxCount = 4),
                    stats = RecurringDetailStats(
                        totalLoggedAmount = BigDecimal("3300.00"),
                        averageLoggedAmount = BigDecimal("1650.00"),
                        paidCount = 2,
                    ),
                ),
                recordAmountState = rememberTextFieldState(),
                recordNoteState = rememberTextFieldState(),
                onNavigateBack = {},
                onEditRecurring = {},
                onOpenTransaction = {},
                onOpenRecordSheet = {},
                onDismissRecordSheet = {},
                onRecordDateSelected = {},
                onRecordAccountSelected = {},
                onRecordDestinationAccountSelected = {},
                onConfirmRecord = {},
                onSkipNextCycle = {},
                onPause = {},
                onResume = {},
                onToggleAutoPay = {},
                onDeleteOccurrence = {},
                onOpenDeleteDialog = {},
                onDismissDeleteDialog = {},
                onConfirmDelete = {},
            )
        }
    }
}
