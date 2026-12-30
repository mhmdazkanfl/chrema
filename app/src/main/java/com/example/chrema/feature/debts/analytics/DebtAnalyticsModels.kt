package com.example.chrema.feature.debts.analytics

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.DebtStatus
import com.example.chrema.data.repository.DebtRecord
import java.math.BigDecimal
import java.time.LocalDate

enum class DebtDirectionFilter {
    ALL,
    RECEIVABLE,
    PAYABLE,
}

enum class DebtStatusFilter {
    OPEN,
    OVERDUE,
    SETTLED,
    ALL,
}

enum class DebtSortDirection {
    ASCENDING,
    DESCENDING,
}

enum class DebtSortField(
    val defaultDirection: DebtSortDirection,
) {
    DUE_DATE(DebtSortDirection.ASCENDING),
    AMOUNT(DebtSortDirection.DESCENDING),
    COUNTERPARTY(DebtSortDirection.ASCENDING),
    PROGRESS(DebtSortDirection.DESCENDING),
    RECENT(DebtSortDirection.DESCENDING),
}

enum class DebtDueUrgency {
    OVERDUE,
    DUE_TODAY,
    DUE_SOON,
    UPCOMING,
    NO_DUE_DATE,
    CLOSED,
}

@Immutable
data class DebtSummary(
    val debt: DebtRecord,
    val settledAmount: BigDecimal,
    val forgivenAmount: BigDecimal,
    val settlementProgress: Float,
    val dueDate: LocalDate?,
    val daysUntilDue: Long?,
    val dueUrgency: DebtDueUrgency,
    val signedRemaining: BigDecimal,
) {
    val isOpen: Boolean
        get() = (debt.status == DebtStatus.OPEN) && (debt.remainingAmount > BigDecimal.ZERO)

    val isOverdue: Boolean
        get() = dueUrgency == DebtDueUrgency.OVERDUE
}

@Immutable
data class CounterpartyNetSummary(
    val normalizedKey: String,
    val displayName: String,
    val openCount: Int,
    val receivableTotal: BigDecimal,
    val payableTotal: BigDecimal,
    val netAmount: BigDecimal,
    val overdueCount: Int,
)

@Immutable
data class DebtsPortfolioSummary(
    val totalReceivable: BigDecimal = BigDecimal.ZERO,
    val totalPayable: BigDecimal = BigDecimal.ZERO,
    val netPosition: BigDecimal = BigDecimal.ZERO,
    val openReceivableCount: Int = 0,
    val openPayableCount: Int = 0,
    val totalCount: Int = 0,
    val openCount: Int = 0,
    val settledCount: Int = 0,
    val forgivenCount: Int = 0,
    val overdueCount: Int = 0,
    val overdueAmount: BigDecimal = BigDecimal.ZERO,
    val dueSoonCount: Int = 0,
    val nextDueSummary: DebtSummary? = null,
    val overallSettlementProgress: Float? = null,
    val totalSettledAmount: BigDecimal = BigDecimal.ZERO,
    val totalTrackedOriginal: BigDecimal = BigDecimal.ZERO,
    val netWorthExcludedCount: Int = 0,
    val netWorthNetImpact: BigDecimal = BigDecimal.ZERO,
    val peopleSummaries: List<CounterpartyNetSummary> = emptyList(),
) {
    val hasDebts: Boolean
        get() = totalCount > 0

    val closedCount: Int
        get() = settledCount + forgivenCount
}

@Immutable
data class DebtsPortfolioAnalytics(
    val portfolio: DebtsPortfolioSummary,
    val summaries: List<DebtSummary>,
)
