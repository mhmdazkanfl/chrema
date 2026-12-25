package com.example.chrema.feature.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chrema.ChremaApplication
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.AccountsOverview
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import com.example.chrema.feature.transactions.localDate
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.matches
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Immutable
sealed interface HomeAccountEntry {
    val stableKey: String

    @Immutable
    data class Group(
        val group: AccountGroup,
        val accountCount: Int,
        val totalBalance: BigDecimal,
    ) : HomeAccountEntry {
        override val stableKey: String = "home_group_${group.id}"
    }

    @Immutable
    data class Ungrouped(
        val account: Account,
    ) : HomeAccountEntry {
        override val stableKey: String = "home_account_${account.id}"
    }
}

@Immutable
data class HomeUiState(
    val isLoading: Boolean = true,
    val userName: String = "Budi",
    val isBalanceVisible: Boolean = true,
    val selectedNetWorthRange: NetWorthRange = NetWorthRange.ONE_MONTH,
    val netWorthHistory: List<NetWorthPoint> = emptyList(),
    val expenseIncomeSummary: ExpenseIncomeSummary = ExpenseIncomeSummary(
        filter = PeriodDateFilter.Month(YearMonth.now()),
        expense = BigDecimal.ZERO,
        income = BigDecimal.ZERO,
        referenceDate = LocalDate.now(),
    ),
    val accountEntries: List<HomeAccountEntry> = emptyList(),
    val totalAccountCount: Int = 0,
    val todayTransactions: List<TransactionRecord> = emptyList(),
    val totalTransactionCount: Int = 0,
) {
    val hasAccounts: Boolean
        get() = totalAccountCount > 0
}

class HomeViewModel(
    accountsRepository: AccountsRepository,
    transactionsRepository: TransactionsRepository,
) : ViewModel() {

    private val isBalanceVisible = MutableStateFlow(value = true)
    private val selectedNetWorthRange = MutableStateFlow(NetWorthRange.ONE_MONTH)
    private val selectedCashFlowFilter = MutableStateFlow<PeriodDateFilter>(
        PeriodDateFilter.Month(YearMonth.now()),
    )

    val uiState: StateFlow<HomeUiState> = combine(
        accountsRepository.observeAccountsOverview(),
        transactionsRepository.observeTransactions(),
        isBalanceVisible,
        selectedNetWorthRange,
        selectedCashFlowFilter,
    ) { overview, transactions, balanceVisible, netWorthRange, cashFlowFilter ->
        val today = LocalDate.now()
        val zoneId = ZoneId.systemDefault()
        val allAccounts = overview.allAccounts()
        val accountEntries = overview.toHomeAccountEntries()

        val netWorthHistory = buildNetWorthHistory(
            accounts = allAccounts,
            transactions = transactions,
            today = today,
            zoneId = zoneId,
        )
        val expenseIncomeSummary = summarizeCashFlowFromTransactions(
            transactions = transactions,
            filter = cashFlowFilter,
            referenceDate = today,
            zoneId = zoneId,
        )
        val todayTransactions = transactions.filter { tx ->
            tx.localDate(zoneId) == today
        }

        HomeUiState(
            isLoading = false,
            isBalanceVisible = balanceVisible,
            selectedNetWorthRange = netWorthRange,
            netWorthHistory = netWorthHistory,
            expenseIncomeSummary = expenseIncomeSummary,
            accountEntries = accountEntries,
            totalAccountCount = allAccounts.size,
            todayTransactions = todayTransactions,
            totalTransactionCount = transactions.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState(isLoading = true),
    )

    fun onToggleBalanceVisibility() {
        isBalanceVisible.update { visible -> !visible }
    }

    fun onSelectNetWorthRange(range: NetWorthRange) {
        selectedNetWorthRange.value = range
    }

    fun onSelectCashFlowFilter(filter: PeriodDateFilter) {
        selectedCashFlowFilter.value = filter
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ChremaApplication
                val container = app.appContainer
                HomeViewModel(
                    accountsRepository = container.accountsRepository,
                    transactionsRepository = container.transactionsRepository,
                )
            }
        }
    }
}

