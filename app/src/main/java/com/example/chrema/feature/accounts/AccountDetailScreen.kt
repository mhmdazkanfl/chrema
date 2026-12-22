package com.example.chrema.feature.accounts

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.example.chrema.data.repository.AccountDetail
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.feature.transactions.TransactionRowItem
import com.example.chrema.feature.transactions.transactionRowShape
import com.example.chrema.navigation.AccountDetailNavKey
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DETAIL_HORIZONTAL_PADDING = 20.dp
private val DETAIL_ITEM_GAP = 2.dp

private val DetailTopItemShape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomStart = 6.dp,
    bottomEnd = 6.dp,
)
private val DetailMiddleItemShape = RoundedCornerShape(6.dp)
private val DetailBottomItemShape = RoundedCornerShape(
    topStart = 6.dp,
    topEnd = 6.dp,
    bottomStart = 20.dp,
    bottomEnd = 20.dp,
)

fun EntryProviderScope<NavKey>.accountDetailEntry(
    onNavigateBack: () -> Unit,
    onEditAccount: (Long) -> Unit,
    onAddTransactionForAccount: (Long) -> Unit,
    onTransactionClick: (Long) -> Unit,
) {
    entry<AccountDetailNavKey> { (accountId) ->
        val detailViewModel: AccountDetailViewModel = viewModel(
            factory = AccountDetailViewModel.factory(accountId = accountId),
        )
        val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()

        AccountDetailScreen(
            uiState = uiState,
            onNavigateBack = onNavigateBack,
            onEditAccount = { onEditAccount(accountId) },
            onAddTransaction = { onAddTransactionForAccount(accountId) },
            onTransactionClick = onTransactionClick,
        )
    }
}

@Composable
fun AccountDetailScreen(
    uiState: AccountDetailUiState,
    onNavigateBack: () -> Unit,
    onEditAccount: () -> Unit,
    onAddTransaction: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val isScrolled by remember {
        derivedStateOf { scrollState.value > 0 }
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
            uiState.isLoading -> Unit

            account == null -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(DETAIL_HORIZONTAL_PADDING),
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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = DETAIL_HORIZONTAL_PADDING, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    AccountBalanceOverviewCard(
                        account = account,
                        locale = locale,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    AccountDetailsSection(
                        account = account,
                        locale = locale,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    AccountRecentTransactionsSection(
                        accountId = account.id,
                        transactions = uiState.recentTransactions,
                        locale = locale,
                        onAddTransaction = onAddTransaction,
                        onTransactionClick = onTransactionClick,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountDetailTopBar(
    title: String,
    showEditAction: Boolean,
    isScrolled: Boolean,
    onNavigateBack: () -> Unit,
    onEditAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isScrolled) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "accountDetailTopBarColor",
    )
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "accountDetailTopBarDividerAlpha",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.action_back),
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                if (showEditAction) {
                    FilledTonalButton(
                        onClick = onEditAccount,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.account_detail_edit_button))
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = dividerAlpha),
            )
        }
    }
}

@Composable
private fun AccountBalanceOverviewCard(
    account: AccountDetail,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val formattedBalance = remember(account.balance, locale) {
        formatCurrency(amount = account.balance, locale = locale)
    }
    val isNegative = account.balance < BigDecimal.ZERO
    val containerColor = if (isNegative) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (isNegative) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.account_detail_available_balance),
                style = MaterialTheme.typography.labelLarge,
                color = contentColor.copy(alpha = 0.8f),
            )

            Text(
                text = formattedBalance,
                style = MaterialTheme.typography.headlineLargeEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = contentColor,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 18.sp,
                    maxFontSize = 32.sp,
                ),
            )
        }
    }
}

@Composable
private fun AccountDetailsSection(
    account: AccountDetail,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
    }
    val createdDateLabel = remember(account.createdAt, dateFormatter) {
        Instant.ofEpochMilli(account.createdAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(dateFormatter)
    }
    val hasDescription = account.description.isNotBlank()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.account_detail_section_title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(DETAIL_ITEM_GAP),
        ) {
            AccountDetailFieldRow(
                label = stringResource(R.string.add_account_name_label),
                value = account.name,
                shape = DetailTopItemShape,
            )

            AccountDetailFieldRow(
                label = stringResource(R.string.add_account_group_label),
                value = account.group?.name ?: stringResource(R.string.account_detail_no_group),
                isMuted = account.group == null,
                shape = DetailMiddleItemShape,
            )

            AccountDetailFieldRow(
                label = stringResource(R.string.add_account_description_label),
                value = if (hasDescription) {
                    account.description
                } else {
                    stringResource(R.string.account_detail_no_description)
                },
                isMuted = !hasDescription,
                shape = DetailMiddleItemShape,
            )

            AccountDetailFieldRow(
                label = stringResource(R.string.account_detail_created_label),
                value = createdDateLabel,
                shape = DetailBottomItemShape,
            )
        }
    }
}

@Composable
private fun AccountDetailFieldRow(
    label: String,
    value: String,
    shape: Shape,
    modifier: Modifier = Modifier,
    isMuted: Boolean = false,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isMuted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

@Composable
private fun AccountRecentTransactionsSection(
    accountId: Long,
    transactions: List<TransactionRecord>,
    locale: Locale,
    onAddTransaction: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.account_detail_recent_transactions_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )

            FilledTonalButton(
                onClick = onAddTransaction,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = stringResource(R.string.account_detail_add_transaction_button))
            }
        }

        if (transactions.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Text(
                    text = stringResource(R.string.account_detail_no_transactions),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(DETAIL_ITEM_GAP),
            ) {
                transactions.forEachIndexed { index, transaction ->
                    TransactionRowItem(
                        transaction = transaction,
                        shape = transactionRowShape(index = index, count = transactions.size),
                        locale = locale,
                        onClick = { onTransactionClick(transaction.id) },
                        perspectiveAccountId = accountId,
                        showDateInsteadOfAccount = true,
                    )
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
