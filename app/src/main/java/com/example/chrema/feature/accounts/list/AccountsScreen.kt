package com.example.chrema.feature.accounts.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.ui.ChremaEmptyState
import com.example.chrema.ui.ChremaEmptyStateAction
import com.example.chrema.ui.ChremaEmptyStateDefaults
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaThemeDefaults

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    val listScrolled by listState.rememberIsScrolledState()
    val emptyScrolled by emptyScrollState.rememberIsScrolledState()
    val isEmptyState = !uiState.isLoading && !uiState.hasAccounts
    val isScrolled = if (isEmptyState) emptyScrolled else listScrolled
    val locale = rememberAppLocale()

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AccountsStickyHeader(
                isScrolled = isScrolled,
                onManageGroups = onManageGroups,
            )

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

                isEmptyState -> {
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
                            modifier = Modifier.fillMaxWidth(),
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
                            top = spacing.md,
                            bottom = spacing.fabScrollBottom,
                        ),
                    ) {
                        item(key = "accounts_summary", contentType = "summary") {
                            AccountBalanceCard(
                                label = stringResource(R.string.accounts_total_balance_label),
                                balance = uiState.totalBalance,
                                locale = locale,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = spacing.screenHorizontal,
                                        end = spacing.screenHorizontal,
                                        bottom = spacing.sectionGap,
                                    ),
                            )
                        }

                        if (uiState.ungroupedAccounts.isNotEmpty()) {
                            itemsIndexed(
                                items = uiState.ungroupedAccounts,
                                key = { _, account -> "account_${account.id}" },
                                contentType = { _, _ -> "account_row" },
                            ) { index, account ->
                                val isLast = index == uiState.ungroupedAccounts.lastIndex
                                val bottomPadding = when {
                                    !isLast -> ListItemDefaults.SegmentedGap
                                    uiState.groups.isEmpty() -> spacing.none
                                    else -> spacing.sectionGap
                                }
                                AccountRowItem(
                                    account = account,
                                    locale = locale,
                                    shapes = ListItemDefaults.segmentedShapes(
                                        index = index,
                                        count = uiState.ungroupedAccounts.size,
                                    ),
                                    onClick = { onAccountClick(account.id) },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(
                                            start = spacing.screenHorizontal,
                                            end = spacing.screenHorizontal,
                                            bottom = bottomPadding,
                                        ),
                                )
                            }
                        }

                        uiState.groups.forEachIndexed { groupIndex, section ->
                            item(
                                key = "group_header_${section.group.id}",
                                contentType = "section_header",
                            ) {
                                AccountGroupSectionHeader(
                                    groupName = section.group.name,
                                    totalBalance = section.totalBalance,
                                    locale = locale,
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(
                                            start = spacing.screenHorizontal,
                                            end = spacing.screenHorizontal,
                                            bottom = spacing.sectionHeaderGap,
                                        ),
                                )
                            }

                            itemsIndexed(
                                items = section.accounts,
                                key = { _, account -> "account_${account.id}" },
                                contentType = { _, _ -> "account_row" },
                            ) { accountIndex, account ->
                                val isLastInGroup = accountIndex == section.accounts.lastIndex
                                val isLastGroup = groupIndex == uiState.groups.lastIndex
                                val bottomPadding = when {
                                    !isLastInGroup -> ListItemDefaults.SegmentedGap
                                    isLastGroup -> spacing.none
                                    else -> spacing.sectionGap
                                }
                                AccountRowItem(
                                    account = account,
                                    locale = locale,
                                    shapes = ListItemDefaults.segmentedShapes(
                                        index = accountIndex,
                                        count = section.accounts.size,
                                    ),
                                    onClick = { onAccountClick(account.id) },
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(
                                            start = spacing.screenHorizontal,
                                            end = spacing.screenHorizontal,
                                            bottom = bottomPadding,
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }

        SmallExtendedFloatingActionButton(
            onClick = onAddAccount,
            expanded = !isScrolled,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                )
            },
            text = { Text(text = stringResource(R.string.accounts_add_button)) },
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
