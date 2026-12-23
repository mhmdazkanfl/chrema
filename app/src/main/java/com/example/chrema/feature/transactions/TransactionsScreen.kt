package com.example.chrema.feature.transactions

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionAccountRef
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.navigation.TransactionsNavKey
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

private val SECTION_HORIZONTAL_PADDING = 20.dp

private enum class ActiveTransactionModal {
    NONE,
    PERIOD_PICKER,
    CUSTOM_DATE_RANGE,
    ACCOUNT_FILTER,
    CATEGORY_FILTER,
    SORT_ORDER,
}

fun EntryProviderScope<NavKey>.transactionsEntry(
    onAddTransaction: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onAddAccount: () -> Unit,
    onManageCategories: () -> Unit,
) {
    entry<TransactionsNavKey> {
        val transactionsViewModel: TransactionsViewModel = viewModel(
            factory = TransactionsViewModel.Factory,
        )
        val uiState by transactionsViewModel.uiState.collectAsStateWithLifecycle()

        TransactionsScreen(
            uiState = uiState,
            searchQueryState = transactionsViewModel.searchQueryState,
            onAddTransaction = onAddTransaction,
            onTransactionClick = onTransactionClick,
            onAddAccount = onAddAccount,
            onManageCategories = onManageCategories,
            onClearSearchQuery = transactionsViewModel::onClearSearchQuery,
            onSelectType = transactionsViewModel::onSelectType,
            onSelectAccount = transactionsViewModel::onSelectAccount,
            onApplyCategories = transactionsViewModel::onApplyCategories,
            onSelectDateFilter = transactionsViewModel::onSelectDateFilter,
            onStepMonth = transactionsViewModel::onStepMonth,
            onSelectSortOrder = transactionsViewModel::onSelectSortOrder,
            onResetSecondaryFilters = transactionsViewModel::onResetSecondaryFilters,
            onViewAllTime = transactionsViewModel::onViewAllTime,
            onDeleteTransaction = transactionsViewModel::onDeleteTransaction,
            onUndoDelete = transactionsViewModel::onUndoDelete,
            onDismissUndoDelete = transactionsViewModel::onDismissUndoDelete,
        )
    }
}

