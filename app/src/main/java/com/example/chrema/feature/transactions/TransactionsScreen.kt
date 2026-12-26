package com.example.chrema.feature.transactions

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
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
import com.example.chrema.ui.ChremaCustomDateRangeDialog
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateAction
import com.example.chrema.ui.ChremaEmptyStateActionStyle
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize
import com.example.chrema.ui.ChremaPeriodPickerSheet
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.formatPeriodLabel
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

private enum class ActiveTransactionModal {
    NONE,
    PERIOD_PICKER,
    CUSTOM_DATE_RANGE,
    FILTERS,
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
            onApplyFilters = transactionsViewModel::onApplyFilters,
            onRemoveAccountFilter = transactionsViewModel::onRemoveAccountFilter,
            onRemoveCategoryFilter = transactionsViewModel::onRemoveCategoryFilter,
            onClearSheetFilters = transactionsViewModel::onClearSheetFilters,
            onSelectDateFilter = transactionsViewModel::onSelectDateFilter,
            onStepMonth = transactionsViewModel::onStepMonth,
            onSelectSortField = transactionsViewModel::onSelectSortField,
            onToggleSortDirection = transactionsViewModel::onToggleSortDirection,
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
    onApplyFilters: (TransactionType?, Set<Long>, Set<Long>) -> Unit,
    onRemoveAccountFilter: (Long) -> Unit,
    onRemoveCategoryFilter: (Long) -> Unit,
    onClearSheetFilters: () -> Unit,
    onSelectDateFilter: (PeriodDateFilter) -> Unit,
    onStepMonth: (Long) -> Unit,
    onSelectSortField: (TransactionSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    onResetSecondaryFilters: () -> Unit,
    onViewAllTime: () -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onUndoDelete: () -> Unit,
    onDismissUndoDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val emptyScrollState = rememberScrollState()
    val isFullEmptyState = !uiState.isLoading && (!uiState.hasAccounts || !uiState.hasAnyTransactions)
    val isScrolled by remember(isFullEmptyState) {
        derivedStateOf {
            if (isFullEmptyState) {
                emptyScrollState.value > 0
            } else {
                (listState.firstVisibleItemIndex > 0) || (listState.firstVisibleItemScrollOffset > 0)
            }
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
        if (isFullEmptyState) {
            Column(modifier = Modifier.fillMaxSize()) {
                TransactionsStickyHeader(
                    isScrolled = isScrolled,
                    showSearchAction = false,
                    isSearchExpanded = false,
                    searchQueryState = searchQueryState,
                    onManageCategories = onManageCategories,
                    onToggleSearch = {},
                    onClearSearch = onClearSearchQuery,
                )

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
                            onAddAccount = onAddAccount,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        TransactionsEmptyState(
                            onAddTransaction = onAddTransaction,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = spacing.fabScrollContentPadding,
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

                if (!uiState.isLoading) {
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
                                    start = spacing.screenHorizontal,
                                    end = spacing.screenHorizontal,
                                    top = spacing.md,
                                    bottom = spacing.md,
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
                                    start = spacing.screenHorizontal,
                                    end = spacing.screenHorizontal,
                                    bottom = spacing.md,
                                ),
                        )
                    }

                    item(key = "transactions_filters") {
                        TransactionsFilterAndSortControls(
                            filterState = uiState.filterState,
                            selectedAccounts = uiState.selectedAccounts,
                            selectedCategories = uiState.selectedCategories,
                            onSelectType = onSelectType,
                            onOpenFilterSheet = { activeModal = ActiveTransactionModal.FILTERS },
                            onSelectSortField = onSelectSortField,
                            onToggleSortDirection = onToggleSortDirection,
                            onRemoveAccountFilter = onRemoveAccountFilter,
                            onRemoveCategoryFilter = onRemoveCategoryFilter,
                            onClearSheetFilters = onClearSheetFilters,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = spacing.sm),
                        )
                    }

                    if (uiState.flatTransactions.isEmpty()) {
                        item(key = "transactions_filtered_empty") {
                            TransactionsFilteredEmptyState(
                                hasSecondaryFilters = uiState.filterState.hasActiveSecondaryFilters,
                                isAllTime = uiState.filterState.dateFilter is PeriodDateFilter.AllTime,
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
                                    .padding(
                                        horizontal = spacing.screenHorizontal,
                                        vertical = spacing.screenTop,
                                    ),
                            )
                        }
                    } else if (uiState.isAmountSortActive) {
                        item(key = "transactions_amount_sort_header") {
                            Row(
                                modifier = Modifier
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
                                        if (uiState.filterState.sortDirection == TransactionSortDirection.DESCENDING) {
                                            R.string.transactions_sort_highest_amount
                                        } else {
                                            R.string.transactions_sort_lowest_amount
                                        },
                                    ),
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.transactions_count,
                                        uiState.flatTransactions.size,
                                        uiState.flatTransactions.size,
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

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
                                showDateInSubtitle = true,
                                onClick = { onTransactionClick(transaction.id) },
                                onDelete = { onDeleteTransaction(transaction.id) },
                                modifier = Modifier.padding(
                                    start = spacing.screenHorizontal,
                                    end = spacing.screenHorizontal,
                                    bottom = if (index == uiState.flatTransactions.lastIndex) {
                                        spacing.none
                                    } else {
                                        ListItemDefaults.SegmentedGap
                                    },
                                ),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = uiState.dayGroups,
                            key = { _, group -> "day_${group.date}" },
                        ) { index, dayGroup ->
                            TransactionDayGroupSection(
                                dayGroup = dayGroup,
                                today = today,
                                locale = locale,
                                onTransactionClick = onTransactionClick,
                                onDeleteTransaction = onDeleteTransaction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = if (index == uiState.dayGroups.lastIndex) {
                                            spacing.none
                                        } else {
                                            spacing.sectionGap
                                        },
                                    ),
                            )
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
                .padding(spacing.fabMargin)
                .animateFloatingActionButton(
                    visible = uiState.hasAccounts && uiState.hasAnyTransactions,
                    alignment = Alignment.BottomEnd,
                ),
        )
    }

    when (activeModal) {
        ActiveTransactionModal.NONE -> Unit

        ActiveTransactionModal.PERIOD_PICKER -> {
            ChremaPeriodPickerSheet(
                selectedFilter = uiState.filterState.dateFilter,
                today = today,
                locale = locale,
                onSelectFilter = onSelectDateFilter,
                onSelectCustomRange = {
                    activeModal = ActiveTransactionModal.CUSTOM_DATE_RANGE
                },
                onDismissRequest = { activeModal = ActiveTransactionModal.NONE },
            )
        }

        ActiveTransactionModal.CUSTOM_DATE_RANGE -> {
            ChremaCustomDateRangeDialog(
                initialRange = uiState.filterState.dateFilter as? PeriodDateFilter.CustomRange,
                onConfirm = { start, end ->
                    onSelectDateFilter(
                        PeriodDateFilter.CustomRange(startDate = start, endDate = end),
                    )
                    activeModal = ActiveTransactionModal.NONE
                },
                onDismissRequest = { activeModal = ActiveTransactionModal.NONE },
            )
        }

        ActiveTransactionModal.FILTERS -> {
            TransactionFilterSheet(
                filterState = uiState.filterState,
                accounts = uiState.accounts,
                categories = uiState.categories,
                periodTransactions = uiState.periodTransactions,
                locale = locale,
                onApplyFilters = onApplyFilters,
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
    val spacing = ChremaThemeDefaults.spacing
    val keyboardController = LocalSoftwareKeyboardController.current

    ChremaTopAppBar(
        title = stringResource(R.string.nav_transactions),
        isScrolled = isScrolled || isSearchExpanded,
        modifier = modifier,
        actions = {
            Row(
                modifier = Modifier.padding(end = spacing.topBarActionEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            ) {
                FilledTonalButton(
                    onClick = onManageCategories,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = spacing.compactButtonContentPadding,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_category),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(spacing.compactGap))
                    Text(text = stringResource(R.string.transactions_categories_button))
                }

                if (showSearchAction) {
                    FilledTonalIconToggleButton(
                        checked = isSearchExpanded,
                        onCheckedChange = {
                            if (isSearchExpanded) {
                                keyboardController?.hide()
                            }
                            onToggleSearch()
                        },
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
        bottomContent = {
            AnimatedVisibility(
                visible = showSearchAction && isSearchExpanded,
                enter = expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                    fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                    fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }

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
                            modifier = Modifier
                                .padding(start = spacing.sm)
                                .size(20.dp),
                        )
                    },
                    trailingIcon = {
                        val hasQuery = searchQueryState.text.isNotEmpty()
                        IconButton(
                            onClick = {
                                if (hasQuery) {
                                    onClearSearch()
                                } else {
                                    keyboardController?.hide()
                                    onToggleSearch()
                                }
                            },
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.padding(end = spacing.sm),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_cancel),
                                contentDescription = stringResource(
                                    if (hasQuery) {
                                        R.string.transactions_search_clear
                                    } else {
                                        R.string.transactions_search_close
                                    },
                                ),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { keyboardController?.hide() },
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = spacing.screenHorizontal,
                            end = spacing.screenHorizontal,
                            bottom = spacing.md,
                        )
                        .focusRequester(focusRequester),
                )
            }
        },
    )
}

@Composable
private fun PeriodNavigatorBar(
    dateFilter: PeriodDateFilter,
    today: LocalDate,
    locale: Locale,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenPeriodPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val hapticFeedback = LocalHapticFeedback.current
    val periodLabel = formatPeriodLabel(
        filter = dateFilter,
        today = today,
        locale = locale,
    )
    val periodDescription = stringResource(R.string.transactions_change_period, periodLabel)
    val prevLabel = stringResource(R.string.transactions_previous_month)
    val nextLabel = stringResource(R.string.transactions_next_month)
    val isMonthMode = dateFilter is PeriodDateFilter.Month
    val buttonColors = ButtonDefaults.filledTonalButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        if (isMonthMode) {
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPreviousMonth()
                        },
                        shapes = ButtonDefaults.shapes(
                            shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                            pressedShape = ButtonGroupDefaults.connectedLeadingButtonPressShape,
                        ),
                        colors = buttonColors,
                        contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
                        interactionSource = interactionSource,
                        modifier = Modifier.animateWidth(
                            interactionSource = interactionSource,
                            compressionLimit = spacing.xs,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_left),
                            contentDescription = prevLabel,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = prevLabel) },
                        onClick = {
                            onPreviousMonth()
                            state.dismiss()
                        },
                    )
                },
            )
        }

        customItem(
            buttonGroupContent = {
                val interactionSource = remember { MutableInteractionSource() }
                FilledTonalButton(
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenPeriodPicker()
                    },
                    shapes = if (isMonthMode) {
                        ButtonDefaults.shapes(
                            shape = ShapeDefaults.Small,
                            pressedShape = ButtonGroupDefaults.connectedMiddleButtonPressShape,
                        )
                    } else {
                        ButtonDefaults.shapes()
                    },
                    colors = buttonColors,
                    contentPadding = PaddingValues(
                        horizontal = spacing.buttonHorizontal,
                        vertical = spacing.none,
                    ),
                    interactionSource = interactionSource,
                    modifier = Modifier
                        .weight(1f)
                        .animateWidth(
                            interactionSource = interactionSource,
                            compressionLimit = spacing.sm,
                        )
                        .semantics { contentDescription = periodDescription },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_calendar_today),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(spacing.inlineGap))
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(spacing.microGap))
                    Icon(
                        painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
            menuContent = { state ->
                DropdownMenuItem(
                    text = { Text(text = periodLabel) },
                    onClick = {
                        onOpenPeriodPicker()
                        state.dismiss()
                    },
                )
            },
        )

        if (isMonthMode) {
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNextMonth()
                        },
                        shapes = ButtonDefaults.shapes(
                            shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                            pressedShape = ButtonGroupDefaults.connectedTrailingButtonPressShape,
                        ),
                        colors = buttonColors,
                        contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
                        interactionSource = interactionSource,
                        modifier = Modifier.animateWidth(
                            interactionSource = interactionSource,
                            compressionLimit = spacing.xs,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = nextLabel,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = nextLabel) },
                        onClick = {
                            onNextMonth()
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun TransactionsSummaryCard(
    summary: TransactionPeriodSummary,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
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
                .padding(spacing.heroCardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.listItemTextGap),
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
                        modifier = Modifier.padding(spacing.pillContentPadding),
                    )
                }
            }

            // Proportional income vs expense split bar
            val splitBarGap = spacing.connectedCardGap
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
                        splitBarGap.toPx()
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
                horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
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
                    horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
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
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.microGap),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.microGap),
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
private fun TransactionsFilterAndSortControls(
    filterState: TransactionFilterState,
    selectedAccounts: List<Account>,
    selectedCategories: List<TransactionCategory>,
    onSelectType: (TransactionType?) -> Unit,
    onOpenFilterSheet: () -> Unit,
    onSelectSortField: (TransactionSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    onRemoveAccountFilter: (Long) -> Unit,
    onRemoveCategoryFilter: (Long) -> Unit,
    onClearSheetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeFilterCount = filterState.activeSheetFilterCount
    val hasActiveSheetFilters = activeFilterCount > 0

    val filterButtonDescription = if (hasActiveSheetFilters) {
        pluralStringResource(
            R.plurals.transactions_filter_button_active_description,
            activeFilterCount,
            activeFilterCount,
        )
    } else {
        stringResource(R.string.transactions_filter_button_description)
    }

    val spacing = ChremaThemeDefaults.spacing
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.microGap),
    ) {
        // 1. Always-visible Filters + Sort-by / Order-by split-button bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FilledTonalButton(
                onClick = onOpenFilterSheet,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (hasActiveSheetFilters) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (hasActiveSheetFilters) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                ),
                contentPadding = PaddingValues(
                    start = spacing.md,
                    end = if (hasActiveSheetFilters) {
                        spacing.sm
                    } else {
                        spacing.buttonHorizontal
                    },
                    top = spacing.none,
                    bottom = spacing.none,
                ),
                modifier = Modifier
                    .height(SplitButtonDefaults.SmallContainerHeight)
                    .semantics { contentDescription = filterButtonDescription },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_tune),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(spacing.compactGap))
                Text(
                    text = stringResource(R.string.transactions_filter_button),
                    style = if (hasActiveSheetFilters) {
                        MaterialTheme.typography.labelLargeEmphasized
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    maxLines = 1,
                )
                if (hasActiveSheetFilters) {
                    Spacer(modifier = Modifier.width(spacing.inlineGap))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(
                            text = activeFilterCount.toString(),
                            style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            modifier = Modifier.padding(spacing.badgeContentPadding),
                        )
                    }
                }
            }

            TransactionsSortControl(
                sortField = filterState.sortField,
                sortDirection = filterState.sortDirection,
                onSelectSortField = onSelectSortField,
                onToggleSortDirection = onToggleSortDirection,
            )
        }

        // 2. Dismissible active filter pills (only shown when type, accounts, or categories are filtered)
        val selectedType = filterState.selectedType
        val hasPills = (selectedType != null) ||
            selectedAccounts.isNotEmpty() ||
            selectedCategories.isNotEmpty()
        AnimatedVisibility(
            visible = hasPills,
            enter = expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            val extendedColors = ChremaThemeDefaults.extendedColors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                selectedType?.let { type ->
                    val typeLabel = stringResource(type.labelRes())
                    val removeDesc = stringResource(
                        R.string.transactions_filter_remove_chip,
                        typeLabel,
                    )
                    val typeContainer = transactionTypeContainerColor(type)
                    val typeContent = transactionTypeOnContainerColor(type)
                    InputChip(
                        selected = true,
                        onClick = { onSelectType(null) },
                        shapes = InputChipDefaults.shapes(),
                        border = null,
                        colors = InputChipDefaults.inputChipColors(
                            selectedContainerColor = typeContainer,
                            selectedLabelColor = typeContent,
                            selectedLeadingIconColor = typeContent,
                            selectedTrailingIconColor = typeContent,
                        ),
                        leadingIcon = {
                            Icon(
                                painter = painterResource(type.iconRes()),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = typeLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                        },
                        modifier = Modifier.semantics { contentDescription = removeDesc },
                    )
                }

                selectedAccounts.forEach { account ->
                    val removeDesc = stringResource(
                        R.string.transactions_filter_remove_chip,
                        account.name,
                    )
                    InputChip(
                        selected = true,
                        onClick = { onRemoveAccountFilter(account.id) },
                        shapes = InputChipDefaults.shapes(),
                        border = null,
                        colors = InputChipDefaults.inputChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedTrailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_accounts_outlined),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = account.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                        },
                        modifier = Modifier.semantics { contentDescription = removeDesc },
                    )
                }

                selectedCategories.forEach { category ->
                    val removeDesc = stringResource(
                        R.string.transactions_filter_remove_chip,
                        category.name,
                    )
                    val chipContainer = when (category.type) {
                        TransactionType.EXPENSE -> extendedColors.expenseContainer
                        TransactionType.INCOME -> extendedColors.incomeContainer
                        TransactionType.TRANSFER -> extendedColors.transferContainer
                    }
                    val chipContent = when (category.type) {
                        TransactionType.EXPENSE -> extendedColors.onExpenseContainer
                        TransactionType.INCOME -> extendedColors.onIncomeContainer
                        TransactionType.TRANSFER -> extendedColors.onTransferContainer
                    }
                    InputChip(
                        selected = true,
                        onClick = { onRemoveCategoryFilter(category.id) },
                        shapes = InputChipDefaults.shapes(),
                        border = null,
                        colors = InputChipDefaults.inputChipColors(
                            selectedContainerColor = chipContainer,
                            selectedLabelColor = chipContent,
                            selectedLeadingIconColor = chipContent,
                            selectedTrailingIconColor = chipContent,
                        ),
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_category),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = category.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                        },
                        modifier = Modifier.semantics { contentDescription = removeDesc },
                    )
                }

                if (activeFilterCount >= 2) {
                    TextButton(
                        onClick = onClearSheetFilters,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(
                            horizontal = spacing.compactButtonHorizontal,
                            vertical = spacing.xs,
                        ),
                    ) {
                        Text(text = stringResource(R.string.transactions_filter_clear_all))
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionsSortControl(
    sortField: TransactionSortField,
    sortDirection: TransactionSortDirection,
    onSelectSortField: (TransactionSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val hapticFeedback = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(value = false) }

    val isFieldHighlighted = (sortField != TransactionSortField.DATE) || menuExpanded
    val isDirectionReversed = sortDirection != sortField.defaultDirection
    val isAscending = sortDirection == TransactionSortDirection.ASCENDING

    val fieldContainerColor by animateColorAsState(
        targetValue = if (isFieldHighlighted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "sortFieldContainerColor",
    )
    val fieldContentColor by animateColorAsState(
        targetValue = if (isFieldHighlighted) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "sortFieldContentColor",
    )

    val orderContainerColor by animateColorAsState(
        targetValue = if (isDirectionReversed) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "sortOrderContainerColor",
    )
    val orderContentColor by animateColorAsState(
        targetValue = if (isDirectionReversed) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "sortOrderContentColor",
    )

    val chevronRotation by animateFloatAsState(
        targetValue = if (menuExpanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "sortFieldChevronRotation",
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (isAscending) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "sortOrderArrowRotation",
    )

    val currentFieldLabel = stringResource(sortField.labelRes)
    val fieldDescription = stringResource(
        R.string.transactions_sort_field_description,
        currentFieldLabel,
    )
    val orderDescription = stringResource(
        when (sortField) {
            TransactionSortField.DATE -> if (isAscending) {
                R.string.transactions_sort_order_oldest_description
            } else {
                R.string.transactions_sort_order_newest_description
            }

            TransactionSortField.AMOUNT -> if (isAscending) {
                R.string.transactions_sort_order_lowest_description
            } else {
                R.string.transactions_sort_order_highest_description
            }
        },
    )
    val fields = TransactionSortField.entries

    Box(modifier = modifier) {
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.TonalLeadingButton(
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        menuExpanded = !menuExpanded
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = fieldContainerColor,
                        contentColor = fieldContentColor,
                    ),
                    shapes = SplitButtonDefaults.leadingButtonShapesFor(
                        SplitButtonDefaults.SmallContainerHeight,
                    ),
                    contentPadding = PaddingValues(
                        start = spacing.compactButtonHorizontal,
                        end = spacing.sm,
                    ),
                    modifier = Modifier
                        .animateContentSize(
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        )
                        .semantics { contentDescription = fieldDescription },
                ) {
                    val motionScheme = MaterialTheme.motionScheme
                    AnimatedContent(
                        targetState = sortField,
                        transitionSpec = {
                            val spatial = motionScheme.fastSpatialSpec<IntOffset>()
                            val effects = motionScheme.fastEffectsSpec<Float>()
                            (slideInVertically(animationSpec = spatial) { height -> height / 2 } +
                                fadeIn(animationSpec = effects))
                                .togetherWith(
                                    slideOutVertically(animationSpec = spatial) { height -> -height / 2 } +
                                        fadeOut(animationSpec = effects),
                                )
                                .using(SizeTransform(clip = false))
                        },
                        label = "sortFieldLabel",
                    ) { field ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                        ) {
                            Icon(
                                painter = painterResource(field.iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = stringResource(field.labelRes),
                                style = if (field != TransactionSortField.DATE) {
                                    MaterialTheme.typography.labelLargeEmphasized
                                } else {
                                    MaterialTheme.typography.labelLarge
                                },
                                maxLines = 1,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(spacing.xs))

                    Icon(
                        painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            },
            trailingButton = {
                SplitButtonDefaults.TonalTrailingButton(
                    checked = isDirectionReversed,
                    onCheckedChange = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleSortDirection()
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = orderContainerColor,
                        contentColor = orderContentColor,
                    ),
                    shapes = SplitButtonDefaults.trailingButtonShapesFor(
                        SplitButtonDefaults.SmallContainerHeight,
                    ),
                    modifier = Modifier.semantics {
                        contentDescription = orderDescription
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_downward),
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = arrowRotation },
                    )
                }
            },
        )

        DropdownMenuPopup(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
                dropdownMenuAnchorPosition = MenuAnchorPosition.Below,
                offset = DpOffset(
                    x = spacing.none,
                    y = spacing.xs,
                ),
            ),
            modifier = Modifier.padding(
                start = spacing.dropdownMenuShadowHorizontal,
                top = spacing.dropdownMenuShadowTop,
                end = spacing.dropdownMenuShadowHorizontal,
                bottom = spacing.dropdownMenuShadowBottom,
            ),
        ) {
            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 0, count = 1),
                modifier = Modifier.widthIn(min = 228.dp),
            ) {
                fields.forEachIndexed { index, field ->
                    val isSelected = field == sortField
                    SelectableDropdownMenuItem(
                        selected = isSelected,
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            menuExpanded = false
                            onSelectSortField(field)
                        },
                        text = {
                            Text(
                                text = stringResource(field.labelRes),
                                style = if (isSelected) {
                                    MaterialTheme.typography.titleSmallEmphasized
                                } else {
                                    MaterialTheme.typography.titleSmall
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        supportingText = {
                            Text(
                                text = stringResource(field.descriptionRes),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        shapes = MenuDefaults.itemShape(index = index, count = fields.size),
                        colors = MenuDefaults.selectableItemColors(),
                        leadingIcon = {
                            Icon(
                                painter = painterResource(field.iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                        selectedLeadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                    )
                }
            }
        }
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
    val spacing = ChremaThemeDefaults.spacing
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
                .padding(horizontal = spacing.sectionHeaderInset, vertical = spacing.compactGap),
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
    showDateInSubtitle: Boolean = false,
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
                        .padding(horizontal = ChremaThemeDefaults.spacing.screenHorizontal),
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
            showDateInSubtitle = showDateInSubtitle,
        )
    }
}

@Composable
private fun TransactionsNoAccountsEmptyState(
    onAddAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChremaEmptyState(
        iconRes = R.drawable.ic_accounts_outlined,
        title = stringResource(R.string.transactions_empty_no_accounts_title),
        description = stringResource(R.string.transactions_empty_no_accounts_subtitle),
        primaryAction = ChremaEmptyStateAction(
            label = stringResource(R.string.accounts_add_button),
            onClick = onAddAccount,
            iconRes = R.drawable.ic_add,
        ),
        colors = ChremaEmptyStateDefaults.secondaryColors(),
        badgePolygons = ChremaEmptyStateDefaults.SecondaryPolygons,
        modifier = modifier,
    )
}

@Composable
private fun TransactionsEmptyState(
    onAddTransaction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChremaEmptyState(
        iconRes = R.drawable.ic_transactions_outlined,
        title = stringResource(R.string.transactions_empty_title),
        description = stringResource(R.string.transactions_empty_subtitle),
        primaryAction = ChremaEmptyStateAction(
            label = stringResource(R.string.transactions_add_button),
            onClick = onAddTransaction,
            iconRes = R.drawable.ic_add,
        ),
        colors = ChremaEmptyStateDefaults.colors(),
        badgePolygons = ChremaEmptyStateDefaults.PrimaryPolygons,
        modifier = modifier,
    )
}

@Composable
private fun TransactionsFilteredEmptyState(
    hasSecondaryFilters: Boolean,
    isAllTime: Boolean,
    onResetFilters: () -> Unit,
    onViewAllTime: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resetFiltersAction = if (hasSecondaryFilters) {
        ChremaEmptyStateAction(
            label = stringResource(R.string.transactions_reset_filters_button),
            onClick = onResetFilters,
        )
    } else {
        null
    }
    val viewAllTimeAction = if (!isAllTime) {
        ChremaEmptyStateAction(
            label = stringResource(R.string.transactions_view_all_time_button),
            onClick = onViewAllTime,
        )
    } else {
        null
    }

    ChremaEmptyState(
        iconRes = R.drawable.ic_search,
        title = stringResource(R.string.transactions_empty_filtered_title),
        description = stringResource(R.string.transactions_empty_filtered_subtitle),
        primaryAction = resetFiltersAction ?: viewAllTimeAction,
        secondaryAction = if (resetFiltersAction != null) viewAllTimeAction else null,
        size = ChremaEmptyStateSize.Compact,
        colors = ChremaEmptyStateDefaults.tertiaryColors(),
        badgePolygons = ChremaEmptyStateDefaults.TertiaryPolygons,
        primaryActionStyle = ChremaEmptyStateActionStyle.Tonal,
        modifier = modifier,
    )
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
                        dateFilter = PeriodDateFilter.Month(YearMonth.of(2026, 12)),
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
                onApplyFilters = { _, _, _ -> },
                onRemoveAccountFilter = {},
                onRemoveCategoryFilter = {},
                onClearSheetFilters = {},
                onSelectDateFilter = {},
                onStepMonth = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
                onResetSecondaryFilters = {},
                onViewAllTime = {},
                onDeleteTransaction = {},
                onUndoDelete = {},
                onDismissUndoDelete = {},
            )
        }
    }
}

@Preview(name = "Filtered & Sorted - Light", showBackground = true)
@Preview(
    name = "Filtered & Sorted - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TransactionsScreenFilteredPreview() {
    val today = LocalDate.of(2026, 12, 22)
    val zoneId = ZoneId.systemDefault()
    val todayMillis = today.atTime(10, 0).atZone(zoneId).toInstant().toEpochMilli()
    val checking = TransactionAccountRef(id = 1, name = "Main Checking")
    val sampleTxs = listOf(
        TransactionRecord(
            id = 1,
            type = TransactionType.EXPENSE,
            amount = BigDecimal("89.90"),
            title = "Whole Foods Market",
            note = "Weekly groceries",
            category = TransactionCategory(1, "Food & Dining", TransactionType.EXPENSE),
            account = checking,
            destinationAccount = null,
            occurredAt = todayMillis,
            createdAt = todayMillis,
        ),
        TransactionRecord(
            id = 2,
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
                        selectedType = TransactionType.EXPENSE,
                        selectedAccountIds = setOf(1L),
                        selectedCategoryIds = setOf(1L),
                        dateFilter = PeriodDateFilter.Month(YearMonth.of(2026, 12)),
                        sortField = TransactionSortField.AMOUNT,
                        sortDirection = TransactionSortDirection.ASCENDING,
                    ),
                    summary = TransactionPeriodSummary(
                        totalIncome = BigDecimal.ZERO,
                        totalExpense = BigDecimal("104.40"),
                        netFlow = BigDecimal("-104.40"),
                        transferVolume = BigDecimal.ZERO,
                        transactionCount = 2,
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
                onApplyFilters = { _, _, _ -> },
                onRemoveAccountFilter = {},
                onRemoveCategoryFilter = {},
                onClearSheetFilters = {},
                onSelectDateFilter = {},
                onStepMonth = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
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
@Preview(
    name = "Empty - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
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
                onApplyFilters = { _, _, _ -> },
                onRemoveAccountFilter = {},
                onRemoveCategoryFilter = {},
                onClearSheetFilters = {},
                onSelectDateFilter = {},
                onStepMonth = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
                onResetSecondaryFilters = {},
                onViewAllTime = {},
                onDeleteTransaction = {},
                onUndoDelete = {},
                onDismissUndoDelete = {},
            )
        }
    }
}
