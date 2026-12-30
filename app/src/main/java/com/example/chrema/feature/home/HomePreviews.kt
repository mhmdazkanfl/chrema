package com.example.chrema.feature.home

import android.content.res.Configuration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.TransactionAccountRef
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin

internal val DEFAULT_PREVIEW_END_DATE: LocalDate = LocalDate.of(2026, 12, 21)

private const val SAMPLE_TOTAL_DAYS = 900
private const val SAMPLE_TOTAL_GROWTH = 640_000.0

internal fun sampleDailyNetWorthHistory(
    endDate: LocalDate = DEFAULT_PREVIEW_END_DATE,
    latestBalance: BigDecimal = BigDecimal("1000000"),
): List<NetWorthPoint> {
    val rawOffsets = DoubleArray(SAMPLE_TOTAL_DAYS) { index ->
        val progress = index.toDouble() / (SAMPLE_TOTAL_DAYS - 1)
        val trend = progress * SAMPLE_TOTAL_GROWTH
        val seasonalWave = (sin(index * 0.035) * 44_000.0) + (cos(index * 0.014) * 30_000.0)
        val monthlyCycle = (((index % 30) - 15) * -1_400.0) + if ((index % 30) < 4) 24_000.0 else 0.0
        val weeklyDip = (sin(index * 0.85) * 7_500.0) + (cos(index * 1.9) * 3_500.0)
        trend + seasonalWave + monthlyCycle + weeklyDip
    }
    val finalRawOffset = rawOffsets.last()

    return List(SAMPLE_TOTAL_DAYS) { index ->
        val daysBeforeEnd = (SAMPLE_TOTAL_DAYS - 1 - index).toLong()
        val deltaFromLatest = if (index == (SAMPLE_TOTAL_DAYS - 1)) {
            0L
        } else {
            (((rawOffsets[index] - finalRawOffset) / 1_000.0).roundToLong()) * 1_000L
        }
        NetWorthPoint(
            date = endDate.minusDays(daysBeforeEnd),
            amount = latestBalance.add(BigDecimal.valueOf(deltaFromLatest)),
        )
    }
}

private fun previewHomeUiState(isBalanceVisible: Boolean = true): HomeUiState {
    val today = DEFAULT_PREVIEW_END_DATE
    val zoneId = ZoneId.systemDefault()
    val checking = Account(1L, 1L, "Main Checking", "Daily spending", BigDecimal("5250.50"))
    val savings = Account(2L, 1L, "Emergency Savings", "High yield", BigDecimal("18400.00"))
    val wallet = Account(3L, null, "Cash Wallet", "Pocket cash", BigDecimal("320.00"))
    val checkingRef = TransactionAccountRef(checking.id, checking.name)
    val savingsRef = TransactionAccountRef(savings.id, savings.name)
    val todayMillis = today.atTime(9, 30).atZone(zoneId).toInstant().toEpochMilli()
    val todayTxs = listOf(
        TransactionRecord(
            id = 1L,
            type = TransactionType.EXPENSE,
            amount = BigDecimal("14.50"),
            title = "Blue Bottle Coffee",
            note = "Morning latte",
            category = TransactionCategory(1L, "Food & Dining", TransactionType.EXPENSE),
            account = checkingRef,
            destinationAccount = null,
            occurredAt = todayMillis,
            createdAt = todayMillis,
        ),
        TransactionRecord(
            id = 2L,
            type = TransactionType.TRANSFER,
            amount = BigDecimal("500.00"),
            title = "",
            note = "",
            category = null,
            account = checkingRef,
            destinationAccount = savingsRef,
            occurredAt = todayMillis,
            createdAt = todayMillis,
        ),
    )

    return HomeUiState(
        isLoading = false,
        userName = "Budi",
        isBalanceVisible = isBalanceVisible,
        selectedNetWorthRange = NetWorthRange.ONE_MONTH,
        netWorthSeries = prepareNetWorthSeries(
            rawPoints = sampleDailyNetWorthHistory(endDate = today),
            range = NetWorthRange.ONE_MONTH,
        ),
        expenseIncomeSummary = ExpenseIncomeSummary(
            filter = PeriodDateFilter.Month(YearMonth.from(today)),
            expense = BigDecimal("249150.00"),
            income = BigDecimal("96000.00"),
            referenceDate = today,
        ),
        accountEntries = listOf(
            HomeAccountEntry.Group(
                group = AccountGroup(1L, "Banking"),
                accountCount = 2,
                totalBalance = checking.balance.add(savings.balance),
            ),
            HomeAccountEntry.Ungrouped(wallet),
        ),
        totalAccountCount = 3,
        todayTransactions = todayTxs,
        totalTransactionCount = 2,
    )
}

