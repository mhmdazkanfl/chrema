package com.example.chrema.feature.recurring.analytics

import androidx.compose.runtime.Immutable
import com.example.chrema.data.repository.RecurringRule
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

enum class RecurringKindFilter {
    ALL,
    BILL,
    SUBSCRIPTION,
    INCOME,
    TRANSFER,
}

enum class RecurringStatusFilter {
    ACTIVE,
    PAUSED,
    COMPLETED,
    ALL,
}

enum class RecurringViewMode {
    UPCOMING,
    CALENDAR,
}

enum class RecurringSortField {
    NEXT_DUE,
    MONTHLY_AMOUNT,
    NAME,
}

enum class RecurringSortDirection {
    ASCENDING,
    DESCENDING,
}

enum class RecurringDueUrgency {
    OVERDUE,
    DUE_TODAY,
    DUE_SOON,
    UPCOMING,
    INACTIVE,
}

enum class RecurringTimelineSectionKind {
    OVERDUE,
    DUE_THIS_WEEK,
    LATER_THIS_MONTH,
    UPCOMING,
    PAUSED,
    COMPLETED,
}

@Immutable
data class RecurringRuleSummary(
    val rule: RecurringRule,
    val nextDueDate: LocalDate,
    val daysUntilDue: Long,
    val dueUrgency: RecurringDueUrgency,
    val monthlyAmount: BigDecimal,
    val annualAmount: BigDecimal,
    val cycleProgress: Float?,
)

@Immutable
data class RecurringOverviewMetrics(
    val monthlyOutflow: BigDecimal = BigDecimal.ZERO,
    val annualOutflow: BigDecimal = BigDecimal.ZERO,
    val monthlyBills: BigDecimal = BigDecimal.ZERO,
    val activeBillsCount: Int = 0,
    val monthlySubscriptions: BigDecimal = BigDecimal.ZERO,
    val activeSubscriptionsCount: Int = 0,
    val monthlyIncome: BigDecimal = BigDecimal.ZERO,
    val activeIncomeCount: Int = 0,
    val monthlyTransfers: BigDecimal = BigDecimal.ZERO,
    val activeTransfersCount: Int = 0,
    val netMonthlyFlow: BigDecimal = BigDecimal.ZERO,
    val currentMonth: YearMonth = YearMonth.now(),
    val currentMonthPaidOutflow: BigDecimal = BigDecimal.ZERO,
    val currentMonthRemainingOutflow: BigDecimal = BigDecimal.ZERO,
    val currentMonthProgress: Float = 0f,
    val overdueCount: Int = 0,
    val overdueTotal: BigDecimal = BigDecimal.ZERO,
    val dueSoonCount: Int = 0,
    val dueSoonTotal: BigDecimal = BigDecimal.ZERO,
    val activeTotalCount: Int = 0,
    val pausedCount: Int = 0,
    val completedCount: Int = 0,
) {
    val currentMonthTotalOutflow: BigDecimal
        get() = currentMonthPaidOutflow.add(currentMonthRemainingOutflow)
}

@Immutable
data class RecurringTimelineSection(
    val kind: RecurringTimelineSectionKind,
    val items: List<RecurringRuleSummary>,
)

@Immutable
data class RecurringCalendarEntry(
    val rule: RecurringRule,
    val date: LocalDate,
    val isPaidOccurrence: Boolean,
    val amount: BigDecimal,
)

@Immutable
data class RecurringCalendarMonthData(
    val yearMonth: YearMonth = YearMonth.now(),
    val entriesByDate: Map<LocalDate, List<RecurringCalendarEntry>> = emptyMap(),
    val totalScheduledOutflow: BigDecimal = BigDecimal.ZERO,
    val totalScheduledInflow: BigDecimal = BigDecimal.ZERO,
    val totalEventCount: Int = 0,
)
