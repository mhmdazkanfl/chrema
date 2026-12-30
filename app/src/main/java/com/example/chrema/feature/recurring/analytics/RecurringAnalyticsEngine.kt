package com.example.chrema.feature.recurring.analytics

import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.local.entity.RecurringOccurrenceAction
import com.example.chrema.data.local.entity.RecurringStatus
import com.example.chrema.data.repository.RecurringRule
import com.example.chrema.data.repository.annualEquivalent
import com.example.chrema.data.repository.monthlyEquivalent
import com.example.chrema.data.repository.nextDueDate
import com.example.chrema.data.repository.processedDate
import com.example.chrema.data.repository.projectScheduledDatesInMonth
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private const val DUE_SOON_DAYS = 7L

fun buildRecurringRuleSummary(
    rule: RecurringRule,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): RecurringRuleSummary {
    val nextDue = rule.nextDueDate(zoneId)
    val daysUntilDue = ChronoUnit.DAYS.between(today, nextDue)
    val urgency = when {
        rule.status != RecurringStatus.ACTIVE -> RecurringDueUrgency.INACTIVE
        daysUntilDue < 0L -> RecurringDueUrgency.OVERDUE
        daysUntilDue == 0L -> RecurringDueUrgency.DUE_TODAY
        daysUntilDue <= DUE_SOON_DAYS -> RecurringDueUrgency.DUE_SOON
        else -> RecurringDueUrgency.UPCOMING
    }
    val monthly = monthlyEquivalent(
        amount = rule.amount,
        unit = rule.frequencyUnit,
        intervalCount = rule.intervalCount,
    )
    val annual = annualEquivalent(
        amount = rule.amount,
        unit = rule.frequencyUnit,
        intervalCount = rule.intervalCount,
    )
    val progress = rule.totalOccurrences?.takeIf { it > 0 }?.let { total ->
        (rule.completedOccurrences.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
    return RecurringRuleSummary(
        rule = rule,
        nextDueDate = nextDue,
        daysUntilDue = daysUntilDue,
        dueUrgency = urgency,
        monthlyAmount = monthly,
        annualAmount = annual,
        cycleProgress = progress,
    )
}

fun buildRecurringOverviewMetrics(
    summaries: List<RecurringRuleSummary>,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): RecurringOverviewMetrics {
    val currentMonth = YearMonth.from(today)
    var monthlyBills = BigDecimal.ZERO
    var activeBillsCount = 0
    var monthlySubs = BigDecimal.ZERO
    var activeSubsCount = 0
    var monthlyIncome = BigDecimal.ZERO
    var activeIncomeCount = 0
    var monthlyTransfers = BigDecimal.ZERO
    var activeTransfersCount = 0
    var annualOutflow = BigDecimal.ZERO

    var paidOutflowThisMonth = BigDecimal.ZERO
    var remainingOutflowThisMonth = BigDecimal.ZERO
    var overdueCount = 0
    var overdueTotal = BigDecimal.ZERO
    var dueSoonCount = 0
    var dueSoonTotal = BigDecimal.ZERO
    var activeCount = 0
    var pausedCount = 0
    var completedCount = 0

    for (i in summaries.indices) {
        val summary = summaries[i]
        val rule = summary.rule

        // Count actual paid outflows in the current month across all rules (even newly completed)
        if (rule.kind.isOutflow) {
            for (j in rule.occurrences.indices) {
                val occ = rule.occurrences[j]
                if ((occ.action == RecurringOccurrenceAction.PAID) ||
                    (occ.action == RecurringOccurrenceAction.AUTO_POSTED)
                ) {
                    if (YearMonth.from(occ.processedDate(zoneId)) == currentMonth) {
                        paidOutflowThisMonth = paidOutflowThisMonth.add(occ.amount)
                    }
                }
            }
        }

        when (rule.status) {
            RecurringStatus.PAUSED -> {
                pausedCount++
                continue
            }
            RecurringStatus.COMPLETED -> {
                completedCount++
                continue
            }
            RecurringStatus.ACTIVE -> {
                activeCount++
            }
        }

        when (rule.kind) {
            RecurringKind.BILL -> {
                monthlyBills = monthlyBills.add(summary.monthlyAmount)
                annualOutflow = annualOutflow.add(summary.annualAmount)
                activeBillsCount++
            }
            RecurringKind.SUBSCRIPTION -> {
                monthlySubs = monthlySubs.add(summary.monthlyAmount)
                annualOutflow = annualOutflow.add(summary.annualAmount)
                activeSubsCount++
            }
            RecurringKind.INCOME -> {
                monthlyIncome = monthlyIncome.add(summary.monthlyAmount)
                activeIncomeCount++
            }
            RecurringKind.TRANSFER -> {
                monthlyTransfers = monthlyTransfers.add(summary.monthlyAmount)
                activeTransfersCount++
            }
        }

        if (rule.kind.isOutflow) {
            // Remaining scheduled outflows this month (plus overdue items that still need payment)
            val scheduledThisMonth = projectScheduledDatesInMonth(
                rule = rule,
                yearMonth = currentMonth,
                zoneId = zoneId,
            )
            if (scheduledThisMonth.isNotEmpty()) {
                remainingOutflowThisMonth = remainingOutflowThisMonth.add(
                    rule.amount.multiply(BigDecimal.valueOf(scheduledThisMonth.size.toLong())),
                )
            } else if (summary.dueUrgency == RecurringDueUrgency.OVERDUE) {
                remainingOutflowThisMonth = remainingOutflowThisMonth.add(rule.amount)
            }
        }

        when (summary.dueUrgency) {
            RecurringDueUrgency.OVERDUE -> {
                overdueCount++
                if (rule.kind.isOutflow) {
                    overdueTotal = overdueTotal.add(rule.amount)
                }
            }
            RecurringDueUrgency.DUE_TODAY, RecurringDueUrgency.DUE_SOON -> {
                dueSoonCount++
                if (rule.kind.isOutflow) {
                    dueSoonTotal = dueSoonTotal.add(rule.amount)
                }
            }
            else -> Unit
        }
    }

    val monthlyOutflow = monthlyBills.add(monthlySubs)
    val totalThisMonth = paidOutflowThisMonth.add(remainingOutflowThisMonth)
    val monthProgress = if (totalThisMonth.compareTo(BigDecimal.ZERO) > 0) {
        paidOutflowThisMonth
            .divide(totalThisMonth, 4, RoundingMode.HALF_UP)
            .toFloat()
            .coerceIn(0f, 1f)
    } else {
        0f
    }

    return RecurringOverviewMetrics(
        monthlyOutflow = monthlyOutflow,
        annualOutflow = annualOutflow,
        monthlyBills = monthlyBills,
        activeBillsCount = activeBillsCount,
        monthlySubscriptions = monthlySubs,
        activeSubscriptionsCount = activeSubsCount,
        monthlyIncome = monthlyIncome,
        activeIncomeCount = activeIncomeCount,
        monthlyTransfers = monthlyTransfers,
        activeTransfersCount = activeTransfersCount,
        netMonthlyFlow = monthlyIncome.subtract(monthlyOutflow),
        currentMonth = currentMonth,
        currentMonthPaidOutflow = paidOutflowThisMonth,
        currentMonthRemainingOutflow = remainingOutflowThisMonth,
        currentMonthProgress = monthProgress,
        overdueCount = overdueCount,
        overdueTotal = overdueTotal,
        dueSoonCount = dueSoonCount,
        dueSoonTotal = dueSoonTotal,
        activeTotalCount = activeCount,
        pausedCount = pausedCount,
        completedCount = completedCount,
    )
}

fun filterAndSortRecurringSummaries(
    summaries: List<RecurringRuleSummary>,
    kindFilter: RecurringKindFilter,
    statusFilter: RecurringStatusFilter,
    sortField: RecurringSortField,
    sortDirection: RecurringSortDirection,
): List<RecurringRuleSummary> {
    val filtered = summaries.filter { summary ->
        val matchesKind = when (kindFilter) {
            RecurringKindFilter.ALL -> true
            RecurringKindFilter.BILL -> summary.rule.kind == RecurringKind.BILL
            RecurringKindFilter.SUBSCRIPTION -> summary.rule.kind == RecurringKind.SUBSCRIPTION
            RecurringKindFilter.INCOME -> summary.rule.kind == RecurringKind.INCOME
            RecurringKindFilter.TRANSFER -> summary.rule.kind == RecurringKind.TRANSFER
        }
        val matchesStatus = when (statusFilter) {
            RecurringStatusFilter.ACTIVE -> summary.rule.status == RecurringStatus.ACTIVE
            RecurringStatusFilter.PAUSED -> summary.rule.status == RecurringStatus.PAUSED
            RecurringStatusFilter.COMPLETED -> summary.rule.status == RecurringStatus.COMPLETED
            RecurringStatusFilter.ALL -> true
        }
        matchesKind && matchesStatus
    }

    val baseComparator: Comparator<RecurringRuleSummary> = when (sortField) {
        RecurringSortField.NEXT_DUE -> compareBy<RecurringRuleSummary>(
            { it.rule.status.ordinal },
            { it.nextDueDate },
            { it.rule.title.lowercase() },
        )
        RecurringSortField.MONTHLY_AMOUNT -> compareByDescending<RecurringRuleSummary>(
            { it.monthlyAmount },
        ).thenBy { it.rule.title.lowercase() }
        RecurringSortField.NAME -> compareBy<RecurringRuleSummary>(
            { it.rule.title.lowercase() },
            { it.nextDueDate },
        )
    }

    val finalComparator = when (sortField) {
        RecurringSortField.MONTHLY_AMOUNT -> {
            if (sortDirection == RecurringSortDirection.DESCENDING) {
                baseComparator
            } else {
                compareBy<RecurringRuleSummary> { it.monthlyAmount }.thenBy { it.rule.title.lowercase() }
            }
        }
        RecurringSortField.NEXT_DUE, RecurringSortField.NAME -> {
            if (sortDirection == RecurringSortDirection.ASCENDING) {
                baseComparator
            } else {
                baseComparator.reversed()
            }
        }
    }

    return filtered.sortedWith(finalComparator)
}

fun groupRecurringIntoTimelineSections(
    summaries: List<RecurringRuleSummary>,
    today: LocalDate = LocalDate.now(),
): List<RecurringTimelineSection> {
    val currentMonth = YearMonth.from(today)
    val buckets = linkedMapOf<RecurringTimelineSectionKind, MutableList<RecurringRuleSummary>>()
    for (sectionKind in RecurringTimelineSectionKind.entries) {
        buckets[sectionKind] = mutableListOf()
    }

    for (summary in summaries) {
        val sectionKind = when (summary.rule.status) {
            RecurringStatus.PAUSED -> RecurringTimelineSectionKind.PAUSED
            RecurringStatus.COMPLETED -> RecurringTimelineSectionKind.COMPLETED
            RecurringStatus.ACTIVE -> when {
                summary.daysUntilDue < 0L -> RecurringTimelineSectionKind.OVERDUE
                summary.daysUntilDue <= DUE_SOON_DAYS -> RecurringTimelineSectionKind.DUE_THIS_WEEK
                YearMonth.from(summary.nextDueDate) == currentMonth ->
                    RecurringTimelineSectionKind.LATER_THIS_MONTH
                else -> RecurringTimelineSectionKind.UPCOMING
            }
        }
        buckets.getValue(sectionKind).add(summary)
    }

    return buckets.entries
        .filter { it.value.isNotEmpty() }
        .map { (kind, list) -> RecurringTimelineSection(kind = kind, items = list) }
}

fun buildSpotlightItems(
    summaries: List<RecurringRuleSummary>,
    maxCount: Int = 3,
): List<RecurringRuleSummary> = summaries
    .asSequence()
    .filter { summary ->
        (summary.rule.status == RecurringStatus.ACTIVE) &&
            ((summary.dueUrgency == RecurringDueUrgency.OVERDUE) ||
                (summary.dueUrgency == RecurringDueUrgency.DUE_TODAY) ||
                (summary.dueUrgency == RecurringDueUrgency.DUE_SOON))
    }
    .sortedWith(
        compareBy<RecurringRuleSummary>(
            { it.daysUntilDue },
            { it.rule.title.lowercase() },
        ),
    )
    .take(maxCount)
    .toList()

fun buildCalendarMonthData(
    rules: List<RecurringRule>,
    yearMonth: YearMonth,
    kindFilter: RecurringKindFilter = RecurringKindFilter.ALL,
    zoneId: ZoneId = ZoneId.systemDefault(),
): RecurringCalendarMonthData {
    val byDate = linkedMapOf<LocalDate, MutableList<RecurringCalendarEntry>>()
    var totalOutflow = BigDecimal.ZERO
    var totalInflow = BigDecimal.ZERO
    var totalEvents = 0

    for (rule in rules) {
        val matchesKind = when (kindFilter) {
            RecurringKindFilter.ALL -> true
            RecurringKindFilter.BILL -> rule.kind == RecurringKind.BILL
            RecurringKindFilter.SUBSCRIPTION -> rule.kind == RecurringKind.SUBSCRIPTION
            RecurringKindFilter.INCOME -> rule.kind == RecurringKind.INCOME
            RecurringKindFilter.TRANSFER -> rule.kind == RecurringKind.TRANSFER
        }
        if (!matchesKind) continue

        // Include logged occurrences in this month
        val loggedDatesForRule = hashSetOf<LocalDate>()
        for (occ in rule.occurrences) {
            if ((occ.action == RecurringOccurrenceAction.PAID) ||
                (occ.action == RecurringOccurrenceAction.AUTO_POSTED)
            ) {
                val occDate = occ.processedDate(zoneId)
                if (YearMonth.from(occDate) == yearMonth) {
                    loggedDatesForRule.add(occDate)
                    byDate.getOrPut(occDate) { mutableListOf() }.add(
                        RecurringCalendarEntry(
                            rule = rule,
                            date = occDate,
                            isPaidOccurrence = true,
                            amount = occ.amount,
                        ),
                    )
                    totalEvents++
                    when {
                        rule.kind.isOutflow -> totalOutflow = totalOutflow.add(occ.amount)
                        rule.kind == RecurringKind.INCOME -> totalInflow = totalInflow.add(occ.amount)
                    }
                }
            }
        }

        // Include projected active future/due occurrences in this month
        val projectedDates = projectScheduledDatesInMonth(
            rule = rule,
            yearMonth = yearMonth,
            zoneId = zoneId,
        )
        for (date in projectedDates) {
            if (date in loggedDatesForRule) continue
            byDate.getOrPut(date) { mutableListOf() }.add(
                RecurringCalendarEntry(
                    rule = rule,
                    date = date,
                    isPaidOccurrence = false,
                    amount = rule.amount,
                ),
            )
            totalEvents++
            when {
                rule.kind.isOutflow -> totalOutflow = totalOutflow.add(rule.amount)
                rule.kind == RecurringKind.INCOME -> totalInflow = totalInflow.add(rule.amount)
            }
        }
    }

    val sortedMap = byDate.mapValues { (_, list) ->
        list.sortedWith(
            compareBy<RecurringCalendarEntry>(
                { it.isPaidOccurrence },
                { it.rule.kind.ordinal },
                { it.rule.title.lowercase() },
            ),
        )
    }

    return RecurringCalendarMonthData(
        yearMonth = yearMonth,
        entriesByDate = sortedMap,
        totalScheduledOutflow = totalOutflow,
        totalScheduledInflow = totalInflow,
        totalEventCount = totalEvents,
    )
}
