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
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.matches
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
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
    val periodTransactions: List<TransactionRecord> = emptyList(),
    val summary: TransactionPeriodSummary = TransactionPeriodSummary(),
    val dayGroups: List<TransactionDayGroup> = emptyList(),
    val flatTransactions: List<TransactionRecord> = emptyList(),
    val pendingUndoDelete: DeletedTransactionSnapshot? = null,
) {
    val hasAccounts: Boolean
        get() = accounts.isNotEmpty()

    val isAmountSortActive: Boolean
        get() = filterState.sortField == TransactionSortField.AMOUNT

    val selectedAccounts: List<Account>
        get() = accounts.filter { (id) -> id in filterState.selectedAccountIds }

    val selectedCategories: List<TransactionCategory>
        get() = categories.filter { (id) -> id in filterState.selectedCategoryIds }
}

class TransactionsViewModel(
    accountsRepository: AccountsRepository,
    private val transactionsRepository: TransactionsRepository,
) : ViewModel() {

    private val filterState = MutableStateFlow(TransactionFilterState())
    private val pendingUndoDelete = MutableStateFlow<DeletedTransactionSnapshot?>(null)
    private var latestCategories: List<TransactionCategory> = emptyList()

    val searchQueryState: TextFieldState = TextFieldState()

    init {
        @OptIn(FlowPreview::class)
        viewModelScope.launch {
            snapshotFlow { searchQueryState.text.toString() }
                .drop(1)
                .distinctUntilChanged()
                .debounce { query ->
                    if (query.isBlank()) 0L else SEARCH_DEBOUNCE_MILLIS
                }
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
        latestCategories = categories
        val today = LocalDate.now()
        val zoneId = ZoneId.systemDefault()
        val validAccountIds = filters.selectedAccountIds.filterTo(linkedSetOf()) { selectedId ->
            accounts.any { it.id == selectedId }
        }
        val validCategoryIds = pruneCategoriesForType(
            selectedCategoryIds = filters.selectedCategoryIds.filterTo(linkedSetOf()) { selectedId ->
                categories.any { it.id == selectedId }
            },
            selectedType = filters.selectedType,
            categories = categories,
        )
        val effectiveFilters = filters.copy(
            selectedAccountIds = validAccountIds,
            selectedCategoryIds = validCategoryIds,
        )

        val normalizedQuery = effectiveFilters.searchQuery.trim()
        val periodAndSearchFiltered = allTransactions.filter { tx ->
            val txDate = tx.localDate(zoneId)
            val matchesDate = effectiveFilters.dateFilter.matches(date = txDate, today = today)
            val matchesQuery = normalizedQuery.isEmpty() ||
                tx.title.contains(normalizedQuery, ignoreCase = true) ||
                tx.note.contains(normalizedQuery, ignoreCase = true) ||
                tx.account.name.contains(normalizedQuery, ignoreCase = true) ||
                (tx.destinationAccount?.name?.contains(normalizedQuery, ignoreCase = true) == true) ||
                (tx.category?.name?.contains(normalizedQuery, ignoreCase = true) == true)

            matchesDate && matchesQuery
        }

        val filtered = periodAndSearchFiltered.filter { tx ->
            tx.matchesSecondaryFilters(
                selectedType = effectiveFilters.selectedType,
                selectedAccountIds = effectiveFilters.selectedAccountIds,
                selectedCategoryIds = effectiveFilters.selectedCategoryIds,
            )
        }

        val sorted = when (effectiveFilters.sortField) {
            TransactionSortField.DATE -> when (effectiveFilters.sortDirection) {
                TransactionSortDirection.DESCENDING -> filtered.sortedWith(
                    compareByDescending<TransactionRecord> { it.occurredAt }
                        .thenByDescending { it.id },
                )

                TransactionSortDirection.ASCENDING -> filtered.sortedWith(
                    compareBy<TransactionRecord> { it.occurredAt }
                        .thenBy { it.id },
                )
            }

            TransactionSortField.AMOUNT -> when (effectiveFilters.sortDirection) {
                TransactionSortDirection.DESCENDING -> filtered.sortedWith(
                    compareByDescending<TransactionRecord> { it.amount }
                        .thenByDescending { it.occurredAt },
                )

                TransactionSortDirection.ASCENDING -> filtered.sortedWith(
                    compareBy<TransactionRecord> { it.amount }
                        .thenByDescending { it.occurredAt },
                )
            }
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

        val dayGroups = if (effectiveFilters.sortField == TransactionSortField.DATE) {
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
            periodTransactions = periodAndSearchFiltered,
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
            val nextCategories = pruneCategoriesForType(
                selectedCategoryIds = current.selectedCategoryIds,
                selectedType = type,
                categories = latestCategories,
            )
            current.copy(
                selectedType = type,
                selectedCategoryIds = nextCategories,
            )
        }
    }

    fun onApplyFilters(
        selectedType: TransactionType?,
        selectedAccountIds: Set<Long>,
        selectedCategoryIds: Set<Long>,
    ) {
        filterState.update { current ->
            val prunedCategories = pruneCategoriesForType(
                selectedCategoryIds = selectedCategoryIds,
                selectedType = selectedType,
                categories = latestCategories,
            )
            current.copy(
                selectedType = selectedType,
                selectedAccountIds = selectedAccountIds,
                selectedCategoryIds = prunedCategories,
            )
        }
    }

    fun onRemoveAccountFilter(accountId: Long) {
        filterState.update { current ->
            current.copy(selectedAccountIds = current.selectedAccountIds - accountId)
        }
    }

    fun onRemoveCategoryFilter(categoryId: Long) {
        filterState.update { current ->
            current.copy(selectedCategoryIds = current.selectedCategoryIds - categoryId)
        }
    }

    fun onClearSheetFilters() {
        filterState.update { current ->
            current.copy(
                selectedType = null,
                selectedAccountIds = emptySet(),
                selectedCategoryIds = emptySet(),
            )
        }
    }

    fun onSelectDateFilter(dateFilter: PeriodDateFilter) {
        filterState.update { current -> current.copy(dateFilter = dateFilter) }
    }

    fun onStepMonth(deltaMonths: Long) {
        filterState.update { current ->
            val baseMonth = when (val filter = current.dateFilter) {
                is PeriodDateFilter.Month -> filter.yearMonth
                else -> YearMonth.now()
            }
            current.copy(dateFilter = PeriodDateFilter.Month(baseMonth.plusMonths(deltaMonths)))
        }
    }

    fun onSelectSortField(field: TransactionSortField) {
        filterState.update { current ->
            if (current.sortField == field) {
                current
            } else {
                current.copy(
                    sortField = field,
                    sortDirection = field.defaultDirection,
                )
            }
        }
    }

    fun onToggleSortDirection() {
        filterState.update { current ->
            current.copy(sortDirection = current.sortDirection.toggled())
        }
    }

    fun onResetSecondaryFilters() {
        searchQueryState.clearText()
        filterState.update { current ->
            current.copy(
                searchQuery = "",
                selectedType = null,
                selectedAccountIds = emptySet(),
                selectedCategoryIds = emptySet(),
                sortField = TransactionSortField.DATE,
                sortDirection = TransactionSortDirection.DESCENDING,
            )
        }
    }

    fun onViewAllTime() {
        searchQueryState.clearText()
        filterState.update { current ->
            current.copy(
                searchQuery = "",
                selectedType = null,
                selectedAccountIds = emptySet(),
                selectedCategoryIds = emptySet(),
                dateFilter = PeriodDateFilter.AllTime,
                sortField = TransactionSortField.DATE,
                sortDirection = TransactionSortDirection.DESCENDING,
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
        private const val SEARCH_DEBOUNCE_MILLIS = 300L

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
