package com.example.chrema.feature.accounts

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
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
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateAction
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.util.Locale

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
    val spacing = ChremaThemeDefaults.spacing
    val listState = rememberLazyListState()
    val emptyScrollState = rememberScrollState()
    val isEmptyState = !uiState.isLoading && !uiState.hasAccounts
    val isScrolled by remember(isEmptyState) {
        derivedStateOf {
            if (isEmptyState) {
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

    Box(modifier = modifier.fillMaxSize()) {
        if (isEmptyState) {
            Column(modifier = Modifier.fillMaxSize()) {
                AccountsStickyHeader(
                    isScrolled = isScrolled,
                    onManageGroups = onManageGroups,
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
                    AccountsEmptyState(
                        onAddAccount = onAddAccount,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = spacing.fabScrollContentPadding,
            ) {
                stickyHeader(key = "accounts_header") {
                    AccountsStickyHeader(
                        isScrolled = isScrolled,
                        onManageGroups = onManageGroups,
                    )
                }

                if (uiState.hasAccounts) {
                    item(key = "accounts_summary") {
                        TotalBalanceSummaryCard(
                            totalBalance = uiState.totalBalance,
                            locale = locale,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = spacing.screenHorizontal,
                                    end = spacing.screenHorizontal,
                                    top = spacing.md,
                                    bottom = spacing.sectionGap,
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
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = if (uiState.groups.isEmpty()) {
                                            spacing.none
                                        } else {
                                            spacing.sectionGap
                                        },
                                    ),
                            )
                        }
                    }

                    itemsIndexed(
                        items = uiState.groups,
                        key = { _, section -> "group_${section.group.id}" },
                    ) { index, section ->
                        AccountGroupCardSection(
                            section = section,
                            locale = locale,
                            onAccountClick = onAccountClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = spacing.screenHorizontal,
                                    end = spacing.screenHorizontal,
                                    bottom = if (index == uiState.groups.lastIndex) {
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

        AnimatedVisibility(
            visible = uiState.hasAccounts,
            enter = fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) +
                scaleIn(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(spacing.fabMargin),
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
    val spacing = ChremaThemeDefaults.spacing
    ChremaTopAppBar(
        title = stringResource(R.string.nav_accounts),
        isScrolled = isScrolled,
        modifier = modifier,
        actions = {
            FilledTonalButton(
                onClick = onManageGroups,
                shapes = ButtonDefaults.shapes(),
                contentPadding = spacing.compactButtonContentPadding,
                modifier = Modifier.padding(end = spacing.topBarActionEnd),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_folder),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(spacing.compactGap))
                Text(text = stringResource(R.string.accounts_manage_groups_button))
            }
        },
    )
}

@Composable
private fun TotalBalanceSummaryCard(
    totalBalance: BigDecimal,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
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
                .padding(spacing.heroCardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.compactGap),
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
        verticalArrangement = Arrangement.spacedBy(ChremaThemeDefaults.spacing.segmentedItemGap),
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
    val spacing = ChremaThemeDefaults.spacing
    val formattedGroupTotal = remember(section.totalBalance, locale) {
        formatCurrency(amount = section.totalBalance, locale = locale)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.sectionHeaderGap),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.sectionHeaderInset),
            horizontalArrangement = Arrangement.spacedBy(spacing.listItemContentGap),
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
            verticalArrangement = Arrangement.spacedBy(spacing.segmentedItemGap),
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
    val spacing = ChremaThemeDefaults.spacing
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
                .padding(spacing.listItemChevronContentPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.listItemTextGap),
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
    ChremaEmptyState(
        iconRes = R.drawable.ic_accounts_outlined,
        title = stringResource(R.string.accounts_empty_title),
        description = stringResource(R.string.accounts_empty_subtitle),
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
@Preview(
    name = "Empty - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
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
