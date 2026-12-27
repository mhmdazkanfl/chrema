package com.example.chrema.feature.transactions.list

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.chrema.R
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateAction
import com.example.chrema.ui.ChremaEmptyStateActionStyle
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize

@Composable
internal fun TransactionsNoAccountsEmptyState(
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
internal fun TransactionsEmptyState(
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
internal fun TransactionsFilteredEmptyState(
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
