package com.example.chrema.feature.transactions.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.example.chrema.R
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.feature.transactions.filter.TransactionFilterSheet
import com.example.chrema.feature.transactions.filter.TransactionSortDirection
import com.example.chrema.feature.transactions.filter.TransactionSortField
import com.example.chrema.ui.ChremaCustomDateRangeDialog
import com.example.chrema.ui.ChremaPeriodPickerSheet
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.components.ChremaPeriodPickerBar
import com.example.chrema.ui.components.ChremaSwipeableTransactionRow
import com.example.chrema.ui.components.formatRelativeDayLabel
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.formatPeriodLabel
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

private enum class ActiveTransactionModal {
    NONE,
    PERIOD_PICKER,
    CUSTOM_DATE_RANGE,
    FILTERS,
}

@Immutable
data class TransactionsActions(
    val onAddTransaction: () -> Unit = {},
    val onTransactionClick: (Long) -> Unit = {},
    val onAddAccount: () -> Unit = {},
    val onManageCategories: () -> Unit = {},
    val onClearSearchQuery: () -> Unit = {},
    val onSelectType: (TransactionType?) -> Unit = {},
    val onApplyFilters: (TransactionType?, Set<Long>, Set<Long>) -> Unit = { _, _, _ -> },
    val onRemoveAccountFilter: (Long) -> Unit = {},
    val onRemoveCategoryFilter: (Long) -> Unit = {},
    val onClearSheetFilters: () -> Unit = {},
    val onSelectDateFilter: (PeriodDateFilter) -> Unit = {},
    val onStepMonth: (Long) -> Unit = {},
    val onSelectSortField: (TransactionSortField) -> Unit = {},
    val onToggleSortDirection: () -> Unit = {},
    val onResetSecondaryFilters: () -> Unit = {},
    val onViewAllTime: () -> Unit = {},
    val onDeleteTransaction: (Long) -> Unit = {},
    val onUndoDelete: () -> Unit = {},
    val onDismissUndoDelete: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TransactionsScreen(
    uiState: TransactionsUiState,
    searchQueryState: TextFieldState,
    actions: TransactionsActions,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val emptyScrollState = rememberScrollState()
    val listScrolled by listState.rememberIsScrolledState()
    val emptyScrolled by emptyScrollState.rememberIsScrolledState()
    val isFullEmptyState = !uiState.isLoading && (!uiState.hasAccounts || !uiState.hasAnyTransactions)
    val isScrolled = if (isFullEmptyState) emptyScrolled else listScrolled
    val locale = rememberAppLocale()
    val today = uiState.referenceDate

    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var activeModal by rememberSaveable { mutableStateOf(ActiveTransactionModal.NONE) }

    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = stringResource(R.string.transactions_deleted_snackbar)
    val undoActionLabel = stringResource(R.string.transactions_undo_action)
    val currentActions by rememberUpdatedState(actions)

    LaunchedEffect(uiState.pendingUndoDelete) {
        if (uiState.pendingUndoDelete != null) {
            val result = snackbarHostState.showSnackbar(
                message = deletedMessage,
                actionLabel = undoActionLabel,
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            when (result) {
                SnackbarResult.ActionPerformed -> currentActions.onUndoDelete()
                SnackbarResult.Dismissed -> currentActions.onDismissUndoDelete()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TransactionsStickyHeader(
                isScrolled = isScrolled,
                showSearchAction = !isFullEmptyState && uiState.hasAnyTransactions,
                isSearchExpanded = !isFullEmptyState && isSearchExpanded,
                searchQueryState = searchQueryState,
                onManageCategories = actions.onManageCategories,
                onToggleSearch = {
                    if (isSearchExpanded) {
                        isSearchExpanded = false
                        if (searchQueryState.text.isNotEmpty()) {
                            actions.onClearSearchQuery()
                        }
                    } else {
                        isSearchExpanded = true
                    }
                },
                onClearSearch = actions.onClearSearchQuery,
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

                isFullEmptyState -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(emptyScrollState)
                            .padding(
                                start = spacing.screenHorizontal,
                                end = spacing.screenHorizontal,
                                top = spacing.screenTop,
                                bottom = spacing.screenBottom,
                            ),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (!uiState.hasAccounts) {
                            TransactionsNoAccountsEmptyState(
                                onAddAccount = actions.onAddAccount,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            TransactionsEmptyState(
                                onAddTransaction = actions.onAddTransaction,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                else -> {
                    val periodLabel = formatPeriodLabel(
                        filter = uiState.filterState.dateFilter,
                        today = today,
                        locale = locale,
                    )
                    val periodDescription = stringResource(R.string.transactions_change_period, periodLabel)
                    val previousLabel = stringResource(R.string.transactions_previous_month)
                    val nextLabel = stringResource(R.string.transactions_next_month)

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = spacing.fabScrollBottom),
                    ) {
                        item(key = "transactions_period_bar", contentType = "period_bar") {
                            ChremaPeriodPickerBar(
                                periodLabel = periodLabel,
                                periodContentDescription = periodDescription,
                                previousLabel = previousLabel,
                                nextLabel = nextLabel,
                                showSteppers = uiState.filterState.dateFilter is PeriodDateFilter.Month,
                                onPrevious = { actions.onStepMonth(-1L) },
                                onNext = { actions.onStepMonth(1L) },
                                onOpenPicker = { activeModal = ActiveTransactionModal.PERIOD_PICKER },
                                modifier = Modifier.padding(
                                    start = spacing.screenHorizontal,
                                    end = spacing.screenHorizontal,
                                    top = spacing.md,
                                    bottom = spacing.md,
                                ),
                            )
                        }

                        item(key = "transactions_summary", contentType = "summary") {
                            TransactionsSummaryCard(
                                summary = uiState.summary,
                                locale = locale,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = spacing.md,
                                    ),
                            )
                        }

                        item(key = "transactions_filters", contentType = "filters") {
                            TransactionsFilterAndSortControls(
                                filterState = uiState.filterState,
                                selectedAccounts = uiState.selectedAccounts,
                                selectedCategories = uiState.selectedCategories,
                                onSelectType = actions.onSelectType,
                                onOpenFilterSheet = { activeModal = ActiveTransactionModal.FILTERS },
                                onSelectSortField = actions.onSelectSortField,
                                onToggleSortDirection = actions.onToggleSortDirection,
                                onRemoveAccountFilter = actions.onRemoveAccountFilter,
                                onRemoveCategoryFilter = actions.onRemoveCategoryFilter,
                                onClearSheetFilters = actions.onClearSheetFilters,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = spacing.sm),
                            )
                        }

                        if (uiState.listItems.isEmpty()) {
                            item(key = "transactions_filtered_empty", contentType = "empty_state") {
                                TransactionsFilteredEmptyState(
                                    hasSecondaryFilters = uiState.filterState.hasActiveSecondaryFilters,
                                    isAllTime = uiState.filterState.dateFilter is PeriodDateFilter.AllTime,
                                    onResetFilters = {
                                        isSearchExpanded = false
                                        actions.onResetSecondaryFilters()
                                    },
                                    onViewAllTime = {
                                        isSearchExpanded = false
                                        actions.onViewAllTime()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = spacing.screenHorizontal,
                                            vertical = spacing.screenTop,
                                        ),
                                )
                            }
                        } else {
                            if (uiState.isAmountSortActive) {
                                item(key = "transactions_amount_sort_header", contentType = "sort_header") {
                                    AmountSortHeader(
                                        direction = uiState.filterState.sortDirection,
                                        count = uiState.summary.transactionCount,
                                    )
                                }
                            }

                            items(
                                items = uiState.listItems,
                                key = { item -> item.key },
                                contentType = { item ->
                                    when (item) {
                                        is TransactionsListItem.DayHeader -> "day_header"
                                        is TransactionsListItem.RowItem -> "transaction_row"
                                    }
                                },
                            ) { item ->
                                when (item) {
                                    is TransactionsListItem.DayHeader -> DayGroupHeader(
                                        date = item.date,
                                        today = today,
                                        netFlow = item.netFlow,
                                        locale = locale,
                                        modifier = Modifier.animateItem(),
                                    )

                                    is TransactionsListItem.RowItem -> {
                                        val isLastInGroup = item.indexInGroup == (item.groupSize - 1)
                                        val bottomPadding = when {
                                            !isLastInGroup -> ListItemDefaults.SegmentedGap
                                            item.isLastSection -> spacing.none
                                            else -> spacing.sectionGap
                                        }
                                        ChremaSwipeableTransactionRow(
                                            transaction = item.transaction,
                                            shapes = ListItemDefaults.segmentedShapes(
                                                index = item.indexInGroup,
                                                count = item.groupSize,
                                            ),
                                            locale = locale,
                                            subtitleMode = item.subtitleMode,
                                            onClick = { actions.onTransactionClick(item.transaction.id) },
                                            onDelete = { actions.onDeleteTransaction(item.transaction.id) },
                                            modifier = Modifier
                                                .animateItem()
                                                .padding(
                                                    start = spacing.screenHorizontal,
                                                    end = spacing.screenHorizontal,
                                                    bottom = bottomPadding,
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    horizontal = spacing.fabMargin,
                    vertical = spacing.fabScrollBottom - spacing.md,
                ),
        )

        SmallExtendedFloatingActionButton(
            onClick = actions.onAddTransaction,
            expanded = !isScrolled,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                )
            },
            text = { Text(text = stringResource(R.string.transactions_add_button)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(spacing.fabMargin)
                .animateFloatingActionButton(
                    visible = !uiState.isLoading && uiState.hasAccounts && uiState.hasAnyTransactions,
                    alignment = Alignment.BottomEnd,
                ),
        )
    }

    when (activeModal) {
        ActiveTransactionModal.NONE -> Unit

        ActiveTransactionModal.PERIOD_PICKER -> ChremaPeriodPickerSheet(
            selectedFilter = uiState.filterState.dateFilter,
            today = today,
            locale = locale,
            onSelectFilter = actions.onSelectDateFilter,
            onSelectCustomRange = { activeModal = ActiveTransactionModal.CUSTOM_DATE_RANGE },
            onDismissRequest = { activeModal = ActiveTransactionModal.NONE },
        )

        ActiveTransactionModal.CUSTOM_DATE_RANGE -> ChremaCustomDateRangeDialog(
            initialRange = uiState.filterState.dateFilter as? PeriodDateFilter.CustomRange,
            onConfirm = { start, end ->
                actions.onSelectDateFilter(PeriodDateFilter.CustomRange(startDate = start, endDate = end))
                activeModal = ActiveTransactionModal.NONE
            },
            onDismissRequest = { activeModal = ActiveTransactionModal.NONE },
        )

        ActiveTransactionModal.FILTERS -> TransactionFilterSheet(
            filterState = uiState.filterState,
            accounts = uiState.accounts,
            categories = uiState.categories,
            periodTransactions = uiState.periodTransactions,
            locale = locale,
            onApplyFilters = actions.onApplyFilters,
            onDismissRequest = { activeModal = ActiveTransactionModal.NONE },
        )
    }
}

@Composable
private fun AmountSortHeader(
    direction: TransactionSortDirection,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = spacing.screenHorizontal + spacing.sectionHeaderInset,
                end = spacing.screenHorizontal + spacing.sectionHeaderInset,
                top = spacing.compactGap,
                bottom = spacing.compactGap + ListItemDefaults.SegmentedGap,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(
                if (direction == TransactionSortDirection.DESCENDING) {
                    R.string.transactions_sort_highest_amount
                } else {
                    R.string.transactions_sort_lowest_amount
                },
            ),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = pluralStringResource(R.plurals.transactions_count, count, count),
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DayGroupHeader(
    date: LocalDate,
    today: LocalDate,
    netFlow: BigDecimal,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extendedColors = ChremaThemeDefaults.extendedColors
    val dayLabel = formatRelativeDayLabel(date = date, today = today, locale = locale)
    val formattedDayNet = remember(netFlow, locale) {
        formatSignedCurrency(amount = netFlow, locale = locale)
    }
    val dayNetColor = when (netFlow.signum()) {
        1 -> extendedColors.income
        -1 -> extendedColors.expense
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = spacing.screenHorizontal + spacing.sectionHeaderInset,
                end = spacing.screenHorizontal + spacing.sectionHeaderInset,
                top = spacing.compactGap,
                bottom = spacing.compactGap + ListItemDefaults.SegmentedGap,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = dayLabel,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (netFlow.signum() != 0) {
            Text(
                text = formattedDayNet,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = dayNetColor,
                maxLines = 1,
            )
        }
    }
}
