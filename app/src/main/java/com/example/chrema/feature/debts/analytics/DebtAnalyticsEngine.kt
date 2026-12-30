package com.example.chrema.feature.debts.analytics

import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.local.entity.DebtEntryType
import com.example.chrema.data.local.entity.DebtStatus
import com.example.chrema.data.repository.DebtRecord
import com.example.chrema.data.repository.dueDate
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val DUE_SOON_WINDOW_DAYS = 7L

internal fun calculateDebtsPortfolioAnalytics(
    debts: List<DebtRecord>,
    today: LocalDate,
    zoneId: ZoneId = ZoneId.systemDefault(),
): DebtsPortfolioAnalytics {
    if (debts.isEmpty()) {
        return DebtsPortfolioAnalytics(
            portfolio = DebtsPortfolioSummary(),
            summaries = emptyList(),
        )
    }

    val summaries = debts.map { debt ->
        buildDebtSummary(
            debt = debt,
            today = today,
            zoneId = zoneId,
        )
    }

    var totalReceivable = BigDecimal.ZERO
    var totalPayable = BigDecimal.ZERO
    var openReceivableCount = 0
    var openPayableCount = 0
    var settledCount = 0
    var forgivenCount = 0
    var overdueCount = 0
    var overdueAmount = BigDecimal.ZERO
    var dueSoonCount = 0
    var totalSettledAmount = BigDecimal.ZERO
    var totalTrackedOriginal = BigDecimal.ZERO
    var netWorthExcludedCount = 0
    var netWorthNetImpact = BigDecimal.ZERO

    val peopleMap = LinkedHashMap<String, MutablePersonAccumulator>()

    for (summary in summaries) {
        val debt = summary.debt
        if (debt.originalAmount > BigDecimal.ZERO) {
            totalTrackedOriginal = totalTrackedOriginal.add(debt.originalAmount)
            totalSettledAmount = totalSettledAmount.add(summary.settledAmount)
        }

        when {
            summary.isOpen -> {
                when (debt.direction) {
                    DebtDirection.RECEIVABLE -> {
                        totalReceivable = totalReceivable.add(debt.remainingAmount)
                        openReceivableCount++
                    }
                    DebtDirection.PAYABLE -> {
                        totalPayable = totalPayable.add(debt.remainingAmount)
                        openPayableCount++
                    }
                }

                if (debt.includeInNetWorth) {
                    netWorthNetImpact = netWorthNetImpact.add(summary.signedRemaining)
                } else {
                    netWorthExcludedCount++
                }

                if (summary.isOverdue) {
                    overdueCount++
                    overdueAmount = overdueAmount.add(debt.remainingAmount)
                } else if ((summary.dueUrgency == DebtDueUrgency.DUE_TODAY) ||
                    (summary.dueUrgency == DebtDueUrgency.DUE_SOON)
                ) {
                    dueSoonCount++
                }

                val key = normalizeCounterpartyKey(debt.counterpartyName)
                val acc = peopleMap.getOrPut(key) {
                    MutablePersonAccumulator(
                        normalizedKey = key,
                        displayName = debt.counterpartyName.trim().ifBlank { "?" },
                    )
                }
                acc.openCount++
                if (debt.direction == DebtDirection.RECEIVABLE) {
                    acc.receivableTotal = acc.receivableTotal.add(debt.remainingAmount)
                } else {
                    acc.payableTotal = acc.payableTotal.add(debt.remainingAmount)
                }
                if (summary.isOverdue) {
                    acc.overdueCount++
                }
            }
            debt.status == DebtStatus.FORGIVEN -> forgivenCount++
            else -> settledCount++
        }
    }

    val nextDueSummary = summaries
        .asSequence()
        .filter { it.isOpen && (it.dueDate != null) }
        .sortedWith(
            compareBy<DebtSummary>(
                { it.daysUntilDue ?: Long.MAX_VALUE },
                { it.debt.remainingAmount.negate() },
            ),
        )
        .firstOrNull()

    val overallProgress = if (totalTrackedOriginal > BigDecimal.ZERO) {
        totalSettledAmount
            .divide(totalTrackedOriginal, 4, RoundingMode.HALF_UP)
            .toFloat()
            .coerceIn(0f, 1f)
    } else {
        null
    }

    val peopleSummaries = peopleMap.values
        .map { acc ->
            val net = acc.receivableTotal.subtract(acc.payableTotal)
            CounterpartyNetSummary(
                normalizedKey = acc.normalizedKey,
                displayName = acc.displayName,
                openCount = acc.openCount,
                receivableTotal = acc.receivableTotal,
                payableTotal = acc.payableTotal,
                netAmount = net,
                overdueCount = acc.overdueCount,
            )
        }
        .sortedWith(
            compareByDescending<CounterpartyNetSummary> { it.overdueCount > 0 }
                .thenByDescending { it.netAmount.abs() }
                .thenBy { it.displayName.lowercase(Locale.ROOT) },
        )

    val portfolio = DebtsPortfolioSummary(
        totalReceivable = totalReceivable,
        totalPayable = totalPayable,
        netPosition = totalReceivable.subtract(totalPayable),
        openReceivableCount = openReceivableCount,
        openPayableCount = openPayableCount,
        totalCount = summaries.size,
        openCount = openReceivableCount + openPayableCount,
        settledCount = settledCount,
        forgivenCount = forgivenCount,
        overdueCount = overdueCount,
        overdueAmount = overdueAmount,
        dueSoonCount = dueSoonCount,
        nextDueSummary = nextDueSummary,
        overallSettlementProgress = overallProgress,
        totalSettledAmount = totalSettledAmount,
        totalTrackedOriginal = totalTrackedOriginal,
        netWorthExcludedCount = netWorthExcludedCount,
        netWorthNetImpact = netWorthNetImpact,
        peopleSummaries = peopleSummaries,
    )

    return DebtsPortfolioAnalytics(
        portfolio = portfolio,
        summaries = summaries,
    )
}

