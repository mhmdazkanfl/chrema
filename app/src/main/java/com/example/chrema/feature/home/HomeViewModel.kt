package com.example.chrema.feature.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.local.entity.DebtStatus
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.local.entity.RecurringStatus
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.AccountsOverview
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.Asset
import com.example.chrema.data.repository.AssetsRepository
import com.example.chrema.data.repository.DebtsRepository
import com.example.chrema.data.repository.LiabilitiesRepository
import com.example.chrema.data.repository.Liability
import com.example.chrema.data.repository.RecurringRepository
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import com.example.chrema.data.repository.dueDate
import com.example.chrema.data.repository.localDate
import com.example.chrema.data.repository.nextDueDate
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.matches
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private const val MAX_HOME_ASSET_ROWS = 3
private const val MAX_HOME_LIABILITY_ROWS = 3
private const val MAX_HOME_DEBT_ROWS = 3
private const val MAX_HOME_RECURRING_ROWS = 3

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
data class HomeAssetEntry(
    val id: Long,
    val name: String,
    val category: AssetCategory,
    val currentValue: BigDecimal,
    val includeInNetWorth: Boolean,
)

@Immutable
data class HomeLiabilityEntry(
    val id: Long,
    val name: String,
    val category: LiabilityCategory,
    val currentBalance: BigDecimal,
    val interestRateApr: BigDecimal?,
    val includeInNetWorth: Boolean,
)

@Immutable
data class HomeDebtEntry(
    val id: Long,
    val direction: DebtDirection,
    val counterpartyName: String,
    val title: String,
    val remainingAmount: BigDecimal,
    val daysUntilDue: Long?,
    val includeInNetWorth: Boolean,
)

@Immutable
data class HomeRecurringEntry(
    val id: Long,
    val kind: RecurringKind,
    val title: String,
    val amount: BigDecimal,
    val nextDueDate: LocalDate,
    val daysUntilDue: Long,
    val autoPay: Boolean,
)

@Immutable
data class HomeUiState(
    val isLoading: Boolean = true,
    val userName: String = "",
    val isBalanceVisible: Boolean = true,
    val selectedNetWorthRange: NetWorthRange = NetWorthRange.ONE_MONTH,
    val netWorthSeries: PreparedNetWorthSeries = PreparedNetWorthSeries(),
    val expenseIncomeSummary: ExpenseIncomeSummary = ExpenseIncomeSummary(
        filter = PeriodDateFilter.Month(YearMonth.now()),
        expense = BigDecimal.ZERO,
        income = BigDecimal.ZERO,
        referenceDate = LocalDate.now(),
    ),
    val accountEntries: List<HomeAccountEntry> = emptyList(),
    val totalAccountCount: Int = 0,
    val assetEntries: List<HomeAssetEntry> = emptyList(),
    val totalAssetCount: Int = 0,
    val liabilityEntries: List<HomeLiabilityEntry> = emptyList(),
    val totalLiabilityCount: Int = 0,
    val debtEntries: List<HomeDebtEntry> = emptyList(),
    val totalDebtCount: Int = 0,
    val recurringEntries: List<HomeRecurringEntry> = emptyList(),
    val totalRecurringCount: Int = 0,
    val todayTransactions: List<TransactionRecord> = emptyList(),
    val totalTransactionCount: Int = 0,
) {
    val hasAccounts: Boolean
        get() = totalAccountCount > 0

    val hasAssets: Boolean
        get() = totalAssetCount > 0

    val hasLiabilities: Boolean
        get() = totalLiabilityCount > 0

    val hasDebtsReceivables: Boolean
        get() = totalDebtCount > 0

    val hasRecurringBills: Boolean
        get() = totalRecurringCount > 0
}

