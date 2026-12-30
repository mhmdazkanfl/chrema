package com.example.chrema.ui

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBarDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.chrema.R
import com.example.chrema.feature.accounts.accountDetailEntry
import com.example.chrema.feature.accounts.accountsEntry
import com.example.chrema.feature.accounts.addAccountEntry
import com.example.chrema.feature.accounts.editAccountEntry
import com.example.chrema.feature.accounts.manageAccountGroupsEntry
import com.example.chrema.feature.assets.addAssetEntry
import com.example.chrema.feature.assets.assetDetailEntry
import com.example.chrema.feature.assets.assetsEntry
import com.example.chrema.feature.assets.editAssetEntry
import com.example.chrema.feature.budgets.addBudgetEntry
import com.example.chrema.feature.budgets.budgetDetailEntry
import com.example.chrema.feature.budgets.budgetsEntry
import com.example.chrema.feature.budgets.editBudgetEntry
import com.example.chrema.feature.debts.addDebtEntry
import com.example.chrema.feature.debts.debtDetailEntry
import com.example.chrema.feature.debts.debtsReceivablesEntry
import com.example.chrema.feature.debts.editDebtEntry
import com.example.chrema.feature.home.homeEntry
import com.example.chrema.feature.liabilities.addLiabilityEntry
import com.example.chrema.feature.liabilities.editLiabilityEntry
import com.example.chrema.feature.liabilities.liabilitiesEntry
import com.example.chrema.feature.liabilities.liabilityDetailEntry
import com.example.chrema.feature.recurring.addRecurringEntry
import com.example.chrema.feature.recurring.editRecurringEntry
import com.example.chrema.feature.recurring.recurringBillsEntry
import com.example.chrema.feature.recurring.recurringDetailEntry
import com.example.chrema.feature.transactions.addTransactionEntry
import com.example.chrema.feature.transactions.editTransactionEntry
import com.example.chrema.feature.transactions.manageCategoriesEntry
import com.example.chrema.feature.transactions.transactionDetailEntry
import com.example.chrema.feature.transactions.transactionsEntry
import com.example.chrema.navigation.AccountDetailNavKey
import com.example.chrema.navigation.AccountsNavKey
import com.example.chrema.navigation.AddAccountNavKey
import com.example.chrema.navigation.AddAssetNavKey
import com.example.chrema.navigation.AddBudgetNavKey
import com.example.chrema.navigation.AddDebtNavKey
import com.example.chrema.navigation.AddLiabilityNavKey
import com.example.chrema.navigation.AddRecurringNavKey
import com.example.chrema.navigation.AddTransactionNavKey
import com.example.chrema.navigation.AssetDetailNavKey
import com.example.chrema.navigation.AssetsNavKey
import com.example.chrema.navigation.BudgetDetailNavKey
import com.example.chrema.navigation.DebtDetailNavKey
import com.example.chrema.navigation.DebtsReceivablesNavKey
import com.example.chrema.navigation.EditAccountNavKey
import com.example.chrema.navigation.EditAssetNavKey
import com.example.chrema.navigation.EditBudgetNavKey
import com.example.chrema.navigation.EditDebtNavKey
import com.example.chrema.navigation.EditLiabilityNavKey
import com.example.chrema.navigation.EditRecurringNavKey
import com.example.chrema.navigation.EditTransactionNavKey
import com.example.chrema.navigation.HomeNavKey
import com.example.chrema.navigation.InvestmentsNavKey
import com.example.chrema.navigation.LiabilitiesNavKey
import com.example.chrema.navigation.LiabilityDetailNavKey
import com.example.chrema.navigation.ManageAccountGroupsNavKey
import com.example.chrema.navigation.ManageCategoriesNavKey
import com.example.chrema.navigation.Navigator
import com.example.chrema.navigation.RecurringBillsNavKey
import com.example.chrema.navigation.RecurringDetailNavKey
import com.example.chrema.navigation.ReportsAnalyticsNavKey
import com.example.chrema.navigation.SettingsNavKey
import com.example.chrema.navigation.TOP_LEVEL_NAV_KEYS
import com.example.chrema.navigation.TransactionDetailNavKey
import com.example.chrema.navigation.TransactionsNavKey
import com.example.chrema.navigation.rememberNavigationState
import com.example.chrema.ui.components.placeholderEntry
import com.example.chrema.ui.theme.ChremaTheme

