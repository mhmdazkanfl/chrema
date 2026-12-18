package com.example.chrema.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import kotlinx.serialization.Serializable

@Serializable
data object DashboardNavKey : NavKey

@Serializable
data object TransactionsNavKey : NavKey

@Serializable
data object AccountsNavKey : NavKey

@Serializable
data object SettingsNavKey : NavKey

enum class TopLevelDestination(
    val navKey: NavKey,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val selectedIconRes: Int,
    @param:DrawableRes val unselectedIconRes: Int,
) {
    DASHBOARD(
        navKey = DashboardNavKey,
        labelRes = R.string.nav_dashboard,
        selectedIconRes = R.drawable.ic_dashboard_filled,
        unselectedIconRes = R.drawable.ic_dashboard_outlined,
    ),
    TRANSACTIONS(
        navKey = TransactionsNavKey,
        labelRes = R.string.nav_transactions,
        selectedIconRes = R.drawable.ic_transactions_filled,
        unselectedIconRes = R.drawable.ic_transactions_outlined,
    ),
    ACCOUNTS(
        navKey = AccountsNavKey,
        labelRes = R.string.nav_accounts,
        selectedIconRes = R.drawable.ic_accounts_filled,
        unselectedIconRes = R.drawable.ic_accounts_outlined,
    ),
    SETTINGS(
        navKey = SettingsNavKey,
        labelRes = R.string.nav_settings,
        selectedIconRes = R.drawable.ic_settings_filled,
        unselectedIconRes = R.drawable.ic_settings_outlined,
    ),
}

val TOP_LEVEL_NAV_KEYS: Set<NavKey> =
    TopLevelDestination.entries.mapTo(linkedSetOf()) { it.navKey }