@Composable
fun TransactionsScreen(
    uiState: TransactionsUiState,
    searchQueryState: TextFieldState,
    onAddTransaction: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onAddAccount: () -> Unit,
    onManageCategories: () -> Unit,
    onClearSearchQuery: () -> Unit,
    onSelectType: (TransactionType?) -> Unit,
    onSelectAccount: (Long?) -> Unit,
    onApplyCategories: (Set<Long>) -> Unit,
    onSelectDateFilter: (TransactionDateFilter) -> Unit,
    onStepMonth: (Long) -> Unit,
    onSelectSortOrder: (TransactionSortOrder) -> Unit,
    onResetSecondaryFilters: () -> Unit,
    onViewAllTime: () -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onUndoDelete: () -> Unit,
    onDismissUndoDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            (listState.firstVisibleItemIndex > 0) || (listState.firstVisibleItemScrollOffset > 0)
        }
    }

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        val configLocale = configuration.locales[0]
        if ((configLocale != null) && configLocale.country.isNotEmpty()) {
            configLocale
        } else {
            Locale.getDefault()
        }
    }
    val today = remember { LocalDate.now() }

    var isSearchExpanded by rememberSaveable { mutableStateOf(value = false) }
    var activeModal by rememberSaveable { mutableStateOf(ActiveTransactionModal.NONE) }

    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = stringResource(R.string.transactions_deleted_snackbar)
    val undoActionLabel = stringResource(R.string.transactions_undo_action)

    LaunchedEffect(uiState.pendingUndoDelete) {
        if (uiState.pendingUndoDelete != null) {
            val result = snackbarHostState.showSnackbar(
                message = deletedMessage,
                actionLabel = undoActionLabel,
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            when (result) {
                SnackbarResult.ActionPerformed -> onUndoDelete()
                SnackbarResult.Dismissed -> onDismissUndoDelete()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp),
        ) {
            stickyHeader(key = "transactions_header") {
                TransactionsStickyHeader(
                    isScrolled = isScrolled,
                    showSearchAction = uiState.hasAnyTransactions,
                    isSearchExpanded = isSearchExpanded,
                    searchQueryState = searchQueryState,
                    onManageCategories = onManageCategories,
                    onToggleSearch = {
                        if (isSearchExpanded) {
                            isSearchExpanded = false
                            if (searchQueryState.text.isNotEmpty()) {
                                onClearSearchQuery()
                            }
                        } else {
                            isSearchExpanded = true
                        }
                    },
                    onClearSearch = onClearSearchQuery,
                )
            }

            if (!uiState.isLoading && !uiState.hasAccounts) {
                item(key = "transactions_no_accounts") {
                    TransactionsNoAccountsEmptyState(
                        onAddAccount = onAddAccount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SECTION_HORIZONTAL_PADDING, vertical = 24.dp),
                    )
                }
            } else if (!uiState.isLoading && !uiState.hasAnyTransactions) {
                item(key = "transactions_empty") {
                    TransactionsEmptyState(
                        onAddTransaction = onAddTransaction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SECTION_HORIZONTAL_PADDING, vertical = 24.dp),
                    )
                }
            } else if (!uiState.isLoading) {
                item(key = "transactions_period_bar") {
                    PeriodNavigatorBar(
                        dateFilter = uiState.filterState.dateFilter,
                        today = today,
                        locale = locale,
                        onPreviousMonth = { onStepMonth(-1L) },
                        onNextMonth = { onStepMonth(1L) },
                        onOpenPeriodPicker = { activeModal = ActiveTransactionModal.PERIOD_PICKER },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = SECTION_HORIZONTAL_PADDING,
                                end = SECTION_HORIZONTAL_PADDING,
                                top = 12.dp,
                                bottom = 12.dp,
                            ),
                    )
                }

                item(key = "transactions_summary") {
                    TransactionsSummaryCard(
                        summary = uiState.summary,
                        locale = locale,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = SECTION_HORIZONTAL_PADDING,
                                end = SECTION_HORIZONTAL_PADDING,
                                bottom = 14.dp,
                            ),
                    )
                }

                item(key = "transactions_filters") {
                    TransactionsFilterRow(
                        filterState = uiState.filterState,
                        categories = uiState.categories,
                        selectedAccountName = uiState.selectedAccount?.name,
                        onSelectType = onSelectType,
                        onOpenAccountSheet = { activeModal = ActiveTransactionModal.ACCOUNT_FILTER },
                        onOpenCategorySheet = { activeModal = ActiveTransactionModal.CATEGORY_FILTER },
                        onOpenSortSheet = { activeModal = ActiveTransactionModal.SORT_ORDER },
                        onClearFilters = {
                            isSearchExpanded = false
                            onResetSecondaryFilters()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                    )
                }

                if (uiState.flatTransactions.isEmpty()) {
                    item(key = "transactions_filtered_empty") {
                        TransactionsFilteredEmptyState(
                            hasSecondaryFilters = uiState.filterState.hasActiveSecondaryFilters,
                            isAllTime = uiState.filterState.dateFilter is TransactionDateFilter.AllTime,
                            onResetFilters = {
                                isSearchExpanded = false
                                onResetSecondaryFilters()
                            },
                            onViewAllTime = {
                                isSearchExpanded = false
                                onViewAllTime()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SECTION_HORIZONTAL_PADDING, vertical = 16.dp),
                        )
                    }
                } else if (uiState.isAmountSortActive) {
                    itemsIndexed(
                        items = uiState.flatTransactions,
                        key = { _, tx -> "flat_tx_${tx.id}" },
                    ) { index, transaction ->
                        val shapes = ListItemDefaults.segmentedShapes(
                            index = index,
                            count = uiState.flatTransactions.size,
                        )
                        SwipeableTransactionRow(
                            transaction = transaction,
                            shapes = shapes,
                            locale = locale,
                            showDateInsteadOfAccount = false,
                            onClick = { onTransactionClick(transaction.id) },
                            onDelete = { onDeleteTransaction(transaction.id) },
                            modifier = Modifier.padding(
                                start = SECTION_HORIZONTAL_PADDING,
                                end = SECTION_HORIZONTAL_PADDING,
                                bottom = if (index == uiState.flatTransactions.lastIndex) {
                                    0.dp
                                } else {
                                    ListItemDefaults.SegmentedGap
                                },
                            ),
                        )
                    }
                } else {
                    items(
                        items = uiState.dayGroups,
                        key = { group -> "day_${group.date}" },
                    ) { dayGroup ->
                        TransactionDayGroupSection(
                            dayGroup = dayGroup,
                            today = today,
                            locale = locale,
                            onTransactionClick = onTransactionClick,
                            onDeleteTransaction = onDeleteTransaction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = SECTION_HORIZONTAL_PADDING,
                                    end = SECTION_HORIZONTAL_PADDING,
                                    bottom = 18.dp,
                                ),
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 84.dp),
        )

        SmallExtendedFloatingActionButton(
            onClick = onAddTransaction,
            expanded = !isScrolled,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                )
            },
            text = {
                Text(text = stringResource(R.string.transactions_add_button))
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .animateFloatingActionButton(
                    visible = uiState.hasAccounts && uiState.hasAnyTransactions,
                    alignment = Alignment.BottomEnd,
                ),
        )
    }

    when (activeModal) {
        ActiveTransactionModal.NONE -> Unit

        ActiveTransactionModal.PERIOD_PICKER -> {
            TransactionPeriodPickerDialog(
                selectedFilter = uiState.filterState.dateFilter,
                today = today,
                onSelectFilter = onSelectDateFilter,
                onSelectCustomRange = {
                    activeModal = ActiveTransactionModal.CUSTOM_DATE_RANGE
                },
                onDismissRequest = { activeModal = ActiveTransactionModal.NONE },
            )
        }

        ActiveTransactionModal.CUSTOM_DATE_RANGE -> {
            TransactionCustomDateRangeDialog(
                initialRange = uiState.filterState.dateFilter as? TransactionDateFilter.CustomRange,
                onConfirm = { start, end ->
                    onSelectDateFilter(
                        TransactionDateFilter.CustomRange(startDate = start, endDate = end),
                    )
                    activeModal = ActiveTransactionModal.NONE
                },
                onDismissRequest = { activeModal = ActiveTransactionModal.NONE },
            )
        }

        ActiveTransactionModal.ACCOUNT_FILTER -> {
            TransactionAccountFilterSheet(
                accounts = uiState.accounts,
                selectedAccountId = uiState.filterState.selectedAccountId,
                locale = locale,
                onSelectAccount = onSelectAccount,
                onDismissRequest = { activeModal = ActiveTransactionModal.NONE },
            )
        }

        ActiveTransactionModal.CATEGORY_FILTER -> {
            TransactionCategoryFilterSheet(
                categories = uiState.categories,
                selectedCategoryIds = uiState.filterState.selectedCategoryIds,
                onApply = onApplyCategories,
                onManageCategories = onManageCategories,
                onDismissRequest = { activeModal = ActiveTransactionModal.NONE },
            )
        }

        ActiveTransactionModal.SORT_ORDER -> {
            TransactionSortSheet(
                selectedSort = uiState.filterState.sortOrder,
                onSelectSort = onSelectSortOrder,
                onDismissRequest = { activeModal = ActiveTransactionModal.NONE },
            )
        }
    }
}

