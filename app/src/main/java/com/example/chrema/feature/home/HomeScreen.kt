package com.example.chrema.feature.home

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.TransactionAccountRef
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.feature.transactions.TransactionRowItem
import com.example.chrema.navigation.HomeNavKey
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

fun EntryProviderScope<NavKey>.homeEntry(
    onNavigateToAccounts: () -> Unit,
    onAccountClick: (Long) -> Unit,
    onAddAccount: () -> Unit,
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
            onNavigateToTransactions = onNavigateToTransactions,
            onTransactionClick = onTransactionClick,
            onAddTransaction = onAddTransaction,
        )
    }
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onToggleBalanceVisibility: () -> Unit,
    onSelectNetWorthRange: (NetWorthRange) -> Unit,
    onSelectCashFlowFilter: (PeriodDateFilter) -> Unit,
    onNavigateToAccounts: () -> Unit,
    onAccountClick: (Long) -> Unit,
    onAddAccount: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onAddTransaction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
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

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                bottom = if (uiState.hasAccounts) {
                    spacing.fabScrollBottom
                } else {
                    spacing.sheetBottom
                },
            ),
        ) {
            stickyHeader(key = "home_header") {
                HomeStickyHeader(
                    userName = uiState.userName,
                    isBalanceVisible = uiState.isBalanceVisible,
                    isScrolled = isScrolled,
                    showBalanceToggle = uiState.hasAccounts,
                    onToggleBalanceVisibility = onToggleBalanceVisibility,
                )
            }

            if (!uiState.isLoading) {
                item(key = "net_worth_chart") {
                    NetWorthChartSection(
                        points = uiState.netWorthHistory,
                        selectedRange = uiState.selectedNetWorthRange,
                        onSelectRange = onSelectNetWorthRange,
                        isBalanceVisible = uiState.isBalanceVisible,
                        locale = locale,
                    )
                }

                item(key = "expense_income") {
                    ExpenseIncomeSection(
                        summary = uiState.expenseIncomeSummary,
                        onSelectFilter = onSelectCashFlowFilter,
                        isBalanceVisible = uiState.isBalanceVisible,
                        locale = locale,
                    )
                }

                item(key = "home_accounts_header") {
                    HomeSectionHeader(
                        title = stringResource(R.string.home_accounts_title),
                        actionLabel = if (uiState.accountEntries.isNotEmpty()) {
                            stringResource(R.string.home_see_all)
                        } else {
                            null
                        },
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
                    item(key = "home_accounts_empty") {
                        HomeSectionEmptyCard(
                            iconRes = R.drawable.ic_accounts_outlined,
                            title = stringResource(R.string.home_accounts_empty_title),
                            subtitle = stringResource(R.string.home_accounts_empty_subtitle),
                            actionLabel = stringResource(R.string.accounts_add_button),
                            onActionClick = onAddAccount,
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
                            modifier = Modifier.padding(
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

                item(key = "home_today_transactions_header") {
                    HomeSectionHeader(
                        title = stringResource(R.string.home_today_transactions_title),
                        actionLabel = if (uiState.totalTransactionCount > 0) {
                            stringResource(R.string.home_see_all)
                        } else {
                            null
                        },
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
                    item(key = "home_today_transactions_empty") {
                        HomeSectionEmptyCard(
                            iconRes = R.drawable.ic_transactions_outlined,
                            title = stringResource(R.string.home_today_transactions_empty_title),
                            subtitle = stringResource(R.string.home_today_transactions_empty_subtitle),
                            actionLabel = if (uiState.hasAccounts) {
                                stringResource(R.string.transactions_add_button)
                            } else {
                                null
                            },
                            onActionClick = onAddTransaction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.screenHorizontalPadding),
                        )
                    }
                } else {
                    itemsIndexed(
                        items = uiState.todayTransactions,
                        key = { _, tx -> "home_today_tx_${tx.id}" },
                    ) { index, transaction ->
                        TransactionRowItem(
                            transaction = transaction,
                            shapes = ListItemDefaults.segmentedShapes(
                                index = index,
                                count = uiState.todayTransactions.size,
                            ),
                            locale = locale,
                            showDateInSubtitle = false,
                            isAmountVisible = uiState.isBalanceVisible,
                            onClick = { onTransactionClick(transaction.id) },
                            modifier = Modifier.padding(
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
                    visible = !uiState.isLoading && uiState.hasAccounts,
                    alignment = Alignment.BottomEnd,
                ),
        )
    }
}

@Composable
private fun HomeStickyHeader(
    userName: String,
    isBalanceVisible: Boolean,
    isScrolled: Boolean,
    showBalanceToggle: Boolean,
    onToggleBalanceVisibility: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChremaTopAppBar(
        title = userName,
        isScrolled = isScrolled,
        modifier = modifier,
        actions = {
            if (showBalanceToggle) {
                FilledTonalIconButton(
                    onClick = onToggleBalanceVisibility,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.padding(end = ChremaThemeDefaults.spacing.topBarActionEnd),
                ) {
                    Icon(
                        painter = painterResource(
                            if (isBalanceVisible) {
                                R.drawable.ic_visibility
                            } else {
                                R.drawable.ic_visibility_off
                            },
                        ),
                        contentDescription = stringResource(
                            if (isBalanceVisible) {
                                R.string.home_hide_balance
                            } else {
                                R.string.home_show_balance
                            },
                        ),
                    )
                }
            }
        },
    )
}

@Composable
private fun HomeSectionHeader(
    title: String,
    actionLabel: String?,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (actionLabel != null) {
            val spacing = ChremaThemeDefaults.spacing
            TextButton(
                onClick = onActionClick,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(
                    horizontal = spacing.compactButtonHorizontal,
                    vertical = spacing.xs,
                ),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                )
            }
        }
    }
}

@Composable
private fun HomeAccountEntryRow(
    entry: HomeAccountEntry,
    shapes: ListItemShapes,
    isBalanceVisible: Boolean,
    locale: Locale,
    onGroupClick: () -> Unit,
    onAccountClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isGroup = entry is HomeAccountEntry.Group
    val title = when (entry) {
        is HomeAccountEntry.Group -> entry.group.name
        is HomeAccountEntry.Ungrouped -> entry.account.name
    }
    val supportingLabel = when (entry) {
        is HomeAccountEntry.Group -> pluralStringResource(
            R.plurals.manage_groups_account_count,
            entry.accountCount,
            entry.accountCount,
        )

        is HomeAccountEntry.Ungrouped -> entry.account.description.takeIf { it.isNotBlank() }
    }
    val balance = when (entry) {
        is HomeAccountEntry.Group -> entry.totalBalance
        is HomeAccountEntry.Ungrouped -> entry.account.balance
    }
    val onClick = when (entry) {
        is HomeAccountEntry.Group -> onGroupClick
        is HomeAccountEntry.Ungrouped -> {
            { onAccountClick(entry.account.id) }
        }
    }
    val badgeContainerColor = if (isGroup) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val badgeContentColor = if (isGroup) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val iconRes = if (isGroup) {
        R.drawable.ic_folder
    } else {
        R.drawable.ic_accounts_outlined
    }

    val formattedBalance = remember(balance, locale) {
        formatCurrency(amount = balance, locale = locale)
    }
    val hiddenText = stringResource(R.string.home_balance_hidden)
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = ChremaThemeDefaults.spacing.listItemContentPadding,
        leadingContent = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = badgeContainerColor,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = badgeContentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        supportingContent = supportingLabel?.let { label ->
            {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingContent = {
            AnimatedContent(
                targetState = isBalanceVisible,
                transitionSpec = {
                    fadeIn(animationSpec = fadeSpec) togetherWith
                        fadeOut(animationSpec = fadeSpec)
                },
                label = "homeAccountBalanceVisibility",
            ) { visible ->
                Text(
                    text = if (visible) formattedBalance else hiddenText,
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (visible) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
        },
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeSectionEmptyCard(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    actionLabel: String?,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.heroCardContentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.compactGap),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(spacing.xs))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null) {
                Spacer(modifier = Modifier.height(spacing.compactGap))
                FilledTonalButton(
                    onClick = onActionClick,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(spacing.compactGap))
                    Text(text = actionLabel)
                }
            }
        }
    }
}

private fun previewHomeUiState(isBalanceVisible: Boolean = true): HomeUiState {
    val today = DEFAULT_PREVIEW_END_DATE
    val zoneId = ZoneId.systemDefault()
    val checking = Account(1L, 1L, "Main Checking", "Daily spending", BigDecimal("5250.50"))
    val savings = Account(2L, 1L, "Emergency Savings", "High yield", BigDecimal("18400.00"))
    val wallet = Account(3L, null, "Cash Wallet", "Pocket cash", BigDecimal("320.00"))
    val checkingRef = TransactionAccountRef(checking.id, checking.name)
    val savingsRef = TransactionAccountRef(savings.id, savings.name)
    val todayMillis = today.atTime(9, 30).atZone(zoneId).toInstant().toEpochMilli()
    val todayTxs = listOf(
        TransactionRecord(
            id = 1L,
            type = TransactionType.EXPENSE,
            amount = BigDecimal("14.50"),
            title = "Blue Bottle Coffee",
            note = "Morning latte",
            category = TransactionCategory(1L, "Food & Dining", TransactionType.EXPENSE),
            account = checkingRef,
            destinationAccount = null,
            occurredAt = todayMillis,
            createdAt = todayMillis,
        ),
        TransactionRecord(
            id = 2L,
            type = TransactionType.TRANSFER,
            amount = BigDecimal("500.00"),
            title = "",
            note = "",
            category = null,
            account = checkingRef,
            destinationAccount = savingsRef,
            occurredAt = todayMillis,
            createdAt = todayMillis,
        ),
    )

    return HomeUiState(
        isLoading = false,
        isBalanceVisible = isBalanceVisible,
        selectedNetWorthRange = NetWorthRange.ONE_MONTH,
        netWorthHistory = sampleDailyNetWorthHistory(endDate = today),
        expenseIncomeSummary = sampleExpenseIncomeSummary(
            filter = PeriodDateFilter.Month(YearMonth.from(today)),
            referenceDate = today,
        ),
        accountEntries = listOf(
            HomeAccountEntry.Group(
                group = AccountGroup(1L, "Banking"),
                accountCount = 2,
                totalBalance = checking.balance.add(savings.balance),
            ),
            HomeAccountEntry.Ungrouped(wallet),
        ),
        totalAccountCount = 3,
        todayTransactions = todayTxs,
        totalTransactionCount = 2,
    )
}

@Preview(name = "Light - Populated", showBackground = true, heightDp = 1360)
@Preview(
    name = "Dark - Populated",
    showBackground = true,
    heightDp = 1360,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HomeScreenPreview() {
    ChremaTheme {
        Surface {
            HomeScreen(
                uiState = previewHomeUiState(isBalanceVisible = true),
                onToggleBalanceVisibility = {},
                onSelectNetWorthRange = {},
                onSelectCashFlowFilter = {},
                onNavigateToAccounts = {},
                onAccountClick = {},
                onAddAccount = {},
                onNavigateToTransactions = {},
                onTransactionClick = {},
                onAddTransaction = {},
            )
        }
    }
}

@Preview(name = "Light - Hidden", showBackground = true, heightDp = 1360)
@Composable
private fun HomeScreenHiddenPreview() {
    ChremaTheme {
        Surface {
            HomeScreen(
                uiState = previewHomeUiState(isBalanceVisible = false),
                onToggleBalanceVisibility = {},
                onSelectNetWorthRange = {},
                onSelectCashFlowFilter = {},
                onNavigateToAccounts = {},
                onAccountClick = {},
                onAddAccount = {},
                onNavigateToTransactions = {},
                onTransactionClick = {},
                onAddTransaction = {},
            )
        }
    }
}

@Preview(name = "Light - Empty", showBackground = true, heightDp = 1100)
@Composable
private fun HomeScreenEmptyPreview() {
    ChremaTheme {
        Surface {
            HomeScreen(
                uiState = HomeUiState(isLoading = false),
                onToggleBalanceVisibility = {},
                onSelectNetWorthRange = {},
                onSelectCashFlowFilter = {},
                onNavigateToAccounts = {},
                onAccountClick = {},
                onAddAccount = {},
                onNavigateToTransactions = {},
                onTransactionClick = {},
                onAddTransaction = {},
            )
        }
    }
}
