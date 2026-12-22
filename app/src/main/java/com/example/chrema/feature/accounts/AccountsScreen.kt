package com.example.chrema.feature.accounts

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.AccountGroupSection
import com.example.chrema.navigation.AccountsNavKey
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.util.Locale

private val SECTION_HORIZONTAL_PADDING = 20.dp
private val GROUP_ITEM_GAP = 2.dp

private val GroupSingleItemShape = RoundedCornerShape(20.dp)
private val GroupTopItemShape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomStart = 6.dp,
    bottomEnd = 6.dp,
)
private val GroupMiddleItemShape = RoundedCornerShape(6.dp)
private val GroupBottomItemShape = RoundedCornerShape(
    topStart = 6.dp,
    topEnd = 6.dp,
    bottomStart = 20.dp,
    bottomEnd = 20.dp,
)

fun EntryProviderScope<NavKey>.accountsEntry(
    onAddAccount: () -> Unit,
    onAccountClick: (Long) -> Unit,
    onManageGroups: () -> Unit,
) {
    entry<AccountsNavKey> {
        val accountsViewModel: AccountsViewModel = viewModel(factory = AccountsViewModel.Factory)
        val uiState by accountsViewModel.uiState.collectAsStateWithLifecycle()

        AccountsScreen(
            uiState = uiState,
            onAddAccount = onAddAccount,
            onAccountClick = onAccountClick,
            onManageGroups = onManageGroups,
        )
    }
}

@Composable
fun AccountsScreen(
    uiState: AccountsUiState,
    onAddAccount: () -> Unit,
    onAccountClick: (Long) -> Unit,
    onManageGroups: () -> Unit,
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

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            stickyHeader(key = "accounts_header") {
                AccountsStickyHeader(
                    isScrolled = isScrolled,
                    onManageGroups = onManageGroups,
                )
            }

            if (!uiState.isLoading && !uiState.hasAccounts) {
                item(key = "accounts_empty") {
                    AccountsEmptyState(
                        onAddAccount = onAddAccount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SECTION_HORIZONTAL_PADDING, vertical = 24.dp),
                    )
                }
            } else if (uiState.hasAccounts) {
                item(key = "accounts_summary") {
                    TotalBalanceSummaryCard(
                        totalBalance = uiState.totalBalance,
                        locale = locale,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = SECTION_HORIZONTAL_PADDING,
                                end = SECTION_HORIZONTAL_PADDING,
                                top = 12.dp,
                                bottom = 20.dp,
                            ),
                    )
                }

                if (uiState.ungroupedAccounts.isNotEmpty()) {
                    item(key = "accounts_ungrouped") {
                        UngroupedAccountsSection(
                            accounts = uiState.ungroupedAccounts,
                            locale = locale,
                            onAccountClick = onAccountClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = SECTION_HORIZONTAL_PADDING,
                                    end = SECTION_HORIZONTAL_PADDING,
                                    bottom = 20.dp,
                                ),
                        )
                    }
                }

                items(
                    items = uiState.groups,
                    key = { section -> "group_${section.group.id}" },
                ) { section ->
                    AccountGroupCardSection(
                        section = section,
                        locale = locale,
                        onAccountClick = onAccountClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = SECTION_HORIZONTAL_PADDING,
                                end = SECTION_HORIZONTAL_PADDING,
                                bottom = 20.dp,
                            ),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.hasAccounts,
            enter = fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) +
                scaleIn(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            ExtendedFloatingActionButton(
                onClick = onAddAccount,
                expanded = !isScrolled,
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                    )
                },
                text = {
                    Text(text = stringResource(R.string.accounts_add_button))
                },
            )
        }
    }
}

@Composable
private fun AccountsStickyHeader(
    isScrolled: Boolean,
    onManageGroups: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isScrolled) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "accountsHeaderContainerColor",
    )
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "accountsHeaderDividerAlpha",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SECTION_HORIZONTAL_PADDING, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.nav_accounts),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                FilledTonalButton(
                    onClick = onManageGroups,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_folder),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.accounts_manage_groups_button))
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = dividerAlpha),
            )
        }
    }
}