private const val MENU_SCRIM_ALPHA = 0.32f

@Composable
fun ChremaApp(modifier: Modifier = Modifier) {
    val navigationState = rememberNavigationState(
        startRoute = HomeNavKey,
        topLevelRoutes = TOP_LEVEL_NAV_KEYS,
    )
    val navigator = remember(navigationState) { Navigator(navigationState) }

    val currentRoute = navigationState.backStacks[navigationState.topLevelRoute]?.lastOrNull()
        ?: navigationState.topLevelRoute
    val showNavigationBar = currentRoute in TOP_LEVEL_NAV_KEYS

    var isMenuExpanded by rememberSaveable { mutableStateOf(false) }
    val menuState = rememberChremaNavMenuState(initialExpanded = isMenuExpanded)
    val isMenuScrimVisible by remember(menuState) {
        derivedStateOf { menuState.isVisible }
    }

    LaunchedEffect(showNavigationBar) {
        if (!showNavigationBar) {
            isMenuExpanded = false
            menuState.snapTo(expanded = false)
        }
    }

    val entryProvider = remember(navigator) {
        entryProvider {
            homeEntry(
                onNavigateToAccounts = {
                    isMenuExpanded = false
                    navigator.navigate(AccountsNavKey)
                },
                onAccountClick = { accountId ->
                    isMenuExpanded = false
                    navigator.navigate(AccountDetailNavKey(accountId))
                },
                onAddAccount = {
                    isMenuExpanded = false
                    navigator.navigate(AddAccountNavKey)
                },
                onNavigateToAssets = {
                    isMenuExpanded = false
                    navigator.navigate(AssetsNavKey)
                },
                onAssetClick = { assetId ->
                    isMenuExpanded = false
                    navigator.navigate(AssetDetailNavKey(assetId))
                },
                onNavigateToLiabilities = {
                    isMenuExpanded = false
                    navigator.navigate(LiabilitiesNavKey)
                },
                onLiabilityClick = { liabilityId ->
                    isMenuExpanded = false
                    navigator.navigate(LiabilityDetailNavKey(liabilityId))
                },
                onNavigateToDebtsReceivables = {
                    isMenuExpanded = false
                    navigator.navigate(DebtsReceivablesNavKey)
                },
                onDebtClick = { debtId ->
                    isMenuExpanded = false
                    navigator.navigate(DebtDetailNavKey(debtId))
                },
                onNavigateToRecurringBills = {
                    isMenuExpanded = false
                    navigator.navigate(RecurringBillsNavKey)
                },
                onRecurringClick = { recurringId ->
                    isMenuExpanded = false
                    navigator.navigate(RecurringDetailNavKey(recurringId))
                },
                onNavigateToTransactions = {
                    isMenuExpanded = false
                    navigator.navigate(TransactionsNavKey)
                },
                onTransactionClick = { transactionId ->
                    isMenuExpanded = false
                    navigator.navigate(TransactionDetailNavKey(transactionId))
                },
                onAddTransaction = {
                    isMenuExpanded = false
                    navigator.navigate(AddTransactionNavKey())
                },
            )
            transactionsEntry(
                onAddTransaction = {
                    isMenuExpanded = false
                    navigator.navigate(AddTransactionNavKey())
                },
                onTransactionClick = { transactionId ->
                    isMenuExpanded = false
                    navigator.navigate(TransactionDetailNavKey(transactionId))
                },
                onAddAccount = {
                    isMenuExpanded = false
                    navigator.navigate(AddAccountNavKey)
                },
                onManageCategories = {
                    isMenuExpanded = false
                    navigator.navigate(ManageCategoriesNavKey)
                },
            )
            manageCategoriesEntry(onNavigateBack = navigator::goBack)
            addTransactionEntry(
                onNavigateBack = navigator::goBack,
                onAddAccount = { navigator.navigate(AddAccountNavKey) },
            )
            editTransactionEntry(
                onNavigateBack = navigator::goBack,
                onAddAccount = { navigator.navigate(AddAccountNavKey) },
            )
            transactionDetailEntry(
                onNavigateBack = navigator::goBack,
                onEditTransaction = { transactionId ->
                    navigator.navigate(EditTransactionNavKey(transactionId))
                },
                onDuplicateTransaction = { transactionId ->
                    navigator.navigate(
                        AddTransactionNavKey(duplicateFromTransactionId = transactionId),
                    )
                },
                onMakeRecurring = { transactionId ->
                    navigator.navigate(
                        AddRecurringNavKey(fromTransactionId = transactionId),
                    )
                },
                onAccountClick = { accountId ->
                    navigator.navigate(AccountDetailNavKey(accountId))
                },
            )
            accountsEntry(
                onAddAccount = {
                    isMenuExpanded = false
                    navigator.navigate(AddAccountNavKey)
                },
                onAccountClick = { accountId ->
                    isMenuExpanded = false
                    navigator.navigate(AccountDetailNavKey(accountId))
                },
                onManageGroups = {
                    isMenuExpanded = false
                    navigator.navigate(ManageAccountGroupsNavKey)
                },
            )
            accountDetailEntry(
                onNavigateBack = navigator::goBack,
                onEditAccount = { accountId ->
                    navigator.navigate(EditAccountNavKey(accountId))
                },
                onAddTransactionForAccount = { accountId ->
                    navigator.navigate(AddTransactionNavKey(initialAccountId = accountId))
                },
                onTransactionClick = { transactionId ->
                    navigator.navigate(TransactionDetailNavKey(transactionId))
                },
            )
            addAccountEntry(onNavigateBack = navigator::goBack)
            editAccountEntry(onNavigateBack = navigator::goBack)
            manageAccountGroupsEntry(onNavigateBack = navigator::goBack)
            budgetsEntry(
                onAddBudget = { categoryId, amountText ->
                    isMenuExpanded = false
                    navigator.navigate(
                        AddBudgetNavKey(
                            initialCategoryId = categoryId,
                            initialAmountText = amountText,
                        ),
                    )
                },
                onBudgetClick = { budgetId, yearMonthIso ->
                    isMenuExpanded = false
                    navigator.navigate(
                        BudgetDetailNavKey(
                            budgetId = budgetId,
                            yearMonthIso = yearMonthIso,
                        ),
                    )
                },
            )
            budgetDetailEntry(
                onNavigateBack = navigator::goBack,
                onEditBudget = { budgetId ->
                    navigator.navigate(EditBudgetNavKey(budgetId))
                },
                onAddExpenseForCategory = { categoryId ->
                    navigator.navigate(AddTransactionNavKey(initialCategoryId = categoryId))
                },
                onTransactionClick = { transactionId ->
                    navigator.navigate(TransactionDetailNavKey(transactionId))
                },
            )
            addBudgetEntry(onNavigateBack = navigator::goBack)
            editBudgetEntry(onNavigateBack = navigator::goBack)
            assetsEntry(
                onAddAsset = {
                    isMenuExpanded = false
                    navigator.navigate(AddAssetNavKey)
                },
                onAssetClick = { assetId ->
                    isMenuExpanded = false
                    navigator.navigate(AssetDetailNavKey(assetId))
                },
            )
            assetDetailEntry(
                onNavigateBack = navigator::goBack,
                onEditAsset = { assetId ->
                    navigator.navigate(EditAssetNavKey(assetId))
                },
            )
            addAssetEntry(onNavigateBack = navigator::goBack)
            editAssetEntry(onNavigateBack = navigator::goBack)
            liabilitiesEntry(
                onAddLiability = {
                    isMenuExpanded = false
                    navigator.navigate(AddLiabilityNavKey)
                },
                onLiabilityClick = { liabilityId ->
                    isMenuExpanded = false
                    navigator.navigate(LiabilityDetailNavKey(liabilityId))
                },
            )
            liabilityDetailEntry(
                onNavigateBack = navigator::goBack,
                onEditLiability = { liabilityId ->
                    navigator.navigate(EditLiabilityNavKey(liabilityId))
                },
            )
            addLiabilityEntry(onNavigateBack = navigator::goBack)
            editLiabilityEntry(onNavigateBack = navigator::goBack)
            debtsReceivablesEntry(
                onAddDebt = {
                    isMenuExpanded = false
                    navigator.navigate(AddDebtNavKey())
                },
                onDebtClick = { debtId ->
                    isMenuExpanded = false
                    navigator.navigate(DebtDetailNavKey(debtId))
                },
            )
            debtDetailEntry(
                onNavigateBack = navigator::goBack,
                onEditDebt = { debtId ->
                    navigator.navigate(EditDebtNavKey(debtId))
                },
                onAddAnotherForPerson = { counterpartyName ->
                    navigator.navigate(
                        AddDebtNavKey(initialCounterparty = counterpartyName),
                    )
                },
            )
            addDebtEntry(onNavigateBack = navigator::goBack)
            editDebtEntry(onNavigateBack = navigator::goBack)
            placeholderEntry<InvestmentsNavKey>(
                titleRes = R.string.nav_investments,
                iconRes = R.drawable.ic_investments,
            )
            recurringBillsEntry(
                onAddRecurring = {
                    isMenuExpanded = false
                    navigator.navigate(AddRecurringNavKey())
                },
                onRecurringClick = { recurringId ->
                    isMenuExpanded = false
                    navigator.navigate(RecurringDetailNavKey(recurringId))
                },
            )
            recurringDetailEntry(
                onNavigateBack = navigator::goBack,
                onEditRecurring = { recurringId ->
                    navigator.navigate(EditRecurringNavKey(recurringId))
                },
                onOpenTransaction = { transactionId ->
                    navigator.navigate(TransactionDetailNavKey(transactionId))
                },
            )
            addRecurringEntry(onNavigateBack = navigator::goBack)
            editRecurringEntry(onNavigateBack = navigator::goBack)
            placeholderEntry<ReportsAnalyticsNavKey>(
                titleRes = R.string.nav_reports_analytics,
                iconRes = R.drawable.ic_reports_analytics_outlined,
            )
            placeholderEntry<SettingsNavKey>(
                titleRes = R.string.nav_settings,
                iconRes = R.drawable.ic_settings_outlined,
            )
        }
    }

    val menuBackEventState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = menuBackEventState,
        isBackEnabled = isMenuExpanded && showNavigationBar,
    ) {
        isMenuExpanded = false
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                if (showNavigationBar) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(ShortNavigationBarDefaults.windowInsets)
                            .height(DEFAULT_COLLAPSED_NAV_BAR_HEIGHT),
                    )
                }
            },
        ) { innerPadding ->
            NavDisplay(
                entries = navigationState.toDecoratedEntries(entryProvider),
                onBack = navigator::goBack,
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding)
                    .padding(innerPadding),
            )
        }

        if (showNavigationBar && isMenuScrimVisible) {
            val scrimColor = MaterialTheme.colorScheme.scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val alpha = menuState.progress.coerceIn(0f, 1f) * MENU_SCRIM_ALPHA
                        if (alpha > 0f) {
                            drawRect(color = scrimColor.copy(alpha = alpha))
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = stringResource(R.string.nav_menu_close),
                        onClick = { isMenuExpanded = false },
                    ),
            )
        }

        if (showNavigationBar) {
            ChremaNavigationBar(
                selectedDestination = navigationState.topLevelRoute,
                isMenuExpanded = isMenuExpanded,
                onSelectTopLevelDestination = { destination ->
                    isMenuExpanded = false
                    navigator.navigate(destination.navKey)
                },
                onSelectMenuDestination = { destination ->
                    isMenuExpanded = false
                    navigator.navigate(destination.navKey)
                },
                onToggleMenu = { isMenuExpanded = !isMenuExpanded },
                onSetMenuExpanded = { expanded -> isMenuExpanded = expanded },
                menuState = menuState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Preview(name = "Light", showSystemUi = true)
@Preview(
    name = "Dark",
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ChremaAppPreview() {
    ChremaTheme {
        ChremaApp()
    }
}
