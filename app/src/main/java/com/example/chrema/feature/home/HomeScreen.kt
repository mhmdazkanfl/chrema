package com.example.chrema.feature.home

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.navigation.HomeNavKey
import com.example.chrema.ui.theme.ChremaTheme
import java.time.LocalDate
import java.util.Locale

@Immutable
data class HomeUiState(
    val userName: String = "Budi",
    val isBalanceVisible: Boolean = true,
    val selectedNetWorthRange: NetWorthRange = NetWorthRange.ONE_MONTH,
    val netWorthHistory: List<NetWorthPoint> = sampleDailyNetWorthHistory(
        endDate = DEFAULT_PREVIEW_END_DATE,
    ),
    val expenseIncomeSummary: ExpenseIncomeSummary = sampleExpenseIncomeSummary(
        filter = CashFlowDateFilter.OneMonth,
        referenceDate = DEFAULT_PREVIEW_END_DATE,
    ),
)

fun EntryProviderScope<NavKey>.homeEntry() {
    entry<HomeNavKey> {
        var isBalanceVisible by rememberSaveable { mutableStateOf(true) }
        var selectedNetWorthRange by rememberSaveable { mutableStateOf(NetWorthRange.ONE_MONTH) }
        var selectedCashFlowFilter by rememberSaveable(stateSaver = CashFlowDateFilterSaver) {
            mutableStateOf(CashFlowDateFilter.OneMonth)
        }
        val today = remember { LocalDate.now() }
        val netWorthHistory = remember(today) {
            sampleDailyNetWorthHistory(endDate = today)
        }
        val cashFlowHistory = remember(today) {
            sampleDailyCashFlowHistory(endDate = today)
        }
        val expenseIncomeSummary = remember(cashFlowHistory, selectedCashFlowFilter, today) {
            summarizeCashFlow(
                entries = cashFlowHistory,
                filter = selectedCashFlowFilter,
                referenceDate = today,
            )
        }
        val uiState = remember(
            isBalanceVisible,
            selectedNetWorthRange,
            netWorthHistory,
            expenseIncomeSummary,
        ) {
            HomeUiState(
                isBalanceVisible = isBalanceVisible,
                selectedNetWorthRange = selectedNetWorthRange,
                netWorthHistory = netWorthHistory,
                expenseIncomeSummary = expenseIncomeSummary,
            )
        }

        HomeScreen(
            uiState = uiState,
            onToggleBalanceVisibility = { isBalanceVisible = !isBalanceVisible },
            onSelectNetWorthRange = { selectedNetWorthRange = it },
            onSelectCashFlowFilter = { selectedCashFlowFilter = it },
        )
    }
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onToggleBalanceVisibility: () -> Unit,
    onSelectNetWorthRange: (NetWorthRange) -> Unit,
    onSelectCashFlowFilter: (CashFlowDateFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        val configLocale = configuration.locales.get(0)
        if (configLocale != null && configLocale.country.isNotEmpty()) {
            configLocale
        } else {
            Locale.getDefault()
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        stickyHeader(key = "home_header") {
            HomeStickyHeader(
                userName = uiState.userName,
                isBalanceVisible = uiState.isBalanceVisible,
                isScrolled = isScrolled,
                onToggleBalanceVisibility = onToggleBalanceVisibility,
            )
        }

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

        itemsIndexed(
            items = PLACEHOLDER_LOREM_IPSUM_PARAGRAPHS,
            key = { index, _ -> "lorem_$index" },
        ) { _, paragraph ->
            Text(
                text = paragraph,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun HomeStickyHeader(
    userName: String,
    isBalanceVisible: Boolean,
    isScrolled: Boolean,
    onToggleBalanceVisibility: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isScrolled) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "homeHeaderContainerColor",
    )
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "homeHeaderDividerAlpha",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = userName,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                FilledTonalIconButton(onClick = onToggleBalanceVisibility) {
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

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = dividerAlpha),
            )
        }
    }
}

