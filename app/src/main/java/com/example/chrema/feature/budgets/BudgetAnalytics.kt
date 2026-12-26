package com.example.chrema.feature.budgets

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.repository.Budget
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.feature.transactions.localDate
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.ceil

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

@Immutable
data class BudgetProgressItem(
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
    val matchingTransactions: List<TransactionRecord>,
) {
    val isOverBudget: Boolean
        get() = spent > effectiveLimit

    val overrunAmount: BigDecimal
        get() = if (isOverBudget) spent.subtract(effectiveLimit) else BigDecimal.ZERO

    val transactionCount: Int
        get() = matchingTransactions.size
}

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
    val remainingDaysInMonth: Int,
    val isCurrentMonth: Boolean,
    val isPastMonth: Boolean,
    val isFutureMonth: Boolean,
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

object BudgetAnalyticsEngine {

    private const val MAX_ROLLOVER_LOOKBACK_CYCLES = 12
    private const val PACING_FAST_BUFFER_RATIO = 1.08f
    private const val MIN_PACING_USAGE_RATIO = 0.20f

    fun resolveCycleWindow(
        period: BudgetPeriod,
        resetDay: Int,
        resetMonth: Int,
        selectedMonth: YearMonth,
        today: LocalDate,
    ): BudgetCycleWindow {
        val currentMonth = YearMonth.from(today)
        val anchorDate = when {
            selectedMonth == currentMonth -> today
            selectedMonth.isBefore(currentMonth) -> selectedMonth.atEndOfMonth()
            else -> selectedMonth.atDay(1)
        }

        val (startDate, endDate) = when (period) {
            BudgetPeriod.DAILY -> anchorDate to anchorDate

            BudgetPeriod.WEEKLY -> {
                val targetDayOfWeek = DayOfWeek.of(resetDay.coerceIn(1, 7))
                val weekStart = anchorDate.with(TemporalAdjusters.previousOrSame(targetDayOfWeek))
                weekStart to weekStart.plusDays(6)
            }

            BudgetPeriod.MONTHLY -> {
                val safeResetDay = resetDay.coerceIn(1, 31)
                if (safeResetDay == 1) {
                    selectedMonth.atDay(1) to selectedMonth.atEndOfMonth()
                } else {
                    val anchorMonth = YearMonth.from(anchorDate)
                    val thisMonthReset = monthlyCycleStart(anchorMonth, safeResetDay)
                    val startMonth = if (!anchorDate.isBefore(thisMonthReset)) {
                        anchorMonth
                    } else {
                        anchorMonth.minusMonths(1)
                    }
                    val start = monthlyCycleStart(startMonth, safeResetDay)
                    val end = monthlyCycleStart(startMonth.plusMonths(1), safeResetDay).minusDays(1)
                    start to end
                }
            }

            BudgetPeriod.YEARLY -> {
                val safeMonth = resetMonth.coerceIn(1, 12)
                val safeDay = resetDay.coerceIn(1, 31)
                val thisYearReset = yearlyCycleStart(anchorDate.year, safeMonth, safeDay)
                val startYear = if (!anchorDate.isBefore(thisYearReset)) {
                    anchorDate.year
                } else {
                    anchorDate.year - 1
                }
                val start = yearlyCycleStart(startYear, safeMonth, safeDay)
                val end = yearlyCycleStart(startYear + 1, safeMonth, safeDay).minusDays(1)
                start to end
            }
        }

        return buildWindow(startDate = startDate, endDate = endDate, today = today)
    }

    fun previousCycleWindow(
        period: BudgetPeriod,
        resetDay: Int,
        resetMonth: Int,
        current: BudgetCycleWindow,
        today: LocalDate,
    ): BudgetCycleWindow {
        val (prevStart, prevEnd) = when (period) {
            BudgetPeriod.DAILY -> {
                val prevDay = current.startDate.minusDays(1)
                prevDay to prevDay
            }

            BudgetPeriod.WEEKLY -> {
                val start = current.startDate.minusWeeks(1)
                start to start.plusDays(6)
            }

            BudgetPeriod.MONTHLY -> {
                val safeResetDay = resetDay.coerceIn(1, 31)
                val prevMonth = YearMonth.from(current.startDate).minusMonths(1)
                val start = monthlyCycleStart(prevMonth, safeResetDay)
                start to current.startDate.minusDays(1)
            }

            BudgetPeriod.YEARLY -> {
                val safeMonth = resetMonth.coerceIn(1, 12)
                val safeDay = resetDay.coerceIn(1, 31)
                val prevYear = current.startDate.year - 1
                val start = yearlyCycleStart(prevYear, safeMonth, safeDay)
                start to current.startDate.minusDays(1)
            }
        }
        return buildWindow(startDate = prevStart, endDate = prevEnd, today = today)
    }

