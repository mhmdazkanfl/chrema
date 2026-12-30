package com.example.chrema.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import kotlinx.serialization.Serializable

@Serializable
data object HomeNavKey : NavKey

@Serializable
data object TransactionsNavKey : NavKey

@Serializable
data class AddTransactionNavKey(
    val initialAccountId: Long? = null,
    val duplicateFromTransactionId: Long? = null,
    val initialCategoryId: Long? = null,
) : NavKey

@Serializable
data class EditTransactionNavKey(val transactionId: Long) : NavKey

@Serializable
data class TransactionDetailNavKey(val transactionId: Long) : NavKey

@Serializable
data object ManageCategoriesNavKey : NavKey

@Serializable
data object AccountsNavKey : NavKey

@Serializable
data object AddAccountNavKey : NavKey

@Serializable
data class AccountDetailNavKey(val accountId: Long) : NavKey

@Serializable
data class EditAccountNavKey(val accountId: Long) : NavKey

@Serializable
data object ManageAccountGroupsNavKey : NavKey

@Serializable
data object BudgetsNavKey : NavKey

@Serializable
data class AddBudgetNavKey(
    val initialCategoryId: Long? = null,
    val initialAmountText: String? = null,
) : NavKey

@Serializable
data class EditBudgetNavKey(val budgetId: Long) : NavKey

@Serializable
data class BudgetDetailNavKey(
    val budgetId: Long,
    val yearMonthIso: String? = null,
) : NavKey

@Serializable
data object AssetsNavKey : NavKey

@Serializable
data object AddAssetNavKey : NavKey

@Serializable
data class EditAssetNavKey(val assetId: Long) : NavKey

@Serializable
data class AssetDetailNavKey(val assetId: Long) : NavKey

@Serializable
data object LiabilitiesNavKey : NavKey

@Serializable
data object AddLiabilityNavKey : NavKey

@Serializable
data class EditLiabilityNavKey(val liabilityId: Long) : NavKey

@Serializable
data class LiabilityDetailNavKey(val liabilityId: Long) : NavKey

@Serializable
data object DebtsReceivablesNavKey : NavKey

@Serializable
data class AddDebtNavKey(
    val initialDirection: String? = null,
    val initialCounterparty: String? = null,
) : NavKey

@Serializable
data class EditDebtNavKey(val debtId: Long) : NavKey

@Serializable
data class DebtDetailNavKey(val debtId: Long) : NavKey

@Serializable
data object InvestmentsNavKey : NavKey

@Serializable
data object RecurringBillsNavKey : NavKey

@Serializable
data class RecurringDetailNavKey(val recurringId: Long) : NavKey

@Serializable
data class AddRecurringNavKey(
    val initialKind: String? = null,
    val fromTransactionId: Long? = null,
) : NavKey

@Serializable
data class EditRecurringNavKey(val recurringId: Long) : NavKey

@Serializable
data object ReportsAnalyticsNavKey : NavKey

@Serializable
data object SettingsNavKey : NavKey

enum class TopLevelDestination(
    val navKey: NavKey,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val selectedIconRes: Int,
    @param:DrawableRes val unselectedIconRes: Int,
) {
    HOME(
        navKey = HomeNavKey,
        labelRes = R.string.nav_home,
        selectedIconRes = R.drawable.ic_home_filled,
        unselectedIconRes = R.drawable.ic_home_outlined,
    ),
    TRANSACTIONS(
        navKey = TransactionsNavKey,
        labelRes = R.string.nav_transactions,
        selectedIconRes = R.drawable.ic_transactions_filled,
        unselectedIconRes = R.drawable.ic_transactions_outlined,
    ),
}

enum class MenuDestination(
    val navKey: NavKey,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val selectedIconRes: Int,
    @param:DrawableRes val unselectedIconRes: Int,
) {
    ACCOUNTS(
        navKey = AccountsNavKey,
        labelRes = R.string.nav_accounts,
        selectedIconRes = R.drawable.ic_accounts_filled,
        unselectedIconRes = R.drawable.ic_accounts_outlined,
    ),
    BUDGETS(
        navKey = BudgetsNavKey,
        labelRes = R.string.nav_budgets,
        selectedIconRes = R.drawable.ic_budgets_filled,
        unselectedIconRes = R.drawable.ic_budgets_outlined,
    ),
    ASSETS(
        navKey = AssetsNavKey,
        labelRes = R.string.nav_assets,
        selectedIconRes = R.drawable.ic_assets_filled,
        unselectedIconRes = R.drawable.ic_assets_outlined,
    ),
    LIABILITIES(
        navKey = LiabilitiesNavKey,
        labelRes = R.string.nav_liabilities,
        selectedIconRes = R.drawable.ic_liabilities_filled,
        unselectedIconRes = R.drawable.ic_liabilities_outlined,
    ),
    DEBTS_RECEIVABLES(
        navKey = DebtsReceivablesNavKey,
        labelRes = R.string.nav_debts_receivables,
        selectedIconRes = R.drawable.ic_debts_receivables_filled,
        unselectedIconRes = R.drawable.ic_debts_receivables_outlined,
    ),
    INVESTMENTS(
        navKey = InvestmentsNavKey,
        labelRes = R.string.nav_investments,
        selectedIconRes = R.drawable.ic_investments,
        unselectedIconRes = R.drawable.ic_investments,
    ),
    RECURRING_BILLS(
        navKey = RecurringBillsNavKey,
        labelRes = R.string.nav_recurring_bills,
        selectedIconRes = R.drawable.ic_recurring_bills_filled,
        unselectedIconRes = R.drawable.ic_recurring_bills_outlined,
    ),
    REPORTS_ANALYTICS(
        navKey = ReportsAnalyticsNavKey,
        labelRes = R.string.nav_reports_analytics,
        selectedIconRes = R.drawable.ic_reports_analytics_filled,
        unselectedIconRes = R.drawable.ic_reports_analytics_outlined,
    ),
    SETTINGS(
        navKey = SettingsNavKey,
        labelRes = R.string.nav_settings,
        selectedIconRes = R.drawable.ic_settings_filled,
        unselectedIconRes = R.drawable.ic_settings_outlined,
    ),
}

val MENU_NAV_KEYS: Set<NavKey> =
    MenuDestination.entries.mapTo(linkedSetOf()) { it.navKey }

val TOP_LEVEL_NAV_KEYS: Set<NavKey> = buildSet {
    TopLevelDestination.entries.forEach { add(it.navKey) }
    MenuDestination.entries.forEach { add(it.navKey) }
}
