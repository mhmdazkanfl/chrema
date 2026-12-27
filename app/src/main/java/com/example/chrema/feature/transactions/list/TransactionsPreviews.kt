package com.example.chrema.feature.transactions.list

import android.content.res.Configuration
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionAccountRef
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.feature.transactions.filter.TransactionFilterState
import com.example.chrema.feature.transactions.filter.TransactionSortDirection
import com.example.chrema.feature.transactions.filter.TransactionSortField
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.components.TransactionRowSubtitleMode
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

private val PREVIEW_TODAY: LocalDate = LocalDate.of(2026, 12, 22)

@Preview(name = "Populated - Light", showBackground = true)
@Preview(
    name = "Populated - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TransactionsScreenPopulatedPreview() {
    val zoneId = ZoneId.systemDefault()
    val todayMillis = PREVIEW_TODAY.atTime(10, 30).atZone(zoneId).toInstant().toEpochMilli()
    val yesterdayMillis = PREVIEW_TODAY.minusDays(1).atTime(18, 0).atZone(zoneId).toInstant().toEpochMilli()
    val checking = TransactionAccountRef(id = 1, name = "Main Checking")
    val savings = TransactionAccountRef(id = 2, name = "Savings")
    val coffee = TransactionRecord(
        id = 1,
        type = TransactionType.EXPENSE,
        amount = BigDecimal("14.50"),
        title = "Blue Bottle Coffee",
        note = "Morning latte",
        category = TransactionCategory(1, "Food & Dining", TransactionType.EXPENSE),
        account = checking,
        destinationAccount = null,
        occurredAt = todayMillis,
        createdAt = todayMillis,
    )
    val transfer = TransactionRecord(
        id = 2,
        type = TransactionType.TRANSFER,
        amount = BigDecimal("500.00"),
        title = "",
        note = "",
        category = null,
        account = checking,
        destinationAccount = savings,
        occurredAt = todayMillis,
        createdAt = todayMillis,
    )
    val payroll = TransactionRecord(
        id = 3,
        type = TransactionType.INCOME,
        amount = BigDecimal("3200.00"),
        title = "Monthly Payroll",
        note = "",
        category = TransactionCategory(2, "Salary", TransactionType.INCOME),
        account = checking,
        destinationAccount = null,
        occurredAt = yesterdayMillis,
        createdAt = yesterdayMillis,
    )

    ChremaTheme {
        Surface {
            TransactionsScreen(
                uiState = TransactionsUiState(
                    isLoading = false,
                    referenceDate = PREVIEW_TODAY,
                    accounts = listOf(
                        Account(1, null, "Main Checking", "", BigDecimal("5250.50")),
                        Account(2, null, "Savings", "", BigDecimal("9200.00")),
                    ),
                    categories = listOf(
                        TransactionCategory(1, "Food & Dining", TransactionType.EXPENSE),
                        TransactionCategory(2, "Salary", TransactionType.INCOME),
                    ),
                    hasAnyTransactions = true,
                    filterState = TransactionFilterState(
                        dateFilter = PeriodDateFilter.Month(YearMonth.of(2026, 12)),
                    ),
                    summary = TransactionPeriodSummary(
                        totalIncome = BigDecimal("3200.00"),
                        totalExpense = BigDecimal("14.50"),
                        netFlow = BigDecimal("3185.50"),
                        transferVolume = BigDecimal("500.00"),
                        transactionCount = 3,
                    ),
                    listItems = listOf(
                        TransactionsListItem.DayHeader(PREVIEW_TODAY, BigDecimal("-14.50")),
                        TransactionsListItem.RowItem(coffee, 0, 2, false, TransactionRowSubtitleMode.ACCOUNT, "tx_1"),
                        TransactionsListItem.RowItem(transfer, 1, 2, false, TransactionRowSubtitleMode.ACCOUNT, "tx_2"),
                        TransactionsListItem.DayHeader(PREVIEW_TODAY.minusDays(1), BigDecimal("3200.00")),
                        TransactionsListItem.RowItem(payroll, 0, 1, true, TransactionRowSubtitleMode.ACCOUNT, "tx_3"),
                    ),
                ),
                searchQueryState = rememberTextFieldState(),
                actions = TransactionsActions(),
            )
        }
    }
}

@Preview(name = "Filtered & Sorted - Light", showBackground = true)
@Preview(
    name = "Filtered & Sorted - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TransactionsScreenFilteredPreview() {
    val todayMillis = PREVIEW_TODAY.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val checking = TransactionAccountRef(id = 1, name = "Main Checking")
    val food = TransactionCategory(1, "Food & Dining", TransactionType.EXPENSE)
    val account = Account(1, null, "Main Checking", "", BigDecimal("5250.50"))
    val groceries = TransactionRecord(
        id = 1,
        type = TransactionType.EXPENSE,
        amount = BigDecimal("89.90"),
        title = "Whole Foods Market",
        note = "Weekly groceries",
        category = food,
        account = checking,
        destinationAccount = null,
        occurredAt = todayMillis,
        createdAt = todayMillis,
    )
    val coffee = TransactionRecord(
        id = 2,
        type = TransactionType.EXPENSE,
        amount = BigDecimal("14.50"),
        title = "Blue Bottle Coffee",
        note = "Morning latte",
        category = food,
        account = checking,
        destinationAccount = null,
        occurredAt = todayMillis,
        createdAt = todayMillis,
    )

    ChremaTheme {
        Surface {
            TransactionsScreen(
                uiState = TransactionsUiState(
                    isLoading = false,
                    referenceDate = PREVIEW_TODAY,
                    accounts = listOf(account),
                    categories = listOf(food),
                    selectedAccounts = listOf(account),
                    selectedCategories = listOf(food),
                    hasAnyTransactions = true,
                    filterState = TransactionFilterState(
                        selectedType = TransactionType.EXPENSE,
                        selectedAccountIds = setOf(1L),
                        selectedCategoryIds = setOf(1L),
                        dateFilter = PeriodDateFilter.Month(YearMonth.of(2026, 12)),
                        sortField = TransactionSortField.AMOUNT,
                        sortDirection = TransactionSortDirection.ASCENDING,
                    ),
                    summary = TransactionPeriodSummary(
                        totalIncome = BigDecimal.ZERO,
                        totalExpense = BigDecimal("104.40"),
                        netFlow = BigDecimal("-104.40"),
                        transferVolume = BigDecimal.ZERO,
                        transactionCount = 2,
                    ),
                    listItems = listOf(
                        TransactionsListItem.RowItem(coffee, 0, 2, true, TransactionRowSubtitleMode.DATE_AND_ACCOUNT, "flat_tx_2"),
                        TransactionsListItem.RowItem(groceries, 1, 2, true, TransactionRowSubtitleMode.DATE_AND_ACCOUNT, "flat_tx_1"),
                    ),
                ),
                searchQueryState = rememberTextFieldState(),
                actions = TransactionsActions(),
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
private fun TransactionsScreenEmptyPreview() {
    ChremaTheme {
        Surface {
            TransactionsScreen(
                uiState = TransactionsUiState(
                    isLoading = false,
                    referenceDate = PREVIEW_TODAY,
                    accounts = listOf(Account(1, null, "Main Checking", "", BigDecimal("1000.00"))),
                    hasAnyTransactions = false,
                ),
                searchQueryState = rememberTextFieldState(),
                actions = TransactionsActions(),
            )
        }
    }
}