@Composable
private fun TransactionsStickyHeader(
    isScrolled: Boolean,
    showSearchAction: Boolean,
    isSearchExpanded: Boolean,
    searchQueryState: TextFieldState,
    onManageCategories: () -> Unit,
    onToggleSearch: () -> Unit,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isScrolled || isSearchExpanded) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "transactionsHeaderContainerColor",
    )
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled || isSearchExpanded) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "transactionsHeaderDividerAlpha",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.nav_transactions),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                subtitle = {},
                actions = {
                    Row(
                        modifier = Modifier.padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onManageCategories,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_category),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.transactions_categories_button))
                        }

                        if (showSearchAction) {
                            FilledTonalIconToggleButton(
                                checked = isSearchExpanded,
                                onCheckedChange = { onToggleSearch() },
                                shapes = IconButtonDefaults.toggleableShapes(),
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (isSearchExpanded) R.drawable.ic_close else R.drawable.ic_search,
                                    ),
                                    contentDescription = stringResource(
                                        if (isSearchExpanded) {
                                            R.string.transactions_search_close
                                        } else {
                                            R.string.transactions_search_open
                                        },
                                    ),
                                )
                            }
                        }
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )

            AnimatedVisibility(
                visible = showSearchAction && isSearchExpanded,
                enter = expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                    fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                    fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                OutlinedTextField(
                    state = searchQueryState,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.transactions_search_placeholder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = if (searchQueryState.text.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = onClearSearch,
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close),
                                    contentDescription = stringResource(R.string.transactions_search_clear),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = SECTION_HORIZONTAL_PADDING,
                            end = SECTION_HORIZONTAL_PADDING,
                            bottom = 12.dp,
                        ),
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = dividerAlpha),
            )
        }
    }
}