    private fun monthlyCycleStart(yearMonth: YearMonth, resetDay: Int): LocalDate =
        yearMonth.atDay(resetDay.coerceIn(1, yearMonth.lengthOfMonth()))

    private fun yearlyCycleStart(year: Int, resetMonth: Int, resetDay: Int): LocalDate {
        val yearMonth = YearMonth.of(year, resetMonth.coerceIn(1, 12))
        return yearMonth.atDay(resetDay.coerceIn(1, yearMonth.lengthOfMonth()))
    }

    fun evaluateBudget(
        budget: Budget,
        expenseTransactions: List<TransactionRecord>,
        selectedMonth: YearMonth,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): BudgetProgressItem {
        val window = resolveCycleWindow(
            period = budget.period,
            resetDay = budget.resetDay,
            resetMonth = budget.resetMonth,
            selectedMonth = selectedMonth,
            today = today,
        )
        return evaluateBudgetForWindow(
            budget = budget,
            window = window,
            expenseTransactions = expenseTransactions,
            today = today,
            zoneId = zoneId,
        )
    }

    fun evaluateBudgetForWindow(
        budget: Budget,
        window: BudgetCycleWindow,
        expenseTransactions: List<TransactionRecord>,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): BudgetProgressItem {
        val categoryIds = budget.categories.mapTo(hashSetOf(), TransactionCategory::id)
        val budgetScopedExpenses = expenseTransactions.filter { tx ->
            matchesBudget(tx = tx, categoryIds = categoryIds, isAllExpenses = budget.isAllExpenses)
        }

        val rollover = if (budget.rolloverEnabled) {
            computeRollover(
                budget = budget,
                targetWindow = window,
                scopedExpenses = budgetScopedExpenses,
                today = today,
                zoneId = zoneId,
            )
        } else {
            BigDecimal.ZERO
        }

        val effectiveLimit = budget.amount.add(rollover)
        val matchingTransactions = budgetScopedExpenses
            .asSequence()
            .filter { tx ->
                val date = tx.localDate(zoneId)
                !date.isBefore(window.startDate) && !date.isAfter(window.endDate)
            }
            .sortedByDescending(TransactionRecord::occurredAt)
            .toList()

        val spent = matchingTransactions.fold(BigDecimal.ZERO) { acc, (_, _, amount) -> acc.add(amount) }
        val remaining = effectiveLimit.subtract(spent)

        val usageRatio = if (effectiveLimit > BigDecimal.ZERO) {
            spent.divide(effectiveLimit, 4, RoundingMode.HALF_UP).toFloat()
        } else {
            if (spent > BigDecimal.ZERO) 1f else 0f
        }
        val progressFraction = usageRatio.coerceIn(0f, 1f)
        val usagePercent = (usageRatio * 100f).toInt().coerceAtLeast(0)

        val dailySafeSpend = when {
            remaining <= BigDecimal.ZERO -> BigDecimal.ZERO
            window.isFutureCycle -> {
                effectiveLimit.divide(BigDecimal(window.totalDays.coerceAtLeast(1)), 2, RoundingMode.DOWN)
            }

            window.isPastCycle -> BigDecimal.ZERO
            else -> {
                remaining.divide(BigDecimal(window.remainingDays.coerceAtLeast(1)), 2, RoundingMode.DOWN)
            }
        }

        val projectedSpend = if (
            window.isCurrentCycle &&
            (window.totalDays > 1) &&
            (window.elapsedDays >= 1) &&
            (spent > BigDecimal.ZERO)
        ) {
            spent
                .multiply(BigDecimal(window.totalDays))
                .divide(BigDecimal(window.elapsedDays), 2, RoundingMode.HALF_UP)
        } else {
            null
        }
        val projectedVariance = projectedSpend?.let { projected -> effectiveLimit.subtract(projected) }

        val thresholdRatio = budget.alertThresholdPercent.coerceIn(50, 95) / 100f
        val status = resolveHealthStatus(
            spent = spent,
            effectiveLimit = effectiveLimit,
            usageRatio = usageRatio,
            thresholdRatio = thresholdRatio,
            window = window,
            projectedSpend = projectedSpend,
        )

        return BudgetProgressItem(
            budget = budget,
            window = window,
            baseLimit = budget.amount,
            rolloverAmount = rollover,
            effectiveLimit = effectiveLimit,
            spent = spent,
            remaining = remaining,
            usageRatio = usageRatio,
            progressFraction = progressFraction,
            usagePercent = usagePercent,
            dailySafeSpend = dailySafeSpend,
            projectedSpend = projectedSpend,
            projectedVariance = projectedVariance,
            status = status,
            matchingTransactions = matchingTransactions,
        )
    }