private fun AccountsOverview.allAccounts(): List<Account> = buildList {
    groupedSections.forEach { (_, accounts) -> addAll(accounts) }
    addAll(ungroupedAccounts)
}

private fun AccountsOverview.toHomeAccountEntries(): List<HomeAccountEntry> = buildList {
    groupedSections.forEach { (group, accounts, totalBalance) ->
        add(
            HomeAccountEntry.Group(
                group = group,
                accountCount = accounts.size,
                totalBalance = totalBalance,
            ),
        )
    }
    ungroupedAccounts.forEach { account ->
        add(HomeAccountEntry.Ungrouped(account = account))
    }
}

internal fun buildNetWorthHistory(
    accounts: List<Account>,
    transactions: List<TransactionRecord>,
    today: LocalDate,
    zoneId: ZoneId = ZoneId.systemDefault(),
): List<NetWorthPoint> {
    if (accounts.isEmpty() && transactions.isEmpty()) return emptyList()

    var currentTotalBalance = BigDecimal.ZERO
    for (account in accounts) {
        currentTotalBalance = currentTotalBalance.add(account.balance)
    }

    val dailyNetDelta = LinkedHashMap<LocalDate, BigDecimal>()
    for (tx in transactions) {
        val delta = when (tx.type) {
            TransactionType.INCOME -> tx.amount.abs()
            TransactionType.EXPENSE -> tx.amount.abs().negate()
            TransactionType.TRANSFER -> continue
        }
        val date = tx.localDate(zoneId)
        dailyNetDelta[date] = (dailyNetDelta[date] ?: BigDecimal.ZERO).add(delta)
    }

    if (dailyNetDelta.isEmpty()) {
        return listOf(NetWorthPoint(date = today, amount = currentTotalBalance))
    }

    var futureDelta = BigDecimal.ZERO
    val pastOrTodayDeltas = ArrayList<Pair<LocalDate, BigDecimal>>()
    for ((date, delta) in dailyNetDelta) {
        if (date.isAfter(today)) {
            futureDelta = futureDelta.add(delta)
        } else {
            pastOrTodayDeltas.add(date to delta)
        }
    }

    val todayClosingBalance = currentTotalBalance.subtract(futureDelta)
    if (pastOrTodayDeltas.isEmpty()) {
        return listOf(NetWorthPoint(date = today, amount = todayClosingBalance))
    }

    pastOrTodayDeltas.sortByDescending { (date) -> date }

    val pointsByDate = LinkedHashMap<LocalDate, BigDecimal>()
    var runningBalance = todayClosingBalance
    pointsByDate[today] = runningBalance

    for ((date, delta) in pastOrTodayDeltas) {
        pointsByDate[date] = runningBalance
        runningBalance = runningBalance.subtract(delta)
        pointsByDate[date.minusDays(1)] = runningBalance
    }

    return pointsByDate.entries
        .asSequence()
        .sortedBy { (date) -> date }
        .map { (date, amount) -> NetWorthPoint(date = date, amount = amount) }
        .toList()
}

internal fun summarizeCashFlowFromTransactions(
    transactions: List<TransactionRecord>,
    filter: PeriodDateFilter,
    referenceDate: LocalDate,
    zoneId: ZoneId = ZoneId.systemDefault(),
): ExpenseIncomeSummary {
    var totalExpense = BigDecimal.ZERO
    var totalIncome = BigDecimal.ZERO
    for (tx in transactions) {
        if (!filter.matches(date = tx.localDate(zoneId), today = referenceDate)) continue
        when (tx.type) {
            TransactionType.EXPENSE -> {
                totalExpense = totalExpense.add(tx.amount.coerceAtLeast(BigDecimal.ZERO))
            }

            TransactionType.INCOME -> {
                totalIncome = totalIncome.add(tx.amount.coerceAtLeast(BigDecimal.ZERO))
            }

            TransactionType.TRANSFER -> Unit
        }
    }

    return ExpenseIncomeSummary(
        filter = filter,
        expense = totalExpense,
        income = totalIncome,
        referenceDate = referenceDate,
    )
}
