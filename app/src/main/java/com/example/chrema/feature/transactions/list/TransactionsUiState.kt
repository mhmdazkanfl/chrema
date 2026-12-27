package com.example.chrema.feature.transactions.list

import androidx.compose.runtime.Immutable
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.DeletedTransactionSnapshot
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.feature.transactions.filter.TransactionFilterState
import com.example.chrema.feature.transactions.filter.TransactionSortField
import com.example.chrema.ui.components.TransactionRowSubtitleMode
import java.math.BigDecimal
import java.time.LocalDate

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
sealed interface TransactionsListItem {
    val key: String

    data class DayHeader(
        val date: LocalDate,
        val netFlow: BigDecimal,
    ) : TransactionsListItem {
        override val key: String = "day_header_$date"
    }

    data class RowItem(
        val transaction: TransactionRecord,
        val indexInGroup: Int,
        val groupSize: Int,
        val isLastSection: Boolean,
        val subtitleMode: TransactionRowSubtitleMode,
        override val key: String,
    ) : TransactionsListItem
}

@Immutable
data class TransactionsUiState(
    val isLoading: Boolean = true,
    val referenceDate: LocalDate = LocalDate.now(),
    val accounts: List<Account> = emptyList(),
    val categories: List<TransactionCategory> = emptyList(),
    val selectedAccounts: List<Account> = emptyList(),
    val selectedCategories: List<TransactionCategory> = emptyList(),
    val hasAnyTransactions: Boolean = false,
    val filterState: TransactionFilterState = TransactionFilterState(),
    val periodTransactions: List<TransactionRecord> = emptyList(),
    val summary: TransactionPeriodSummary = TransactionPeriodSummary(),
    val listItems: List<TransactionsListItem> = emptyList(),
    val pendingUndoDelete: DeletedTransactionSnapshot? = null,
) {
    val hasAccounts: Boolean
        get() = accounts.isNotEmpty()

    val isAmountSortActive: Boolean
        get() = filterState.sortField == TransactionSortField.AMOUNT
}