    fun buildOverviewSummary(
        items: List<BudgetProgressItem>,
        expenseTransactions: List<TransactionRecord>,
        selectedMonth: YearMonth,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): BudgetsOverviewSummary {
        val monthWindow = buildWindow(
            startDate = selectedMonth.atDay(1),
            endDate = selectedMonth.atEndOfMonth(),
            today = today,
        )
        val overallCapItems = items.filter { (budget) -> budget.isAllExpenses }
        val usesOverallCap = overallCapItems.isNotEmpty()

        val totalEffectiveLimit: BigDecimal
        val totalSpent: BigDecimal

        if (usesOverallCap) {
            totalEffectiveLimit = overallCapItems.fold(BigDecimal.ZERO) { acc, item ->
                acc.add(item.effectiveLimit)
            }
            totalSpent = expenseTransactions
                .asSequence()
                .filter { tx ->
                    val date = tx.localDate(zoneId)
                    !date.isBefore(monthWindow.startDate) && !date.isAfter(monthWindow.endDate)
                }
                .fold(BigDecimal.ZERO) { acc, (_, _, amount) -> acc.add(amount) }
        } else {
            totalEffectiveLimit = items.fold(BigDecimal.ZERO) { acc, item ->
                acc.add(item.effectiveLimit)
            }
            val uniqueTrackedTransactions = linkedMapOf<Long, TransactionRecord>()
            for (item in items) {
                for (tx in item.matchingTransactions) {
                    uniqueTrackedTransactions[tx.id] = tx
                }
            }
            totalSpent = uniqueTrackedTransactions.values.fold(BigDecimal.ZERO) { acc, tx ->
                acc.add(tx.amount)
            }
        }

        val totalRemaining = totalEffectiveLimit.subtract(totalSpent)
        val usageRatio = if (totalEffectiveLimit > BigDecimal.ZERO) {
            totalSpent.divide(totalEffectiveLimit, 4, RoundingMode.HALF_UP).toFloat()
        } else {
            0f
        }
        val progressFraction = usageRatio.coerceIn(0f, 1f)
        val usagePercent = (usageRatio * 100f).toInt().coerceAtLeast(0)

        val dailySafeSpend = when {
            totalRemaining <= BigDecimal.ZERO -> BigDecimal.ZERO
            monthWindow.isFutureCycle -> {
                totalEffectiveLimit.divide(
                    BigDecimal(monthWindow.totalDays.coerceAtLeast(1)),
                    2,
                    RoundingMode.DOWN,
                )
            }

            monthWindow.isPastCycle -> BigDecimal.ZERO
            else -> {
                totalRemaining.divide(
                    BigDecimal(monthWindow.remainingDays.coerceAtLeast(1)),
                    2,
                    RoundingMode.DOWN,
                )
            }
        }

        val projectedSpend = if (monthWindow.isCurrentCycle && (monthWindow.elapsedDays >= 1) && (totalSpent > BigDecimal.ZERO)) {
            totalSpent
                .multiply(BigDecimal(monthWindow.totalDays))
                .divide(BigDecimal(monthWindow.elapsedDays), 2, RoundingMode.HALF_UP)
        } else {
            null
        }
        val projectedVariance = projectedSpend?.let { totalEffectiveLimit.subtract(it) }

        val overBudgetCount = items.count { it.status == BudgetHealthStatus.OVER_BUDGET }
        val attentionCount = items.count {
            (it.status == BudgetHealthStatus.NEAR_LIMIT) || (it.status == BudgetHealthStatus.PACING_FAST)
        }
        val onTrackCount = items.count { it.status == BudgetHealthStatus.ON_TRACK }

        val overallStatus = resolveHealthStatus(
            spent = totalSpent,
            effectiveLimit = totalEffectiveLimit,
            usageRatio = usageRatio,
            thresholdRatio = 0.80f,
            window = monthWindow,
            projectedSpend = projectedSpend,
        )

        return BudgetsOverviewSummary(
            totalEffectiveLimit = totalEffectiveLimit,
            totalSpent = totalSpent,
            totalRemaining = totalRemaining,
            usageRatio = usageRatio,
            progressFraction = progressFraction,
            usagePercent = usagePercent,
            timeProgressRatio = monthWindow.timeProgressRatio,
            dailySafeSpend = dailySafeSpend,
            projectedSpend = projectedSpend,
            projectedVariance = projectedVariance,
            remainingDaysInMonth = monthWindow.remainingDays,
            isCurrentMonth = monthWindow.isCurrentCycle,
            isPastMonth = monthWindow.isPastCycle,
            isFutureMonth = monthWindow.isFutureCycle,
            usesOverallCap = usesOverallCap,
            activeBudgetCount = items.size,
            overBudgetCount = overBudgetCount,
            attentionCount = attentionCount,
            onTrackCount = onTrackCount,
            overallStatus = overallStatus,
        )
    }