private data class HomeBaseSnapshot(
    val accountEntries: List<HomeAccountEntry>,
    val totalAccountCount: Int,
    val assetEntries: List<HomeAssetEntry>,
    val totalAssetCount: Int,
    val liabilityEntries: List<HomeLiabilityEntry>,
    val totalLiabilityCount: Int,
    val debtEntries: List<HomeDebtEntry>,
    val totalDebtCount: Int,
    val todayTransactions: List<TransactionRecord>,
    val totalTransactionCount: Int,
    val rawNetWorthHistory: List<NetWorthPoint>,
)

class HomeViewModel(
    accountsRepository: AccountsRepository,
    transactionsRepository: TransactionsRepository,
    assetsRepository: AssetsRepository,
    liabilitiesRepository: LiabilitiesRepository,
    debtsRepository: DebtsRepository,
    private val recurringRepository: RecurringRepository,
) : ViewModel() {

    init {
        viewModelScope.launch {
            recurringRepository.processDueAutoPay()
        }
    }

    private val isBalanceVisible = MutableStateFlow(true)
    private val selectedNetWorthRange = MutableStateFlow(NetWorthRange.ONE_MONTH)
    private val selectedCashFlowFilter = MutableStateFlow<PeriodDateFilter>(
        PeriodDateFilter.Month(YearMonth.now()),
    )

    private val transactionsFlow = transactionsRepository.observeTransactions()

    private val recurringSummaryFlow = recurringRepository.observeRecurringRules()
        .flowOn(Dispatchers.Default)

    private val baseSnapshotFlow = combine(
        accountsRepository.observeAccountsOverview(),
        transactionsFlow,
        assetsRepository.observeAssets(),
        liabilitiesRepository.observeLiabilities(),
        debtsRepository.observeDebts(),
    ) { overview, transactions, assets, liabilities, debts ->
        val today = LocalDate.now()
        val zoneId = ZoneId.systemDefault()
        val allAccounts = overview.allAccounts()
        val topAssets = assets
            .sortedByDescending(Asset::currentValue)
            .take(MAX_HOME_ASSET_ROWS)
            .map { asset ->
                HomeAssetEntry(
                    id = asset.id,
                    name = asset.name,
                    category = asset.category,
                    currentValue = asset.currentValue,
                    includeInNetWorth = asset.includeInNetWorth,
                )
            }
        val activeLiabilities = liabilities.filter { it.currentBalance > BigDecimal.ZERO }
        val topLiabilities = activeLiabilities
            .sortedByDescending(Liability::currentBalance)
            .take(MAX_HOME_LIABILITY_ROWS)
            .map { liability ->
                HomeLiabilityEntry(
                    id = liability.id,
                    name = liability.name,
                    category = liability.category,
                    currentBalance = liability.currentBalance,
                    interestRateApr = liability.interestRateApr,
                    includeInNetWorth = liability.includeInNetWorth,
                )
            }
        val openDebts = debts.filter { (it.status == DebtStatus.OPEN) && (it.remainingAmount > BigDecimal.ZERO) }
        val topDebts = openDebts
            .map { debt ->
                val daysUntilDue = debt.dueDate(zoneId)?.let { ChronoUnit.DAYS.between(today, it) }
                HomeDebtEntry(
                    id = debt.id,
                    direction = debt.direction,
                    counterpartyName = debt.counterpartyName,
                    title = debt.title,
                    remainingAmount = debt.remainingAmount,
                    daysUntilDue = daysUntilDue,
                    includeInNetWorth = debt.includeInNetWorth,
                )
            }
            .sortedWith(
                compareBy<HomeDebtEntry> { it.daysUntilDue ?: Long.MAX_VALUE }
                    .thenByDescending { it.remainingAmount },
            )
            .take(MAX_HOME_DEBT_ROWS)
        HomeBaseSnapshot(
            accountEntries = overview.toHomeAccountEntries(),
            totalAccountCount = allAccounts.size,
            assetEntries = topAssets,
            totalAssetCount = assets.size,
            liabilityEntries = topLiabilities,
            totalLiabilityCount = liabilities.size,
            debtEntries = topDebts,
            totalDebtCount = debts.size,
            todayTransactions = transactions.filter { tx -> tx.localDate(zoneId) == today },
            totalTransactionCount = transactions.size,
            rawNetWorthHistory = buildNetWorthHistory(
                accounts = allAccounts,
                transactions = transactions,
                includedAssets = assets,
                includedLiabilities = liabilities,
                includedDebts = debts,
                today = today,
                zoneId = zoneId,
            ),
        )
    }.flowOn(Dispatchers.Default)

    private val preparedNetWorthFlow = combine(
        baseSnapshotFlow,
        selectedNetWorthRange,
    ) { base, range ->
        Triple(base, range, prepareNetWorthSeries(rawPoints = base.rawNetWorthHistory, range = range))
    }.flowOn(Dispatchers.Default)

    private val cashFlowSummaryFlow = combine(
        transactionsFlow,
        selectedCashFlowFilter,
    ) { transactions, filter ->
        summarizeCashFlowFromTransactions(
            transactions = transactions,
            filter = filter,
            referenceDate = LocalDate.now(),
            zoneId = ZoneId.systemDefault(),
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<HomeUiState> = combine(
        preparedNetWorthFlow,
        cashFlowSummaryFlow,
        recurringSummaryFlow,
        isBalanceVisible,
    ) { netWorthTriple, cashFlowSummary, recurringRules, balanceVisible ->
        val base = netWorthTriple.first
        val netWorthRange = netWorthTriple.second
        val netWorthSeries = netWorthTriple.third
        val today = LocalDate.now()
        val zoneId = ZoneId.systemDefault()
        val activeRecurring = recurringRules.filter { it.status == RecurringStatus.ACTIVE }
        val topRecurring = activeRecurring
            .map { rule ->
                val dueDate = rule.nextDueDate(zoneId)
                HomeRecurringEntry(
                    id = rule.id,
                    kind = rule.kind,
                    title = rule.title,
                    amount = rule.amount,
                    nextDueDate = dueDate,
                    daysUntilDue = ChronoUnit.DAYS.between(today, dueDate),
                    autoPay = rule.autoPay,
                )
            }
            .sortedWith(
                compareBy<HomeRecurringEntry> { it.daysUntilDue }
                    .thenByDescending { it.amount },
            )
            .take(MAX_HOME_RECURRING_ROWS)
        HomeUiState(
            isLoading = false,
            isBalanceVisible = balanceVisible,
            selectedNetWorthRange = netWorthRange,
            netWorthSeries = netWorthSeries,
            expenseIncomeSummary = cashFlowSummary,
            accountEntries = base.accountEntries,
            totalAccountCount = base.totalAccountCount,
            assetEntries = base.assetEntries,
            totalAssetCount = base.totalAssetCount,
            liabilityEntries = base.liabilityEntries,
            totalLiabilityCount = base.totalLiabilityCount,
            debtEntries = base.debtEntries,
            totalDebtCount = base.totalDebtCount,
            recurringEntries = topRecurring,
            totalRecurringCount = activeRecurring.size,
            todayTransactions = base.todayTransactions,
            totalTransactionCount = base.totalTransactionCount,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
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
        val Factory: ViewModelProvider.Factory = chremaViewModelFactory { container ->
            HomeViewModel(
                accountsRepository = container.accountsRepository,
                transactionsRepository = container.transactionsRepository,
                assetsRepository = container.assetsRepository,
                liabilitiesRepository = container.liabilitiesRepository,
                debtsRepository = container.debtsRepository,
                recurringRepository = container.recurringRepository,
            )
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

internal fun summarizeCashFlowFromTransactions(
    transactions: List<TransactionRecord>,
    filter: PeriodDateFilter,
    referenceDate: LocalDate,
    zoneId: ZoneId = ZoneId.systemDefault(),
): ExpenseIncomeSummary {
    var totalExpense = BigDecimal.ZERO
    var totalIncome = BigDecimal.ZERO
    for (i in transactions.indices) {
        val tx = transactions[i]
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
