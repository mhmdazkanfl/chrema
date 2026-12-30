package com.example.chrema.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.navigation.HomeNavKey
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateAction
import com.example.chrema.ui.ChremaEmptyStateActionStyle
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.components.ChremaTransactionRow
import com.example.chrema.ui.components.TransactionRowSubtitleMode
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaThemeDefaults

fun EntryProviderScope<NavKey>.homeEntry(
    onNavigateToAccounts: () -> Unit,
    onAccountClick: (Long) -> Unit,
    onAddAccount: () -> Unit,
    onNavigateToAssets: () -> Unit,
    onAssetClick: (Long) -> Unit,
    onNavigateToLiabilities: () -> Unit,
    onLiabilityClick: (Long) -> Unit,
    onNavigateToDebtsReceivables: () -> Unit,
    onDebtClick: (Long) -> Unit,
    onNavigateToRecurringBills: () -> Unit,
    onRecurringClick: (Long) -> Unit,
    onNavigateToTransactions: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onAddTransaction: () -> Unit,
) {
    entry<HomeNavKey> {
        val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
        val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()

        HomeScreen(
            uiState = uiState,
            onToggleBalanceVisibility = homeViewModel::onToggleBalanceVisibility,
            onSelectNetWorthRange = homeViewModel::onSelectNetWorthRange,
            onSelectCashFlowFilter = homeViewModel::onSelectCashFlowFilter,
            onNavigateToAccounts = onNavigateToAccounts,
            onAccountClick = onAccountClick,
            onAddAccount = onAddAccount,
            onNavigateToAssets = onNavigateToAssets,
            onAssetClick = onAssetClick,
            onNavigateToLiabilities = onNavigateToLiabilities,
            onLiabilityClick = onLiabilityClick,
            onNavigateToDebtsReceivables = onNavigateToDebtsReceivables,
            onDebtClick = onDebtClick,
            onNavigateToRecurringBills = onNavigateToRecurringBills,
            onRecurringClick = onRecurringClick,
            onNavigateToTransactions = onNavigateToTransactions,
            onTransactionClick = onTransactionClick,
            onAddTransaction = onAddTransaction,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onToggleBalanceVisibility: () -> Unit,
    onSelectNetWorthRange: (NetWorthRange) -> Unit,
    onSelectCashFlowFilter: (PeriodDateFilter) -> Unit,
    onNavigateToAccounts: () -> Unit,
    onAccountClick: (Long) -> Unit,
    onAddAccount: () -> Unit,
    onNavigateToAssets: () -> Unit,
    onAssetClick: (Long) -> Unit,
    onNavigateToLiabilities: () -> Unit,
    onLiabilityClick: (Long) -> Unit,
    onNavigateToDebtsReceivables: () -> Unit,
    onDebtClick: (Long) -> Unit,
    onNavigateToRecurringBills: () -> Unit,
    onRecurringClick: (Long) -> Unit,
    onNavigateToTransactions: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onAddTransaction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val isScrolled by listState.rememberIsScrolledState()
    val locale = rememberAppLocale()

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            HomeStickyHeader(
                userName = uiState.userName,
                isBalanceVisible = uiState.isBalanceVisible,
                isScrolled = isScrolled,
                showBalanceToggle = uiState.hasAccounts || uiState.hasAssets ||
                    uiState.hasLiabilities || uiState.hasDebtsReceivables || uiState.hasRecurringBills,
                onToggleBalanceVisibility = onToggleBalanceVisibility,
            )

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator()
                }
            } else {
                val seeAllLabel = stringResource(R.string.home_see_all)
                val accountsTitle = stringResource(R.string.home_accounts_title)
                val assetsTitle = stringResource(R.string.home_assets_title)
                val liabilitiesTitle = stringResource(R.string.home_liabilities_title)
                val debtsTitle = stringResource(R.string.home_debts_title)
                val upcomingBillsTitle = stringResource(R.string.home_upcoming_bills_title)
                val todayTxTitle = stringResource(R.string.home_today_transactions_title)

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        bottom = if (uiState.hasAccounts) spacing.fabScrollBottom else spacing.sheetBottom,
                    ),
                ) {
                    item(key = "net_worth_chart", contentType = "net_worth_chart") {
                        NetWorthChartSection(
                            series = uiState.netWorthSeries,
                            selectedRange = uiState.selectedNetWorthRange,
                            onSelectRange = onSelectNetWorthRange,
                            onAddAccount = onAddAccount,
                            isBalanceVisible = uiState.isBalanceVisible,
                            locale = locale,
                        )
                    }

                    item(key = "expense_income", contentType = "expense_income") {
                        ExpenseIncomeSection(
                            summary = uiState.expenseIncomeSummary,
                            onSelectFilter = onSelectCashFlowFilter,
                            isBalanceVisible = uiState.isBalanceVisible,
                            locale = locale,
                        )
                    }

                    item(key = "home_accounts_header", contentType = "section_header") {
                        HomeSectionHeader(
                            title = accountsTitle,
                            actionLabel = if (uiState.accountEntries.isNotEmpty()) seeAllLabel else null,
                            actionContentDescription = "$seeAllLabel $accountsTitle",
                            onActionClick = onNavigateToAccounts,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = spacing.screenHorizontal,
                                    end = spacing.sectionHeaderActionEnd,
                                    top = spacing.xs,
                                    bottom = spacing.sectionHeaderGap,
                                ),
                        )
                    }

                    if (uiState.accountEntries.isEmpty()) {
                        item(key = "home_accounts_empty", contentType = "empty_state") {
                            ChremaEmptyState(
                                iconRes = R.drawable.ic_accounts_outlined,
                                title = stringResource(R.string.home_accounts_empty_title),
                                description = stringResource(R.string.home_accounts_empty_subtitle),
                                primaryAction = ChremaEmptyStateAction(
                                    label = stringResource(R.string.accounts_add_button),
                                    onClick = onAddAccount,
                                    iconRes = R.drawable.ic_add,
                                ),
                                size = ChremaEmptyStateSize.Compact,
                                colors = ChremaEmptyStateDefaults.secondaryColors(),
                                badgePolygons = ChremaEmptyStateDefaults.SecondaryPolygons,
                                primaryActionStyle = ChremaEmptyStateActionStyle.Tonal,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = spacing.sectionGap,
                                    ),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = uiState.accountEntries,
                            key = { _, entry -> entry.stableKey },
                            contentType = { _, _ -> "account_entry" },
                        ) { index, entry ->
                            HomeAccountEntryRow(
                                entry = entry,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = uiState.accountEntries.size,
                                ),
                                isBalanceVisible = uiState.isBalanceVisible,
                                locale = locale,
                                onGroupClick = onNavigateToAccounts,
                                onAccountClick = onAccountClick,
                                modifier = Modifier
                                    .animateItem()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = if (index == uiState.accountEntries.lastIndex) {
                                            spacing.sectionGap
                                        } else {
                                            ListItemDefaults.SegmentedGap
                                        },
                                    ),
                            )
                        }
                    }

                    if (uiState.assetEntries.isNotEmpty()) {
                        item(key = "home_assets_header", contentType = "section_header") {
                            HomeSectionHeader(
                                title = assetsTitle,
                                actionLabel = seeAllLabel,
                                actionContentDescription = "$seeAllLabel $assetsTitle",
                                onActionClick = onNavigateToAssets,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.sectionHeaderActionEnd,
                                        top = spacing.xs,
                                        bottom = spacing.sectionHeaderGap,
                                    ),
                            )
                        }

                        itemsIndexed(
                            items = uiState.assetEntries,
                            key = { _, asset -> "home_asset_${asset.id}" },
                            contentType = { _, _ -> "asset_entry" },
                        ) { index, asset ->
                            HomeAssetEntryRow(
                                entry = asset,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = uiState.assetEntries.size,
                                ),
                                isBalanceVisible = uiState.isBalanceVisible,
                                locale = locale,
                                onClick = { onAssetClick(asset.id) },
                                modifier = Modifier
                                    .animateItem()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = if (index == uiState.assetEntries.lastIndex) {
                                            spacing.sectionGap
                                        } else {
                                            ListItemDefaults.SegmentedGap
                                        },
                                    ),
                            )
                        }
                    }

                    if (uiState.liabilityEntries.isNotEmpty()) {
                        item(key = "home_liabilities_header", contentType = "section_header") {
                            HomeSectionHeader(
                                title = liabilitiesTitle,
                                actionLabel = seeAllLabel,
                                actionContentDescription = "$seeAllLabel $liabilitiesTitle",
                                onActionClick = onNavigateToLiabilities,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.sectionHeaderActionEnd,
                                        top = spacing.xs,
                                        bottom = spacing.sectionHeaderGap,
                                    ),
                            )
                        }

                        itemsIndexed(
                            items = uiState.liabilityEntries,
                            key = { _, liability -> "home_liability_${liability.id}" },
                            contentType = { _, _ -> "liability_entry" },
                        ) { index, liability ->
                            HomeLiabilityEntryRow(
                                entry = liability,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = uiState.liabilityEntries.size,
                                ),
                                isBalanceVisible = uiState.isBalanceVisible,
                                locale = locale,
                                onClick = { onLiabilityClick(liability.id) },
                                modifier = Modifier
                                    .animateItem()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = if (index == uiState.liabilityEntries.lastIndex) {
                                            spacing.sectionGap
                                        } else {
                                            ListItemDefaults.SegmentedGap
                                        },
                                    ),
                            )
                        }
                    }

                    if (uiState.debtEntries.isNotEmpty()) {
                        item(key = "home_debts_header", contentType = "section_header") {
                            HomeSectionHeader(
                                title = debtsTitle,
                                actionLabel = seeAllLabel,
                                actionContentDescription = "$seeAllLabel $debtsTitle",
                                onActionClick = onNavigateToDebtsReceivables,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.sectionHeaderActionEnd,
                                        top = spacing.xs,
                                        bottom = spacing.sectionHeaderGap,
                                    ),
                            )
                        }

                        itemsIndexed(
                            items = uiState.debtEntries,
                            key = { _, debt -> "home_debt_${debt.id}" },
                            contentType = { _, _ -> "debt_entry" },
                        ) { index, debt ->
                            HomeDebtEntryRow(
                                entry = debt,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = uiState.debtEntries.size,
                                ),
                                isBalanceVisible = uiState.isBalanceVisible,
                                locale = locale,
                                onClick = { onDebtClick(debt.id) },
                                modifier = Modifier
                                    .animateItem()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = if (index == uiState.debtEntries.lastIndex) {
                                            spacing.sectionGap
                                        } else {
                                            ListItemDefaults.SegmentedGap
                                        },
                                    ),
                            )
                        }
                    }

                    if (uiState.recurringEntries.isNotEmpty()) {
                        item(key = "home_recurring_header", contentType = "section_header") {
                            HomeSectionHeader(
                                title = upcomingBillsTitle,
                                actionLabel = seeAllLabel,
                                actionContentDescription = "$seeAllLabel $upcomingBillsTitle",
                                onActionClick = onNavigateToRecurringBills,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.sectionHeaderActionEnd,
                                        top = spacing.xs,
                                        bottom = spacing.sectionHeaderGap,
                                    ),
                            )
                        }

                        itemsIndexed(
                            items = uiState.recurringEntries,
                            key = { _, entry -> "home_recurring_${entry.id}" },
                            contentType = { _, _ -> "recurring_entry" },
                        ) { index, entry ->
                            HomeRecurringEntryRow(
                                entry = entry,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = uiState.recurringEntries.size,
                                ),
                                isBalanceVisible = uiState.isBalanceVisible,
                                locale = locale,
                                onClick = { onRecurringClick(entry.id) },
                                modifier = Modifier
                                    .animateItem()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = if (index == uiState.recurringEntries.lastIndex) {
                                            spacing.sectionGap
                                        } else {
                                            ListItemDefaults.SegmentedGap
                                        },
                                    ),
                            )
                        }
                    }

                    item(key = "home_today_transactions_header", contentType = "section_header") {
                        HomeSectionHeader(
                            title = todayTxTitle,
                            actionLabel = if (uiState.totalTransactionCount > 0) seeAllLabel else null,
                            actionContentDescription = "$seeAllLabel $todayTxTitle",
                            onActionClick = onNavigateToTransactions,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = spacing.screenHorizontal,
                                    end = spacing.sectionHeaderActionEnd,
                                    top = spacing.xs,
                                    bottom = spacing.sectionHeaderGap,
                                ),
                        )
                    }

                    if (uiState.todayTransactions.isEmpty()) {
                        item(key = "home_today_transactions_empty", contentType = "empty_state") {
                            ChremaEmptyState(
                                iconRes = R.drawable.ic_transactions_outlined,
                                title = stringResource(R.string.home_today_transactions_empty_title),
                                description = stringResource(R.string.home_today_transactions_empty_subtitle),
                                primaryAction = if (uiState.hasAccounts) {
                                    ChremaEmptyStateAction(
                                        label = stringResource(R.string.transactions_add_button),
                                        onClick = onAddTransaction,
                                        iconRes = R.drawable.ic_add,
                                    )
                                } else {
                                    null
                                },
                                size = ChremaEmptyStateSize.Compact,
                                colors = ChremaEmptyStateDefaults.colors(),
                                badgePolygons = ChremaEmptyStateDefaults.PrimaryPolygons,
                                primaryActionStyle = ChremaEmptyStateActionStyle.Tonal,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.screenHorizontalPadding),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = uiState.todayTransactions,
                            key = { _, tx -> "home_today_tx_${tx.id}" },
                            contentType = { _, _ -> "transaction_row" },
                        ) { index, transaction ->
                            ChremaTransactionRow(
                                transaction = transaction,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = uiState.todayTransactions.size,
                                ),
                                locale = locale,
                                subtitleMode = TransactionRowSubtitleMode.ACCOUNT,
                                isAmountVisible = uiState.isBalanceVisible,
                                onClick = { onTransactionClick(transaction.id) },
                                modifier = Modifier
                                    .animateItem()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = if (index == uiState.todayTransactions.lastIndex) {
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

        SmallExtendedFloatingActionButton(
            onClick = onAddTransaction,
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
                    visible = !uiState.isLoading && uiState.hasAccounts,
                    alignment = Alignment.BottomEnd,
                ),
        )
    }
}