@Preview(name = "Light - Populated", showBackground = true, heightDp = 1360)
@Preview(
    name = "Dark - Populated",
    showBackground = true,
    heightDp = 1360,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HomeScreenPreview() {
    ChremaTheme {
        Surface {
            HomeScreen(
                uiState = previewHomeUiState(isBalanceVisible = true),
                onToggleBalanceVisibility = {},
                onSelectNetWorthRange = {},
                onSelectCashFlowFilter = {},
                onNavigateToAccounts = {},
                onAccountClick = {},
                onAddAccount = {},
                onNavigateToAssets = {},
                onAssetClick = {},
                onNavigateToLiabilities = {},
                onLiabilityClick = {},
                onNavigateToDebtsReceivables = {},
                onDebtClick = {},
                onNavigateToRecurringBills = {},
                onRecurringClick = {},
                onNavigateToTransactions = {},
                onTransactionClick = {},
                onAddTransaction = {},
            )
        }
    }
}

@Preview(name = "Light - Empty", showBackground = true, heightDp = 1260)
@Composable
private fun HomeScreenEmptyPreview() {
    ChremaTheme {
        Surface {
            HomeScreen(
                uiState = HomeUiState(isLoading = false),
                onToggleBalanceVisibility = {},
                onSelectNetWorthRange = {},
                onSelectCashFlowFilter = {},
                onNavigateToAccounts = {},
                onAccountClick = {},
                onAddAccount = {},
                onNavigateToAssets = {},
                onAssetClick = {},
                onNavigateToLiabilities = {},
                onLiabilityClick = {},
                onNavigateToDebtsReceivables = {},
                onDebtClick = {},
                onNavigateToRecurringBills = {},
                onRecurringClick = {},
                onNavigateToTransactions = {},
                onTransactionClick = {},
                onAddTransaction = {},
            )
        }
    }
}

@Preview(name = "Net Worth - 1M Light", showBackground = true)
@Preview(
    name = "Net Worth - 1M Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun NetWorthChartSectionPreview() {
    ChremaTheme {
        Surface {
            NetWorthChartSection(
                series = prepareNetWorthSeries(
                    rawPoints = sampleDailyNetWorthHistory(),
                    range = NetWorthRange.ONE_MONTH,
                ),
                selectedRange = NetWorthRange.ONE_MONTH,
                onSelectRange = {},
                onAddAccount = {},
                isBalanceVisible = true,
                locale = Locale.US,
            )
        }
    }
}

@Preview(name = "Net Worth - Empty Light", showBackground = true)
@Preview(
    name = "Net Worth - Empty Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun NetWorthChartEmptyPreview() {
    ChremaTheme {
        Surface {
            NetWorthChartSection(
                series = PreparedNetWorthSeries(),
                selectedRange = NetWorthRange.ONE_MONTH,
                onSelectRange = {},
                onAddAccount = {},
                isBalanceVisible = true,
                locale = Locale.US,
            )
        }
    }
}

@Preview(name = "Cash Flow - Positive Light", showBackground = true)
@Preview(
    name = "Cash Flow - Positive Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ExpenseIncomeSectionPreview() {
    ChremaTheme {
        Surface {
            ExpenseIncomeSection(
                summary = ExpenseIncomeSummary(
                    filter = PeriodDateFilter.Month(YearMonth.from(DEFAULT_PREVIEW_END_DATE)),
                    expense = BigDecimal("249150.00"),
                    income = BigDecimal("320000.00"),
                    referenceDate = DEFAULT_PREVIEW_END_DATE,
                ),
                onSelectFilter = {},
                isBalanceVisible = true,
                locale = Locale.US,
            )
        }
    }
}