    fun findUnbudgetedInsights(
        budgets: List<Budget>,
        expenseTransactions: List<TransactionRecord>,
        selectedMonth: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<UnbudgetedCategoryInsight> {
        val coveredCategoryIds = budgets
            .asSequence()
            .flatMap { it.categories.asSequence() }
            .mapTo(hashSetOf(), TransactionCategory::id)

        val startDate = selectedMonth.atDay(1)
        val endDate = selectedMonth.atEndOfMonth()

        val unbudgetedByCategory = linkedMapOf<Long, Pair<TransactionCategory, MutableList<TransactionRecord>>>()
        for (tx in expenseTransactions) {
            val category = tx.category ?: continue
            if (category.id in coveredCategoryIds) continue
            val txDate = tx.localDate(zoneId)
            if (txDate.isBefore(startDate) || txDate.isAfter(endDate)) continue

            val entry = unbudgetedByCategory.getOrPut(category.id) {
                category to mutableListOf()
            }
            entry.second.add(tx)
        }

        return unbudgetedByCategory.values
            .map { (category, txs) ->
                val spent = txs.fold(BigDecimal.ZERO) { acc, tx -> acc.add(tx.amount) }
                UnbudgetedCategoryInsight(
                    category = category,
                    spent = spent,
                    transactionCount = txs.size,
                    suggestedLimit = roundUpToCleanLimit(spent.multiply(BigDecimal("1.15"))),
                )
            }
            .sortedByDescending { it.spent }
    }

    fun buildDailyPaceSeries(
        item: BudgetProgressItem,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<BudgetPacePoint> {
        val window = item.window
        if (window.isFutureCycle || window.totalDays <= 0) return emptyList()

        val lastPlotDate = if (window.isPastCycle) window.endDate else minOf(today, window.endDate)
        val dailySpendMap = hashMapOf<LocalDate, BigDecimal>()
        for (tx in item.matchingTransactions) {
            val date = tx.localDate(zoneId)
            dailySpendMap[date] = (dailySpendMap[date] ?: BigDecimal.ZERO).add(tx.amount)
        }

        val points = mutableListOf<BudgetPacePoint>()
        var runningSpent = BigDecimal.ZERO
        var cursor = window.startDate
        var dayIndex = 1
        while (!cursor.isAfter(lastPlotDate)) {
            runningSpent = runningSpent.add(dailySpendMap[cursor] ?: BigDecimal.ZERO)
            val ideal = item.effectiveLimit
                .multiply(BigDecimal(dayIndex))
                .divide(BigDecimal(window.totalDays), 2, RoundingMode.HALF_UP)
            points.add(
                BudgetPacePoint(
                    date = cursor,
                    dayIndex = dayIndex,
                    cumulativeSpent = runningSpent,
                    idealCumulative = ideal,
                ),
            )
            cursor = cursor.plusDays(1)
            dayIndex += 1
        }
        return points
    }

    fun buildCycleHistory(
        budget: Budget,
        selectedWindow: BudgetCycleWindow,
        expenseTransactions: List<TransactionRecord>,
        today: LocalDate,
        cyclesCount: Int = 6,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<BudgetCycleHistoryEntry> {
        val windows = mutableListOf<BudgetCycleWindow>()
        var cursor = selectedWindow
        repeat(cyclesCount) {
            windows.add(cursor)
            cursor = previousCycleWindow(
                period = budget.period,
                resetDay = budget.resetDay,
                resetMonth = budget.resetMonth,
                current = cursor,
                today = today,
            )
        }

        return windows.reversed().map { window ->
            val evaluated = evaluateBudgetForWindow(
                budget = budget,
                window = window,
                expenseTransactions = expenseTransactions,
                today = today,
                zoneId = zoneId,
            )
            BudgetCycleHistoryEntry(
                window = window,
                effectiveLimit = evaluated.effectiveLimit,
                spent = evaluated.spent,
                isSelected = window.startDate == selectedWindow.startDate,
            )
        }
    }

    fun roundUpToCleanLimit(raw: BigDecimal): BigDecimal {
        val value = raw.toDouble().coerceAtLeast(10.0)
        val step = when {
            value < 50.0 -> 5.0
            value < 200.0 -> 10.0
            value < 1000.0 -> 25.0
            value < 5000.0 -> 50.0
            value < 25000.0 -> 100.0
            value < 100000.0 -> 500.0
            value < 1000000.0 -> 10000.0
            else -> 50000.0
        }
        val rounded = ceil(value / step) * step
        return BigDecimal.valueOf(rounded.toLong())
    }

    private fun computeRollover(
        budget: Budget,
        targetWindow: BudgetCycleWindow,
        scopedExpenses: List<TransactionRecord>,
        today: LocalDate,
        zoneId: ZoneId,
    ): BigDecimal {
        if (!targetWindow.startDate.isAfter(budget.startDate)) {
            return BigDecimal.ZERO
        }

        val previousWindows = mutableListOf<BudgetCycleWindow>()
        var cursor = previousCycleWindow(
            period = budget.period,
            resetDay = budget.resetDay,
            resetMonth = budget.resetMonth,
            current = targetWindow,
            today = today,
        )
        var depth = 0
        while (!cursor.endDate.isBefore(budget.startDate) && depth < MAX_ROLLOVER_LOOKBACK_CYCLES) {
            previousWindows.add(cursor)
            if (!cursor.startDate.isAfter(budget.startDate)) {
                break
            }
            cursor = previousCycleWindow(
                period = budget.period,
                resetDay = budget.resetDay,
                resetMonth = budget.resetMonth,
                current = cursor,
                today = today,
            )
            depth += 1
        }

        var carry = BigDecimal.ZERO
        for (pastWindow in previousWindows.reversed()) {
            val spentInWindow = scopedExpenses
                .filter { tx ->
                    val date = tx.localDate(zoneId)
                    !date.isBefore(pastWindow.startDate) && !date.isAfter(pastWindow.endDate)
                }
                .fold(BigDecimal.ZERO) { acc, tx -> acc.add(tx.amount) }
            val leftover = budget.amount.add(carry).subtract(spentInWindow)
            carry = leftover.coerceAtLeast(BigDecimal.ZERO)
        }
        return carry
    }

    private fun resolveHealthStatus(
        spent: BigDecimal,
        effectiveLimit: BigDecimal,
        usageRatio: Float,
        thresholdRatio: Float,
        window: BudgetCycleWindow,
        projectedSpend: BigDecimal?,
    ): BudgetHealthStatus = when {
        effectiveLimit > BigDecimal.ZERO && spent > effectiveLimit -> BudgetHealthStatus.OVER_BUDGET
        usageRatio >= thresholdRatio -> BudgetHealthStatus.NEAR_LIMIT
        window.isCurrentCycle &&
            usageRatio >= MIN_PACING_USAGE_RATIO &&
            projectedSpend != null &&
            effectiveLimit > BigDecimal.ZERO &&
            projectedSpend.toFloat() > (effectiveLimit.toFloat() * PACING_FAST_BUFFER_RATIO) -> {
            BudgetHealthStatus.PACING_FAST
        }

        else -> BudgetHealthStatus.ON_TRACK
    }

    private fun matchesBudget(
        tx: TransactionRecord,
        categoryIds: Set<Long>,
        isAllExpenses: Boolean,
    ): Boolean {
        if (tx.type != TransactionType.EXPENSE) return false
        if (isAllExpenses) return true
        val txCategoryId = tx.category?.id ?: return false
        return txCategoryId in categoryIds
    }

    private fun buildWindow(
        startDate: LocalDate,
        endDate: LocalDate,
        today: LocalDate,
    ): BudgetCycleWindow {
        val totalDays = (ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1).coerceAtLeast(1)
        val isPastCycle = today.isAfter(endDate)
        val isFutureCycle = today.isBefore(startDate)
        val isCurrentCycle = !isPastCycle && !isFutureCycle
        val elapsedDays = when {
            isPastCycle -> totalDays
            isFutureCycle -> 0
            else -> (ChronoUnit.DAYS.between(startDate, today).toInt() + 1).coerceIn(1, totalDays)
        }
        val remainingDays = when {
            isPastCycle -> 0
            isFutureCycle -> totalDays
            else -> (ChronoUnit.DAYS.between(today, endDate).toInt() + 1).coerceIn(1, totalDays)
        }
        return BudgetCycleWindow(
            startDate = startDate,
            endDate = endDate,
            totalDays = totalDays,
            elapsedDays = elapsedDays,
            remainingDays = remainingDays,
            isCurrentCycle = isCurrentCycle,
            isPastCycle = isPastCycle,
            isFutureCycle = isFutureCycle,
        )
    }
}
