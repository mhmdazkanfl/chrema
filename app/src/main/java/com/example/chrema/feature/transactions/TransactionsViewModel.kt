package com.example.chrema.feature.transactions

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chrema.ChremaApplication
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.DeletedTransactionSnapshot
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@Immutable
data class TransactionDayGroup(
    val date: LocalDate,
    val transactions: List<TransactionRecord>,
    val netFlow: BigDecimal,
)

@Immutable
data class TransactionPeriodSummary(
    val totalIncome: BigDecimal = BigDecimal.ZERO,
    val totalExpense: BigDecimal = BigDecimal.ZERO,
    val netFlow: BigDecimal = BigDecimal.ZERO,
    val transferVolume: BigDecimal = BigDecimal.ZERO,
    val transactionCount: Int = 0,
)

@Immutable
data class TransactionsUiState(
    val isLoading: Boolean = true,
    val accounts: List<Account> = emptyList(),
    val categories: List<TransactionCategory> = emptyList(),
    val hasAnyTransactions: Boolean = false,
    val filterState: TransactionFilterState = TransactionFilterState(),
    val summary: TransactionPeriodSummary = TransactionPeriodSummary(),
    val dayGroups: List<TransactionDayGroup> = emptyList(),
    val flatTransactions: List<TransactionRecord> = emptyList(),
    val pendingUndoDelete: DeletedTransactionSnapshot? = null,
) {
    val hasAccounts: Boolean
        get() = accounts.isNotEmpty()

    val isAmountSortActive: Boolean
        get() = (filterState.sortOrder == TransactionSortOrder.HIGHEST_AMOUNT) ||
            (filterState.sortOrder == TransactionSortOrder.LOWEST_AMOUNT)

    val selectedAccount: Account?
        get() = accounts.firstOrNull { (id) -> id == filterState.selectedAccountId }
}

