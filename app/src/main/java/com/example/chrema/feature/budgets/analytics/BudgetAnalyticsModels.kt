package com.example.chrema.feature.budgets.analytics

import androidx.compose.runtime.Immutable
import com.example.chrema.data.repository.Budget
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import java.math.BigDecimal
import java.time.LocalDate

enum class BudgetHealthStatus(val severityRank: Int) {
    OVER_BUDGET(severityRank = 0),
    NEAR_LIMIT(severityRank = 1),
    PACING_FAST(severityRank = 2),
    ON_TRACK(severityRank = 3),
}

enum class BudgetHealthFilter {
    ALL,
    OVER_BUDGET,
    ATTENTION,
    ON_TRACK,
}

enum class BudgetSortDirection {
    DESCENDING,
    ASCENDING;

    fun toggled(): BudgetSortDirection = when (this) {
        DESCENDING -> ASCENDING
        ASCENDING -> DESCENDING
    }
}

enum class BudgetSortField(
    val defaultDirection: BudgetSortDirection,
) {
    PRIORITY(defaultDirection = BudgetSortDirection.DESCENDING),
    USAGE(defaultDirection = BudgetSortDirection.DESCENDING),
    SPENT(defaultDirection = BudgetSortDirection.DESCENDING),
    REMAINING(defaultDirection = BudgetSortDirection.ASCENDING),
    NAME(defaultDirection = BudgetSortDirection.ASCENDING),
}

@Immutable
data class BudgetCycleWindow(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val totalDays: Int,
    val elapsedDays: Int,
    val remainingDays: Int,
    val isCurrentCycle: Boolean,
    val isPastCycle: Boolean,
    val isFutureCycle: Boolean,
) {
    val timeProgressRatio: Float
        get() = when {
            isPastCycle -> 1f
            isFutureCycle -> 0f
            totalDays <= 0 -> 0f
            else -> (elapsedDays.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
        }
}

/**
 * Lightweight per-budget summary for the Budgets list screen (no retained transaction list).
 */
@Immutable
data class BudgetProgressSummary(
    val budget: Budget,
    val window: BudgetCycleWindow,
    val baseLimit: BigDecimal,
    val rolloverAmount: BigDecimal,
    val effectiveLimit: BigDecimal,
    val spent: BigDecimal,
    val remaining: BigDecimal,
    val usageRatio: Float,
    val progressFraction: Float,
    val usagePercent: Int,
    val dailySafeSpend: BigDecimal,
    val projectedSpend: BigDecimal?,
    val projectedVariance: BigDecimal?,
    val status: BudgetHealthStatus,
    val transactionCount: Int,
) {
    val isOverBudget: Boolean
        get() = spent > effectiveLimit

    val overrunAmount: BigDecimal
        get() = if (isOverBudget) spent.subtract(effectiveLimit) else BigDecimal.ZERO
}

@Immutable
data class BudgetDetailEvaluation(
    val summary: BudgetProgressSummary,
    val matchingTransactions: List<TransactionRecord>,
)

@Immutable
data class BudgetsOverviewSummary(
    val totalEffectiveLimit: BigDecimal,
    val totalSpent: BigDecimal,
    val totalRemaining: BigDecimal,
    val usageRatio: Float,
    val progressFraction: Float,
    val usagePercent: Int,
    val timeProgressRatio: Float,
    val dailySafeSpend: BigDecimal,
    val projectedSpend: BigDecimal?,
    val projectedVariance: BigDecimal?,
    val remainingDays: Int?,
    val isCurrentCycle: Boolean,
    val isPastCycle: Boolean,
    val isFutureCycle: Boolean,
    val isSingleDayCycle: Boolean = false,
    val usesOverallCap: Boolean,
    val activeBudgetCount: Int,
    val overBudgetCount: Int,
    val attentionCount: Int,
    val onTrackCount: Int,
    val overallStatus: BudgetHealthStatus,
) {
    val isOverBudget: Boolean
        get() = totalSpent > totalEffectiveLimit

    val overrunAmount: BigDecimal
        get() = if (isOverBudget) totalSpent.subtract(totalEffectiveLimit) else BigDecimal.ZERO
}

@Immutable
data class UnbudgetedCategoryInsight(
    val category: TransactionCategory,
    val spent: BigDecimal,
    val transactionCount: Int,
    val suggestedLimit: BigDecimal,
)

@Immutable
data class BudgetPacePoint(
    val date: LocalDate,
    val dayIndex: Int,
    val cumulativeSpent: BigDecimal,
    val idealCumulative: BigDecimal,
)

@Immutable
data class BudgetCycleHistoryEntry(
    val window: BudgetCycleWindow,
    val effectiveLimit: BigDecimal,
    val spent: BigDecimal,
    val isSelected: Boolean,
) {
    val isOverBudget: Boolean
        get() = spent > effectiveLimit
}