internal fun buildDebtSummary(
    debt: DebtRecord,
    today: LocalDate,
    zoneId: ZoneId = ZoneId.systemDefault(),
): DebtSummary {
    val isOpen = (debt.status == DebtStatus.OPEN) && (debt.remainingAmount > BigDecimal.ZERO)
    var settledFromEntries = BigDecimal.ZERO
    var forgivenFromEntries = BigDecimal.ZERO
    for (entry in debt.entries) {
        when (entry.entryType) {
            DebtEntryType.SETTLEMENT -> settledFromEntries = settledFromEntries.add(entry.amount)
            DebtEntryType.FORGIVEN -> forgivenFromEntries = forgivenFromEntries.add(entry.amount)
            else -> Unit
        }
    }

    val effectiveSettled = if (debt.status == DebtStatus.FORGIVEN) {
        settledFromEntries.coerceAtLeast(BigDecimal.ZERO)
    } else {
        debt.originalAmount
            .subtract(debt.remainingAmount)
            .coerceAtLeast(settledFromEntries)
            .coerceAtLeast(BigDecimal.ZERO)
    }

    val progress = when {
        debt.status == DebtStatus.SETTLED -> 1f
        debt.status == DebtStatus.FORGIVEN -> 1f
        debt.originalAmount > BigDecimal.ZERO -> {
            debt.originalAmount
                .subtract(debt.remainingAmount)
                .coerceAtLeast(BigDecimal.ZERO)
                .divide(debt.originalAmount, 4, RoundingMode.HALF_UP)
                .toFloat()
                .coerceIn(0f, 1f)
        }
        else -> 0f
    }

    val dueDate = debt.dueDate(zoneId)
    val daysUntilDue = dueDate?.let { ChronoUnit.DAYS.between(today, it) }
    val urgency = when {
        !isOpen -> DebtDueUrgency.CLOSED
        daysUntilDue == null -> DebtDueUrgency.NO_DUE_DATE
        daysUntilDue < 0L -> DebtDueUrgency.OVERDUE
        daysUntilDue == 0L -> DebtDueUrgency.DUE_TODAY
        daysUntilDue <= DUE_SOON_WINDOW_DAYS -> DebtDueUrgency.DUE_SOON
        else -> DebtDueUrgency.UPCOMING
    }

    val signedRemaining = when {
        !isOpen -> BigDecimal.ZERO
        debt.direction == DebtDirection.RECEIVABLE -> debt.remainingAmount
        else -> debt.remainingAmount.negate()
    }

    return DebtSummary(
        debt = debt,
        settledAmount = effectiveSettled,
        forgivenAmount = forgivenFromEntries,
        settlementProgress = progress,
        dueDate = dueDate,
        daysUntilDue = daysUntilDue,
        dueUrgency = urgency,
        signedRemaining = signedRemaining,
    )
}