@Composable
private fun TotalBalanceSummaryCard(
    totalBalance: BigDecimal,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val formattedTotal = remember(totalBalance, locale) {
        formatCurrency(amount = totalBalance, locale = locale)
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.accounts_total_balance_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            )

            Text(
                text = formattedTotal,
                style = MaterialTheme.typography.headlineLargeEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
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
private fun UngroupedAccountsSection(
    accounts: List<Account>,
    locale: Locale,
    onAccountClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(GROUP_ITEM_GAP),
    ) {
        accounts.forEachIndexed { index, account ->
            val shape = accountRowShape(index = index, count = accounts.size)
            AccountRowItem(
                account = account,
                locale = locale,
                shape = shape,
                onClick = { onAccountClick(account.id) },
            )
        }
    }
}

@Composable
private fun AccountGroupCardSection(
    section: AccountGroupSection,
    locale: Locale,
    onAccountClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val formattedGroupTotal = remember(section.totalBalance, locale) {
        formatCurrency(amount = section.totalBalance, locale = locale)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = section.group.name,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Text(
                text = formattedGroupTotal,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(GROUP_ITEM_GAP),
        ) {
            section.accounts.forEachIndexed { index, account ->
                val shape = accountRowShape(index = index, count = section.accounts.size)
                AccountRowItem(
                    account = account,
                    locale = locale,
                    shape = shape,
                    onClick = { onAccountClick(account.id) },
                )
            }
        }
    }
}

@Composable
private fun AccountRowItem(
    account: Account,
    locale: Locale,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formattedBalance = remember(account.balance, locale) {
        formatCurrency(amount = account.balance, locale = locale)
    }
    val balanceColor = if (account.balance < BigDecimal.ZERO) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (account.description.isNotBlank()) {
                    Text(
                        text = account.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                text = formattedBalance,
                style = MaterialTheme.typography.titleMediumEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = balanceColor,
                maxLines = 1,
            )

            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun AccountsEmptyState(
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
                .padding(horizontal = 24.dp, vertical = 32.dp),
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
                text = stringResource(R.string.accounts_empty_title),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.accounts_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(onClick = onAddAccount) {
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

private fun accountRowShape(index: Int, count: Int): Shape = when {
    count <= 1 -> GroupSingleItemShape
    index == 0 -> GroupTopItemShape
    index == count - 1 -> GroupBottomItemShape
    else -> GroupMiddleItemShape
}

@Preview(name = "Populated - Light", showBackground = true)
@Preview(
    name = "Populated - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AccountsScreenPopulatedPreview() {
    ChremaTheme {
        Surface {
            AccountsScreen(
                uiState = AccountsUiState(
                    isLoading = false,
                    totalBalance = BigDecimal("15250.50"),
                    ungroupedAccounts = listOf(
                        Account(
                            id = 10,
                            groupId = null,
                            name = "Emergency Stash",
                            description = "Standalone reserve",
                            balance = BigDecimal("500.00"),
                        ),
                    ),
                    groups = listOf(
                        AccountGroupSection(
                            group = AccountGroup(id = 1, name = "Bank"),
                            accounts = listOf(
                                Account(
                                    id = 1,
                                    groupId = 1,
                                    name = "Main Checking",
                                    description = "Primary salary account",
                                    balance = BigDecimal("5250.50"),
                                ),
                                Account(
                                    id = 2,
                                    groupId = 1,
                                    name = "High-Yield Savings",
                                    description = "",
                                    balance = BigDecimal("9200.00"),
                                ),
                            ),
                            totalBalance = BigDecimal("14450.50"),
                        ),
                        AccountGroupSection(
                            group = AccountGroup(id = 2, name = "Cash"),
                            accounts = listOf(
                                Account(
                                    id = 3,
                                    groupId = 2,
                                    name = "Wallet",
                                    description = "Daily spending cash",
                                    balance = BigDecimal("300.00"),
                                ),
                            ),
                            totalBalance = BigDecimal("300.00"),
                        ),
                    ),
                ),
                onAddAccount = {},
                onAccountClick = {},
                onManageGroups = {},
            )
        }
    }
}

@Preview(name = "Empty - Light", showBackground = true)
@Composable
private fun AccountsScreenEmptyPreview() {
    ChremaTheme {
        Surface {
            AccountsScreen(
                uiState = AccountsUiState(isLoading = false),
                onAddAccount = {},
                onAccountClick = {},
                onManageGroups = {},
            )
        }
    }
}