@Composable
private fun PeriodNavigatorBar(
    dateFilter: TransactionDateFilter,
    today: LocalDate,
    locale: Locale,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenPeriodPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val periodLabel = formatTransactionPeriodLabel(
        filter = dateFilter,
        today = today,
        locale = locale,
    )
    val periodDescription = stringResource(R.string.transactions_change_period, periodLabel)
    val isMonthMode = dateFilter is TransactionDateFilter.Month

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isMonthMode) {
            FilledTonalIconButton(
                onClick = onPreviousMonth,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.transactions_previous_month),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        FilledTonalButton(
            onClick = onOpenPeriodPicker,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .semantics { contentDescription = periodDescription },
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_calendar_today),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = periodLabel,
                style = MaterialTheme.typography.titleSmallEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }

        if (isMonthMode) {
            FilledTonalIconButton(
                onClick = onNextMonth,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = stringResource(R.string.transactions_next_month),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun TransactionsSummaryCard(
    summary: TransactionPeriodSummary,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val extendedColors = ChremaThemeDefaults.extendedColors
    val formattedNet = remember(summary.netFlow, locale) {
        formatSignedNetAmount(amount = summary.netFlow, locale = locale)
    }
    val formattedIncome = remember(summary.totalIncome, locale) {
        formatCurrency(amount = summary.totalIncome, locale = locale)
    }
    val formattedExpense = remember(summary.totalExpense, locale) {
        formatCurrency(amount = summary.totalExpense, locale = locale)
    }

    val totalVolume = remember(summary.totalIncome, summary.totalExpense) {
        summary.totalIncome.add(summary.totalExpense)
    }
    val targetIncomeRatio = remember(summary.totalIncome, totalVolume) {
        if (totalVolume > BigDecimal.ZERO) {
            summary.totalIncome
                .divide(totalVolume, 4, RoundingMode.HALF_UP)
                .toFloat()
                .coerceIn(0f, 1f)
        } else {
            0f
        }
    }
    val animatedIncomeRatio by animateFloatAsState(
        targetValue = targetIncomeRatio,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "transactionsIncomeRatio",
    )

    val netColor = when (summary.netFlow.signum()) {
        1 -> extendedColors.income
        -1 -> extendedColors.expense
        else -> MaterialTheme.colorScheme.onSurface
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.transactions_summary_net_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formattedNet,
                        style = MaterialTheme.typography.headlineMediumEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = netColor,
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 18.sp,
                            maxFontSize = 28.sp,
                        ),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.transactions_count,
                            summary.transactionCount,
                            summary.transactionCount,
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            // Proportional income vs expense split bar
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
            ) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                if (totalVolume <= BigDecimal.ZERO) {
                    drawRoundRect(color = trackColor, cornerRadius = radius)
                } else {
                    val gapPx = if ((animatedIncomeRatio > 0.01f) && (animatedIncomeRatio < 0.99f)) {
                        3.dp.toPx()
                    } else {
                        0f
                    }
                    val usableWidth = (size.width - gapPx).coerceAtLeast(0f)
                    val incomeWidth = usableWidth * animatedIncomeRatio
                    val expenseWidth = usableWidth - incomeWidth

                    if (incomeWidth > 0f) {
                        drawRoundRect(
                            color = extendedColors.income,
                            topLeft = Offset.Zero,
                            size = Size(width = incomeWidth, height = size.height),
                            cornerRadius = radius,
                        )
                    }
                    if (expenseWidth > 0f) {
                        drawRoundRect(
                            color = extendedColors.expense,
                            topLeft = Offset(x = incomeWidth + gapPx, y = 0f),
                            size = Size(width = expenseWidth, height = size.height),
                            cornerRadius = radius,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SummaryFlowTile(
                    label = stringResource(R.string.transactions_summary_income_label),
                    formattedAmount = formattedIncome,
                    iconRes = R.drawable.ic_income,
                    containerColor = extendedColors.incomeContainer.copy(alpha = 0.55f),
                    accentColor = extendedColors.income,
                    onContainerColor = extendedColors.onIncomeContainer,
                    modifier = Modifier.weight(1f),
                )

                SummaryFlowTile(
                    label = stringResource(R.string.transactions_summary_expense_label),
                    formattedAmount = formattedExpense,
                    iconRes = R.drawable.ic_expense,
                    containerColor = extendedColors.expenseContainer.copy(alpha = 0.55f),
                    accentColor = extendedColors.expense,
                    onContainerColor = extendedColors.onExpenseContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            if (summary.transferVolume > BigDecimal.ZERO) {
                val formattedTransfers = remember(summary.transferVolume, locale) {
                    formatCurrency(amount = summary.transferVolume, locale = locale)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_swap_horiz),
                        contentDescription = null,
                        tint = extendedColors.transfer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(
                            R.string.transactions_summary_transfers_label,
                            formattedTransfers,
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryFlowTile(
    label: String,
    formattedAmount: String,
    iconRes: Int,
    containerColor: Color,
    accentColor: Color,
    onContainerColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = onContainerColor.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = formattedAmount,
                style = MaterialTheme.typography.titleMediumEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = onContainerColor,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 12.sp,
                    maxFontSize = 16.sp,
                ),
            )
        }
    }
}

@Composable
private fun TransactionsFilterRow(
    filterState: TransactionFilterState,
    categories: List<TransactionCategory>,
    selectedAccountName: String?,
    onSelectType: (TransactionType?) -> Unit,
    onOpenAccountSheet: () -> Unit,
    onOpenCategorySheet: () -> Unit,
    onOpenSortSheet: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = SECTION_HORIZONTAL_PADDING),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (filterState.hasActiveSecondaryFilters) {
            FilterChip(
                selected = false,
                onClick = onClearFilters,
                shapes = FilterChipDefaults.shapes(),
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = { Text(text = stringResource(R.string.transactions_filter_clear)) },
            )
        }

        TransactionType.entries.forEach { type ->
            val isSelected = filterState.selectedType == type
            FilterChip(
                selected = isSelected,
                onClick = { onSelectType(type) },
                shapes = FilterChipDefaults.shapes(),
                leadingIcon = {
                    Icon(
                        painter = painterResource(type.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = { Text(text = stringResource(type.labelRes())) },
            )
        }

        FilterChip(
            selected = selectedAccountName != null,
            onClick = onOpenAccountSheet,
            shapes = FilterChipDefaults.shapes(),
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_accounts_outlined),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
            label = {
                Text(
                    text = selectedAccountName ?: stringResource(R.string.transactions_filter_account),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
        )

        if (filterState.selectedType != TransactionType.TRANSFER) {
            val categoryCount = filterState.selectedCategoryIds.size
            val categoryLabel = when (categoryCount) {
                0 -> stringResource(R.string.transactions_filter_category)
                1 -> {
                    val singleId = filterState.selectedCategoryIds.first()
                    categories.firstOrNull { it.id == singleId }?.name
                        ?: pluralStringResource(
                            R.plurals.transactions_filter_categories_count,
                            1,
                            1,
                        )
                }

                else -> pluralStringResource(
                    R.plurals.transactions_filter_categories_count,
                    categoryCount,
                    categoryCount,
                )
            }
            FilterChip(
                selected = categoryCount > 0,
                onClick = onOpenCategorySheet,
                shapes = FilterChipDefaults.shapes(),
                label = {
                    Text(
                        text = categoryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        }

        FilterChip(
            selected = filterState.sortOrder != TransactionSortOrder.NEWEST,
            onClick = onOpenSortSheet,
            shapes = FilterChipDefaults.shapes(),
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_sort),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
            label = {
                Text(text = stringResource(filterState.sortOrder.labelRes))
            },
        )
    }
}

@Composable
private fun TransactionDayGroupSection(
    dayGroup: TransactionDayGroup,
    today: LocalDate,
    locale: Locale,
    onTransactionClick: (Long) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extendedColors = ChremaThemeDefaults.extendedColors
    val dayLabel = formatRelativeDayLabel(date = dayGroup.date, today = today, locale = locale)
    val formattedDayNet = remember(dayGroup.netFlow, locale) {
        formatSignedNetAmount(amount = dayGroup.netFlow, locale = locale)
    }
    val dayNetColor = when (dayGroup.netFlow.signum()) {
        1 -> extendedColors.income
        -1 -> extendedColors.expense
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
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

            if (dayGroup.netFlow.signum() != 0) {
                Text(
                    text = formattedDayNet,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = dayNetColor,
                    maxLines = 1,
                )
            }
        }

        dayGroup.transactions.forEachIndexed { index, transaction ->
            val shapes = ListItemDefaults.segmentedShapes(
                index = index,
                count = dayGroup.transactions.size,
            )
            SwipeableTransactionRow(
                transaction = transaction,
                shapes = shapes,
                locale = locale,
                showDateInsteadOfAccount = false,
                onClick = { onTransactionClick(transaction.id) },
                onDelete = { onDeleteTransaction(transaction.id) },
            )
        }
    }
}

@Composable
private fun SwipeableTransactionRow(
    transaction: TransactionRecord,
    shapes: ListItemShapes,
    locale: Locale,
    showDateInsteadOfAccount: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier
            .fillMaxWidth()
            .clip(shapes.shape),
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        onDismiss = { direction ->
            if (direction == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
            }
        },
        backgroundContent = {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = shapes.shape,
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        },
    ) {
        TransactionRowItem(
            transaction = transaction,
            shapes = shapes,
            locale = locale,
            onClick = onClick,
            showDateInsteadOfAccount = showDateInsteadOfAccount,
        )
    }
}

@Composable
private fun TransactionsNoAccountsEmptyState(
    onAddAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_accounts_outlined),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.transactions_empty_no_accounts_title),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.transactions_empty_no_accounts_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onAddAccount,
                shapes = ButtonDefaults.shapes(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.accounts_add_button))
            }
        }
    }
}