private val PLACEHOLDER_LOREM_IPSUM_PARAGRAPHS = listOf(
    "Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat.",
    "Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.",
    "Curabitur pretium tincidunt lacus. Nulla gravida orci a odio. Nullam varius, turpis et commodo pharetra, est eros bibendum elit, nec luctus magna felis sollicitudin mauris.",
    "Integer in mauris eu nibh euismod gravida. Duis ac tellus et risus vulputate vehicula. Donec lobortis risus a elit. Etiam tempor. Ut ullamcorper, ligula eu tempor congue, eros est euismod turpis, id tincidunt sapien risus a quam.",
    "Maecenas fermentum consequat mi. Donec fermentum. Pellentesque malesuada nulla a mi. Duis sapien sem, aliquet nec, commodo eget, consequat quis, neque. Aliquam faucibus, elit ut dictum aliquet, felis nisl adipiscing sapien, sed malesuada diam lacus eget erat.",
    "Cras mollis scelerisque nunc. Nullam arcu. Aliquam consequat. Curabitur augue lorem, dapibus quis, laoreet et, pretium ac, nisi. Aenean magna nisl, mollis quis, molestie eu, feugiat in, orci.",
    "In hac habitasse platea dictumst. Fusce convallis, mauris imperdiet gravida bibendum, nisl turpis suscipit mauris, sed placerat ipsum urna sed risus. Class aptent taciti sociosqu ad litora torquent per conubia nostra, per inceptos himenaeos.",
    "Vestibulum ante ipsum primis in faucibus orci luctus et ultrices posuere cubilia curae; Donec velit neque, auctor sit amet aliquam vel, ullamcorper sit amet ligula. Proin eget tortor risus.",
    "Vivamus suscipit tortor eget felis porttitor volutpat. Curabitur aliquet quam id dui posuere blandit. Nulla quis lorem ut libero malesuada feugiat. Pellentesque in ipsum id orci porta dapibus.",
    "Praesent sapien massa, convallis a pellentesque nec, egestas non nisi. Quisque velit nisi, pretium ut lacinia in, elementum id enim. Mauris blandit aliquet elit, eget tincidunt nibh pulvinar a.",
    "Sed porttitor lectus nibh. Nulla porttitor accumsan tincidunt. Donec sollicitudin molestie malesuada. Vivamus magna justo, lacinia eget consectetur sed, convallis at tellus.",
    "Pellentesque habitant morbi tristique senectus et netus et malesuada fames ac turpis egestas. Vestibulum tortor quam, feugiat vitae, ultricies eget, tempor sit amet, ante. Donec eu libero sit amet quam egestas semper.",
    "Aenean ultricies mi vitae est. Mauris placerat eleifend leo. Quisque sit amet est et sapien ullamcorper pharetra. Vestibulum erat wisi, condimentum sed, commodo vitae, ornare sit amet, wisi.",
    "Etiam sit amet orci eget eros faucibus tincidunt. Duis leo. Sed fringilla mauris sit amet nibh. Donec sodales sagittis magna. Sed consequat, leo eget bibendum sodales, augue velit cursus nunc.",
)

@Preview(name = "Light - Visible", showBackground = true)
@Preview(
    name = "Dark - Visible",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HomeScreenPreview() {
    ChremaTheme {
        Surface {
            HomeScreen(
                uiState = HomeUiState(isBalanceVisible = true),
                onToggleBalanceVisibility = {},
                onSelectNetWorthRange = {},
                onSelectCashFlowFilter = {},
            )
        }
    }
}

@Preview(name = "Light - Hidden", showBackground = true)
@Composable
private fun HomeScreenHiddenPreview() {
    ChremaTheme {
        Surface {
            HomeScreen(
                uiState = HomeUiState(isBalanceVisible = false),
                onToggleBalanceVisibility = {},
                onSelectNetWorthRange = {},
                onSelectCashFlowFilter = {},
            )
        }
    }
}
