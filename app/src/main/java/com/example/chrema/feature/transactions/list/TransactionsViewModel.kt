package com.example.chrema.feature.transactions.list

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.DeletedTransactionSnapshot
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import com.example.chrema.data.repository.localDate
import com.example.chrema.feature.transactions.filter.TransactionFilterState
import com.example.chrema.feature.transactions.filter.TransactionSortDirection
import com.example.chrema.feature.transactions.filter.TransactionSortField
import com.example.chrema.feature.transactions.filter.matchesSecondaryFilters
import com.example.chrema.feature.transactions.filter.pruneCategoriesForType
import com.example.chrema.ui.PeriodDateFilter
import com.example.chrema.ui.components.TransactionRowSubtitleMode
import com.example.chrema.ui.matches
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

private data class DatedTransaction(
    val record: TransactionRecord,
    val date: LocalDate,
)

class TransactionsViewModel(
    accountsRepository: AccountsRepository,
    private val transactionsRepository: TransactionsRepository,
) : ViewModel() {

    private val filterState = MutableStateFlow(TransactionFilterState())
    private val pendingUndoDelete = MutableStateFlow<DeletedTransactionSnapshot?>(null)

    val searchQueryState: TextFieldState = TextFieldState()

    init {
        @OptIn(FlowPreview::class)
        viewModelScope.launch {
            snapshotFlow { searchQueryState.text.toString() }
                .drop(1)
                .distinctUntilChanged()
                .debounce { query -> if (query.isBlank()) 0L else SEARCH_DEBOUNCE_MILLIS }
                .collect { query ->
                    filterState.update { current ->
                        if (current.searchQuery == query) current else current.copy(searchQuery = query)
                    }
                }
        }
    }

    private val evaluatedStateFlow: Flow<TransactionsUiState> = combine(
        accountsRepository.observeAllAccounts(),
        transactionsRepository.observeCategories(),
        transactionsRepository.observeTransactions(),
        filterState,
    ) { accounts, categories, allTransactions, filters ->
        val today = LocalDate.now()
        val zoneId = ZoneId.systemDefault()
        val accountIdSet = accounts.mapTo(HashSet(accounts.size)) { it.id }
        val categoryIdSet = categories.mapTo(HashSet(categories.size)) { it.id }

        val validAccountIds = filters.selectedAccountIds.filterTo(linkedSetOf()) { it in accountIdSet }
        val validCategoryIds = pruneCategoriesForType(
            selectedCategoryIds = filters.selectedCategoryIds.filterTo(linkedSetOf()) { it in categoryIdSet },
            selectedType = filters.selectedType,
            categories = categories,
        )
        val effectiveFilters = filters.copy(
            selectedAccountIds = validAccountIds,
            selectedCategoryIds = validCategoryIds,
        )
        val normalizedQuery = effectiveFilters.searchQuery.trim()

        val periodAndSearchDated = ArrayList<DatedTransaction>()
        for (tx in allTransactions) {
            val txDate = tx.localDate(zoneId)
            val matchesDate = effectiveFilters.dateFilter.matches(date = txDate, today = today)
            if (!matchesDate) continue
            val matchesQuery = normalizedQuery.isEmpty() ||
                tx.title.contains(normalizedQuery, ignoreCase = true) ||
                tx.note.contains(normalizedQuery, ignoreCase = true) ||
                tx.account.name.contains(normalizedQuery, ignoreCase = true) ||
                (tx.destinationAccount?.name?.contains(normalizedQuery, ignoreCase = true) == true) ||
                (tx.category?.name?.contains(normalizedQuery, ignoreCase = true) == true)
            if (matchesQuery) {
                periodAndSearchDated.add(DatedTransaction(record = tx, date = txDate))
            }
        }

        val filteredDated = periodAndSearchDated.filter { dated ->
            dated.record.matchesSecondaryFilters(
                selectedType = effectiveFilters.selectedType,
                selectedAccountIds = effectiveFilters.selectedAccountIds,
                selectedCategoryIds = effectiveFilters.selectedCategoryIds,
            )
        }

        val sortedDated = sortDatedTransactions(
            items = filteredDated,
            sortField = effectiveFilters.sortField,
            sortDirection = effectiveFilters.sortDirection,
        )

        var totalIncome = BigDecimal.ZERO
        var totalExpense = BigDecimal.ZERO
        var transferVolume = BigDecimal.ZERO
        for (dated in sortedDated) {
            val tx = dated.record
            when (tx.type) {
                TransactionType.INCOME -> totalIncome = totalIncome.add(tx.amount)
                TransactionType.EXPENSE -> totalExpense = totalExpense.add(tx.amount)
                TransactionType.TRANSFER -> transferVolume = transferVolume.add(tx.amount)
            }
        }

        val listItems = buildListItems(
            sortedDated = sortedDated,
            sortField = effectiveFilters.sortField,
        )

        TransactionsUiState(
            isLoading = false,
            referenceDate = today,
            accounts = accounts,
            categories = categories,
            selectedAccounts = accounts.filter { it.id in effectiveFilters.selectedAccountIds },
            selectedCategories = categories.filter { it.id in effectiveFilters.selectedCategoryIds },
            hasAnyTransactions = allTransactions.isNotEmpty(),
            filterState = effectiveFilters,
            periodTransactions = periodAndSearchDated.map { it.record },
            summary = TransactionPeriodSummary(
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                netFlow = totalIncome.subtract(totalExpense),
                transferVolume = transferVolume,
                transactionCount = sortedDated.size,
            ),
            listItems = listItems,
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<TransactionsUiState> = combine(
        evaluatedStateFlow,
        pendingUndoDelete,
    ) { evaluated, undoSnapshot ->
        evaluated.copy(pendingUndoDelete = undoSnapshot)
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = TransactionsUiState(),
    )

    fun onClearSearchQuery() {
        searchQueryState.clearText()
        filterState.update { current -> current.copy(searchQuery = "") }
    }

    fun onSelectType(type: TransactionType?) {
        val knownCategories = uiState.value.categories
        filterState.update { current ->
            val nextCategories = pruneCategoriesForType(
                selectedCategoryIds = current.selectedCategoryIds,
                selectedType = type,
                categories = knownCategories,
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
        val knownCategories = uiState.value.categories
        filterState.update { current ->
            val prunedCategories = pruneCategoriesForType(
                selectedCategoryIds = selectedCategoryIds,
                selectedType = selectedType,
                categories = knownCategories,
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
        private const val SEARCH_DEBOUNCE_MILLIS = 300L

        val Factory: ViewModelProvider.Factory = chremaViewModelFactory { container ->
            TransactionsViewModel(
                accountsRepository = container.accountsRepository,
                transactionsRepository = container.transactionsRepository,
            )
        }
    }
}

private fun sortDatedTransactions(
    items: List<DatedTransaction>,
    sortField: TransactionSortField,
    sortDirection: TransactionSortDirection,
): List<DatedTransaction> = when (sortField) {
    TransactionSortField.DATE -> when (sortDirection) {
        TransactionSortDirection.DESCENDING -> items.sortedWith(
            compareByDescending<DatedTransaction> { it.record.occurredAt }
                .thenByDescending { it.record.id },
        )

        TransactionSortDirection.ASCENDING -> items.sortedWith(
            compareBy<DatedTransaction> { it.record.occurredAt }
                .thenBy { it.record.id },
        )
    }

    TransactionSortField.AMOUNT -> when (sortDirection) {
        TransactionSortDirection.DESCENDING -> items.sortedWith(
            compareByDescending<DatedTransaction> { it.record.amount }
                .thenByDescending { it.record.occurredAt },
        )

        TransactionSortDirection.ASCENDING -> items.sortedWith(
            compareBy<DatedTransaction> { it.record.amount }
                .thenByDescending { it.record.occurredAt },
        )
    }
}

private fun buildListItems(
    sortedDated: List<DatedTransaction>,
    sortField: TransactionSortField,
): List<TransactionsListItem> {
    if (sortedDated.isEmpty()) return emptyList()

    if (sortField == TransactionSortField.AMOUNT) {
        return sortedDated.mapIndexed { index, dated ->
            TransactionsListItem.RowItem(
                transaction = dated.record,
                indexInGroup = index,
                groupSize = sortedDated.size,
                isLastSection = true,
                subtitleMode = TransactionRowSubtitleMode.DATE_AND_ACCOUNT,
                key = "flat_tx_${dated.record.id}",
            )
        }
    }

    val grouped = LinkedHashMap<LocalDate, MutableList<TransactionRecord>>()
    for (dated in sortedDated) {
        grouped.getOrPut(dated.date) { mutableListOf() }.add(dated.record)
    }

    val entries = grouped.entries.toList()
    return buildList(sortedDated.size + entries.size) {
        entries.forEachIndexed { groupIndex, (date, items) ->
            val dayNet = items.fold(BigDecimal.ZERO) { acc, tx ->
                when (tx.type) {
                    TransactionType.INCOME -> acc.add(tx.amount)
                    TransactionType.EXPENSE -> acc.subtract(tx.amount)
                    TransactionType.TRANSFER -> acc
                }
            }
            add(TransactionsListItem.DayHeader(date = date, netFlow = dayNet))
            val isLastGroup = groupIndex == entries.lastIndex
            items.forEachIndexed { index, tx ->
                add(
                    TransactionsListItem.RowItem(
                        transaction = tx,
                        indexInGroup = index,
                        groupSize = items.size,
                        isLastSection = isLastGroup,
                        subtitleMode = TransactionRowSubtitleMode.ACCOUNT,
                        key = "tx_${tx.id}",
                    ),
                )
            }
        }
    }
}