class TransactionsViewModel(
    accountsRepository: AccountsRepository,
    private val transactionsRepository: TransactionsRepository,
) : ViewModel() {

    private val filterState = MutableStateFlow(TransactionFilterState())
    private val pendingUndoDelete = MutableStateFlow<DeletedTransactionSnapshot?>(null)

    val searchQueryState: TextFieldState = TextFieldState()

    init {
        viewModelScope.launch {
            snapshotFlow { searchQueryState.text.toString() }
                .drop(1)
                .collect { query ->
                    filterState.update { current ->
                        if (current.searchQuery == query) current else current.copy(searchQuery = query)
                    }
                }
        }
    }

    val uiState: StateFlow<TransactionsUiState> = combine(
        accountsRepository.observeAllAccounts(),
        transactionsRepository.observeCategories(),
        transactionsRepository.observeTransactions(),
        filterState,
        pendingUndoDelete,
    ) { accounts, categories, allTransactions, filters, undoSnapshot ->
        val today = LocalDate.now()
        val zoneId = ZoneId.systemDefault()
        val validAccountId = filters.selectedAccountId?.takeIf { selectedId ->
            accounts.any { it.id == selectedId }
        }
        val validCategoryIds = filters.selectedCategoryIds.filterTo(linkedSetOf()) { selectedId ->
            categories.any { it.id == selectedId }
        }
        val effectiveFilters = filters.copy(
            selectedAccountId = validAccountId,
            selectedCategoryIds = validCategoryIds,
        )

        val normalizedQuery = effectiveFilters.searchQuery.trim()
        val filtered = allTransactions.filter { tx ->
            val txDate = tx.localDate(zoneId)
            val matchesDate = effectiveFilters.dateFilter.matches(date = txDate, today = today)
            val matchesType = effectiveFilters.selectedType == null ||
                tx.type == effectiveFilters.selectedType
            val matchesAccount = effectiveFilters.selectedAccountId == null ||
                tx.account.id == effectiveFilters.selectedAccountId ||
                tx.destinationAccount?.id == effectiveFilters.selectedAccountId
            val matchesCategory = effectiveFilters.selectedCategoryIds.isEmpty() ||
                (tx.category != null && tx.category.id in effectiveFilters.selectedCategoryIds)
            val matchesQuery = normalizedQuery.isEmpty() ||
                tx.title.contains(normalizedQuery, ignoreCase = true) ||
                tx.note.contains(normalizedQuery, ignoreCase = true) ||
                tx.account.name.contains(normalizedQuery, ignoreCase = true) ||
                (tx.destinationAccount?.name?.contains(normalizedQuery, ignoreCase = true) == true) ||
                (tx.category?.name?.contains(normalizedQuery, ignoreCase = true) == true)

            matchesDate && matchesType && matchesAccount && matchesCategory && matchesQuery
        }

        val sorted = when (effectiveFilters.sortOrder) {
            TransactionSortOrder.NEWEST -> filtered.sortedWith(
                compareByDescending<TransactionRecord> { it.occurredAt }
                    .thenByDescending { it.id },
            )

            TransactionSortOrder.OLDEST -> filtered.sortedWith(
                compareBy<TransactionRecord> { it.occurredAt }
                    .thenBy { it.id },
            )

            TransactionSortOrder.HIGHEST_AMOUNT -> filtered.sortedWith(
                compareByDescending<TransactionRecord> { it.amount }
                    .thenByDescending { it.occurredAt },
            )

            TransactionSortOrder.LOWEST_AMOUNT -> filtered.sortedWith(
                compareBy<TransactionRecord> { it.amount }
                    .thenByDescending { it.occurredAt },
            )
        }

        var totalIncome = BigDecimal.ZERO
        var totalExpense = BigDecimal.ZERO
        var transferVolume = BigDecimal.ZERO
        for (tx in sorted) {
            when (tx.type) {
                TransactionType.INCOME -> totalIncome = totalIncome.add(tx.amount)
                TransactionType.EXPENSE -> totalExpense = totalExpense.add(tx.amount)
                TransactionType.TRANSFER -> transferVolume = transferVolume.add(tx.amount)
            }
        }

        val dayGroups = if (
            (effectiveFilters.sortOrder == TransactionSortOrder.NEWEST) ||
            (effectiveFilters.sortOrder == TransactionSortOrder.OLDEST)
        ) {
            sorted
                .groupBy { tx -> tx.localDate(zoneId) }
                .map { (date, items) ->
                    val dayNet = items.fold(BigDecimal.ZERO) { acc, tx ->
                        when (tx.type) {
                            TransactionType.INCOME -> acc.add(tx.amount)
                            TransactionType.EXPENSE -> acc.subtract(tx.amount)
                            TransactionType.TRANSFER -> acc
                        }
                    }
                    TransactionDayGroup(
                        date = date,
                        transactions = items,
                        netFlow = dayNet,
                    )
                }
        } else {
            emptyList()
        }

        TransactionsUiState(
            isLoading = false,
            accounts = accounts,
            categories = categories,
            hasAnyTransactions = allTransactions.isNotEmpty(),
            filterState = effectiveFilters,
            summary = TransactionPeriodSummary(
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                netFlow = totalIncome.subtract(totalExpense),
                transferVolume = transferVolume,
                transactionCount = sorted.size,
            ),
            dayGroups = dayGroups,
            flatTransactions = sorted,
            pendingUndoDelete = undoSnapshot,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = TransactionsUiState(),
    )

    fun onClearSearchQuery() {
        searchQueryState.clearText()
        filterState.update { current -> current.copy(searchQuery = "") }
    }

    fun onSelectType(type: TransactionType?) {
        filterState.update { current ->
            val nextType = if (current.selectedType == type) null else type
            val nextCategories = if (nextType == TransactionType.TRANSFER) {
                emptySet()
            } else {
                current.selectedCategoryIds
            }
            current.copy(
                selectedType = nextType,
                selectedCategoryIds = nextCategories,
            )
        }
    }

    fun onSelectAccount(accountId: Long?) {
        filterState.update { current -> current.copy(selectedAccountId = accountId) }
    }

    fun onApplyCategories(categoryIds: Set<Long>) {
        filterState.update { current -> current.copy(selectedCategoryIds = categoryIds) }
    }

    fun onSelectDateFilter(dateFilter: TransactionDateFilter) {
        filterState.update { current -> current.copy(dateFilter = dateFilter) }
    }

    fun onStepMonth(deltaMonths: Long) {
        filterState.update { current ->
            val baseMonth = when (val filter = current.dateFilter) {
                is TransactionDateFilter.Month -> filter.yearMonth
                else -> YearMonth.now()
            }
            current.copy(dateFilter = TransactionDateFilter.Month(baseMonth.plusMonths(deltaMonths)))
        }
    }

    fun onSelectSortOrder(sortOrder: TransactionSortOrder) {
        filterState.update { current -> current.copy(sortOrder = sortOrder) }
    }

    fun onResetSecondaryFilters() {
        searchQueryState.clearText()
        filterState.update { current ->
            current.copy(
                searchQuery = "",
                selectedType = null,
                selectedAccountId = null,
                selectedCategoryIds = emptySet(),
                sortOrder = TransactionSortOrder.NEWEST,
            )
        }
    }

    fun onViewAllTime() {
        searchQueryState.clearText()
        filterState.update { current ->
            current.copy(
                searchQuery = "",
                selectedType = null,
                selectedAccountId = null,
                selectedCategoryIds = emptySet(),
                dateFilter = TransactionDateFilter.AllTime,
                sortOrder = TransactionSortOrder.NEWEST,
            )
        }
    }

    fun onDeleteTransaction(transactionId: Long) {
        viewModelScope.launch {
            transactionsRepository.deleteTransaction(transactionId)?.let { deleted ->
                pendingUndoDelete.value = deleted
            }
        }
    }

    fun onUndoDelete() {
        val snapshot = pendingUndoDelete.value ?: return
        pendingUndoDelete.value = null
        viewModelScope.launch {
            transactionsRepository.restoreTransaction(snapshot)
        }
    }

    fun onDismissUndoDelete() {
        pendingUndoDelete.value = null
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY],
                ) as ChremaApplication
                TransactionsViewModel(
                    accountsRepository = application.appContainer.accountsRepository,
                    transactionsRepository = application.appContainer.transactionsRepository,
                )
            }
        }
    }
}
