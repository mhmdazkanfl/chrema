package com.example.chrema.feature.accounts.detail

import android.content.res.Configuration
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
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.data.repository.AccountDetail
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.feature.accounts.list.AccountBalanceCard
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateAction
import com.example.chrema.ui.ChremaEmptyStateActionStyle
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaEmptyStateSize
import com.example.chrema.ui.components.ChremaTransactionRow
import com.example.chrema.ui.components.TransactionRowSubtitleMode
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AccountDetailScreen(
    uiState: AccountDetailUiState,
    onNavigateBack: () -> Unit,
    onEditAccount: () -> Unit,
    onAddTransaction: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val isScrolled by listState.rememberIsScrolledState()
    val locale = rememberAppLocale()

    Column(modifier = modifier.fillMaxSize()) {
        AccountDetailTopBar(
            title = uiState.account?.name ?: stringResource(R.string.account_detail_title),
            showEditAction = uiState.account != null,
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
            onEditAccount = onEditAccount,
        )

        val account = uiState.account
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

            account == null -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(spacing.screenHorizontal),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.account_detail_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        top = spacing.screenTop,
                        bottom = spacing.screenBottom,
                    ),
                ) {
                    item(key = "balance_card", contentType = "balance_card") {
                        AccountBalanceCard(
                            label = stringResource(R.string.account_detail_available_balance),
                            balance = account.balance,
                            locale = locale,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = spacing.sectionGapLarge),
                        )
                    }

                    item(key = "account_details", contentType = "details_section") {
                        AccountDetailsSection(
                            account = account,
                            locale = locale,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = spacing.sectionGapLarge),
                        )
                    }

                    item(key = "recent_tx_header", contentType = "section_header") {
                        AccountRecentTransactionsHeader(
                            onAddTransaction = onAddTransaction,
                            modifier = Modifier.padding(bottom = spacing.sectionHeaderGap),
                        )
                    }

                    if (uiState.recentTransactions.isEmpty()) {
                        item(key = "recent_tx_empty", contentType = "empty_state") {
                            ChremaEmptyState(
                                iconRes = R.drawable.ic_transactions_outlined,
                                title = stringResource(R.string.account_detail_no_transactions),
                                description = stringResource(R.string.home_today_transactions_empty_subtitle),
                                primaryAction = ChremaEmptyStateAction(
                                    label = stringResource(R.string.transactions_add_button),
                                    onClick = onAddTransaction,
                                    iconRes = R.drawable.ic_add,
                                ),
                                size = ChremaEmptyStateSize.Compact,
                                colors = ChremaEmptyStateDefaults.tertiaryColors(),
                                badgePolygons = ChremaEmptyStateDefaults.TertiaryPolygons,
                                primaryActionStyle = ChremaEmptyStateActionStyle.Tonal,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = uiState.recentTransactions,
                            key = { _, transaction -> "tx_${transaction.id}" },
                            contentType = { _, _ -> "transaction_row" },
                        ) { index, transaction ->
                            ChremaTransactionRow(
                                transaction = transaction,
                                shapes = ListItemDefaults.segmentedShapes(
                                    index = index,
                                    count = uiState.recentTransactions.size,
                                ),
                                locale = locale,
                                onClick = { onTransactionClick(transaction.id) },
                                perspectiveAccountId = account.id,
                                subtitleMode = TransactionRowSubtitleMode.DATE_INSTEAD_OF_ACCOUNT,
                                modifier = Modifier
                                    .animateItem()
                                    .padding(
                                        bottom = if (index == uiState.recentTransactions.lastIndex) {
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
}

@Preview(name = "Account Detail - Light", showBackground = true)
@Preview(
    name = "Account Detail - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AccountDetailScreenPreview() {
    ChremaTheme {
        Surface {
            AccountDetailScreen(
                uiState = AccountDetailUiState(
                    isLoading = false,
                    account = AccountDetail(
                        id = 1,
                        name = "Main Checking",
                        group = AccountGroup(id = 1, name = "Bank"),
                        description = "Primary salary and everyday bill payments account",
                        balance = BigDecimal("5250.50"),
                        createdAt = 1_760_000_000_000L,
                    ),
                ),
                onNavigateBack = {},
                onEditAccount = {},
                onAddTransaction = {},
                onTransactionClick = {},
            )
        }
    }
}