internal fun sortDebtSummaries(
    items: List<DebtSummary>,
    field: DebtSortField,
    direction: DebtSortDirection,
): List<DebtSummary> {
    if (items.size <= 1) return items
    val ascending = direction == DebtSortDirection.ASCENDING

    return when (field) {
        DebtSortField.DUE_DATE -> items.sortedWith(
            compareBy<DebtSummary> { !it.isOpen }
                .thenBy { summary ->
                    val days = summary.daysUntilDue
                    when {
                        days == null -> if (ascending) Long.MAX_VALUE else Long.MIN_VALUE
                        ascending -> days
                        else -> -days
                    }
                }
                .thenByDescending { it.debt.remainingAmount }
                .thenBy { it.debt.counterpartyName.lowercase(Locale.ROOT) },
        )

        DebtSortField.AMOUNT -> items.sortedWith(
            compareBy<DebtSummary> { !it.isOpen }
                .thenComparator { a, b ->
                    val aVal = if (a.isOpen) a.debt.remainingAmount else a.debt.originalAmount
                    val bVal = if (b.isOpen) b.debt.remainingAmount else b.debt.originalAmount
                    if (ascending) aVal.compareTo(bVal) else bVal.compareTo(aVal)
                }
                .thenBy { it.debt.counterpartyName.lowercase(Locale.ROOT) },
        )

        DebtSortField.COUNTERPARTY -> items.sortedWith(
            compareBy<DebtSummary> { !it.isOpen }
                .thenComparator { a, b ->
                    val cmp = a.debt.counterpartyName.lowercase(Locale.ROOT)
                        .compareTo(b.debt.counterpartyName.lowercase(Locale.ROOT))
                    if (ascending) cmp else -cmp
                }
                .thenByDescending { it.debt.remainingAmount },
        )

        DebtSortField.PROGRESS -> items.sortedWith(
            compareBy<DebtSummary> { !it.isOpen }
                .thenComparator { a, b ->
                    val cmp = a.settlementProgress.compareTo(b.settlementProgress)
                    if (ascending) cmp else -cmp
                }
                .thenByDescending { it.debt.remainingAmount },
        )

        DebtSortField.RECENT -> items.sortedWith(
            compareBy<DebtSummary> { !it.isOpen }
                .thenComparator { a, b ->
                    val cmp = a.debt.updatedAt.compareTo(b.debt.updatedAt)
                    if (ascending) cmp else -cmp
                }
                .thenByDescending { it.debt.id },
        )
    }
}

internal fun normalizeCounterpartyKey(name: String): String =
    name.trim().lowercase(Locale.ROOT)

private class MutablePersonAccumulator(
    val normalizedKey: String,
    val displayName: String,
    var openCount: Int = 0,
    var receivableTotal: BigDecimal = BigDecimal.ZERO,
    var payableTotal: BigDecimal = BigDecimal.ZERO,
    var overdueCount: Int = 0,
)