@Composable
private fun TransactionsEmptyState(
    onAddTransaction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_transactions_outlined),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.transactions_empty_title),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.transactions_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onAddTransaction,
                shapes = ButtonDefaults.shapes(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.transactions_add_button))
            }
        }
    }
}

@Composable
private fun TransactionsFilteredEmptyState(
    hasSecondaryFilters: Boolean,
    isAllTime: Boolean,
    onResetFilters: () -> Unit,
    onViewAllTime: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.transactions_empty_filtered_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.transactions_empty_filtered_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasSecondaryFilters) {
                    FilledTonalButton(
                        onClick = onResetFilters,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(text = stringResource(R.string.transactions_reset_filters_button))
                    }
                }
                if (!isAllTime) {
                    TextButton(
                        onClick = onViewAllTime,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(text = stringResource(R.string.transactions_view_all_time_button))
                    }
                }
            }
        }
    }
}

@Preview(name = "Populated - Light", showBackground = true)
@Preview(
    name = "Populated - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TransactionsScreenPopulatedPreview() {
    val today = LocalDate.of(2026, 12, 22)
    val todayMillis = today.atTime(10, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val yesterdayMillis = today.minusDays(1).atTime(18, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val checking = TransactionAccountRef(id = 1, name = "Main Checking")
    val savings = TransactionAccountRef(id = 2, name = "Savings")

    val sampleTxs = listOf(
        TransactionRecord(
            id = 1,
            type = TransactionType.EXPENSE,
            amount = BigDecimal("14.50"),
            title = "Blue Bottle Coffee",
            note = "Morning latte",
            category = TransactionCategory(1, "Food & Dining", TransactionType.EXPENSE),
            account = checking,
            destinationAccount = null,
            occurredAt = todayMillis,
            createdAt = todayMillis,
        ),
        TransactionRecord(
            id = 2,
            type = TransactionType.TRANSFER,
            amount = BigDecimal("500.00"),
            title = "",
            note = "",
            category = null,
            account = checking,
            destinationAccount = savings,
            occurredAt = todayMillis,
            createdAt = todayMillis,
        ),
        TransactionRecord(
            id = 3,
            type = TransactionType.INCOME,
            amount = BigDecimal("3200.00"),
            title = "Monthly Payroll",
            note = "",
            category = TransactionCategory(2, "Salary", TransactionType.INCOME),
            account = checking,
            destinationAccount = null,
            occurredAt = yesterdayMillis,
            createdAt = yesterdayMillis,
        ),
    )

    ChremaTheme {
        Surface {
            TransactionsScreen(
                uiState = TransactionsUiState(
                    isLoading = false,
                    accounts = listOf(
                        Account(1, null, "Main Checking", "", BigDecimal("5250.50")),
                        Account(2, null, "Savings", "", BigDecimal("9200.00")),
                    ),
                    categories = listOf(
                        TransactionCategory(1, "Food & Dining", TransactionType.EXPENSE),
                        TransactionCategory(2, "Salary", TransactionType.INCOME),
                    ),
                    hasAnyTransactions = true,
                    filterState = TransactionFilterState(
                        dateFilter = TransactionDateFilter.Month(YearMonth.of(2026, 12)),
                    ),
                    summary = TransactionPeriodSummary(
                        totalIncome = BigDecimal("3200.00"),
                        totalExpense = BigDecimal("14.50"),
                        netFlow = BigDecimal("3185.50"),
                        transferVolume = BigDecimal("500.00"),
                        transactionCount = 3,
                    ),
                    dayGroups = listOf(
                        TransactionDayGroup(
                            date = today,
                            transactions = sampleTxs.take(2),
                            netFlow = BigDecimal("-14.50"),
                        ),
                        TransactionDayGroup(
                            date = today.minusDays(1),
                            transactions = sampleTxs.drop(2),
                            netFlow = BigDecimal("3200.00"),
                        ),
                    ),
                    flatTransactions = sampleTxs,
                ),
                searchQueryState = rememberTextFieldState(),
                onAddTransaction = {},
                onTransactionClick = {},
                onAddAccount = {},
                onManageCategories = {},
                onClearSearchQuery = {},
                onSelectType = {},
                onSelectAccount = {},
                onApplyCategories = {},
                onSelectDateFilter = {},
                onStepMonth = {},
                onSelectSortOrder = {},
                onResetSecondaryFilters = {},
                onViewAllTime = {},
                onDeleteTransaction = {},
                onUndoDelete = {},
                onDismissUndoDelete = {},
            )
        }
    }
}

@Preview(name = "Empty - Light", showBackground = true)
@Composable
private fun TransactionsScreenEmptyPreview() {
    ChremaTheme {
        Surface {
            TransactionsScreen(
                uiState = TransactionsUiState(
                    isLoading = false,
                    accounts = listOf(Account(1, null, "Main Checking", "", BigDecimal("1000.00"))),
                    hasAnyTransactions = false,
                ),
                searchQueryState = rememberTextFieldState(),
                onAddTransaction = {},
                onTransactionClick = {},
                onAddAccount = {},
                onManageCategories = {},
                onClearSearchQuery = {},
                onSelectType = {},
                onSelectAccount = {},
                onApplyCategories = {},
                onSelectDateFilter = {},
                onStepMonth = {},
                onSelectSortOrder = {},
                onResetSecondaryFilters = {},
                onViewAllTime = {},
                onDeleteTransaction = {},
                onUndoDelete = {},
                onDismissUndoDelete = {},
            )
        }
    }
}
