package com.example.chrema.feature.budgets.analytics

import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.repository.Budget
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.localDate
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

object BudgetAnalyticsEngine {

    private val PACING_FAST_BUFFER_MULTIPLIER = BigDecimal("1.08")
    private val MIN_PACING_USAGE_RATIO = BigDecimal("0.20")
    private val SUGGESTED_LIMIT_MULTIPLIER = BigDecimal("1.15")
    private val DEFAULT_OVERVIEW_THRESHOLD = BigDecimal("0.80")
    private val MIN_CLEAN_LIMIT = BigDecimal("10")
    private val HUNDRED = BigDecimal("100")

    fun evaluateBudgetSummary(
        budget: Budget,
        expenseTransactions: List<TransactionRecord>,
        selectedMonth: YearMonth,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): BudgetProgressSummary {
        val window = BudgetCycleCalculator.resolveCycleWindow(
            period = budget.period,
            resetDay = budget.resetDay,
            resetMonth = budget.resetMonth,
            selectedMonth = selectedMonth,
            today = today,
        )
        return evaluateBudgetInternal(
            budget = budget,
            expenseTransactions = expenseTransactions,
            window = window,
            today = today,
            zoneId = zoneId,
            includeTransactions = false,
        ).summary
    }

    fun evaluateBudgetDetail(
        budget: Budget,
        expenseTransactions: List<TransactionRecord>,
        window: BudgetCycleWindow,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): BudgetDetailEvaluation = evaluateBudgetInternal(
        budget = budget,
        expenseTransactions = expenseTransactions,
        window = window,
        today = today,
        zoneId = zoneId,
        includeTransactions = true,
    )

    fun buildOverviewSummary(
        summaries: List<BudgetProgressSummary>,
        expenseTransactions: List<TransactionRecord>,
        selectedMonth: YearMonth,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): BudgetsOverviewSummary {
        val monthWindow = BudgetCycleCalculator.buildWindow(
            startDate = selectedMonth.atDay(1),
            endDate = selectedMonth.atEndOfMonth(),
            today = today,
        )
        val overallCapItems = summaries.filter { it.budget.isAllExpenses }
        val usesOverallCap = overallCapItems.isNotEmpty()

        val activeItems: List<BudgetProgressSummary> = if (usesOverallCap) {
            val distinctWindows = overallCapItems.mapTo(linkedSetOf()) { it.window }
            if (distinctWindows.size == 1) {
                overallCapItems
            } else {
                val primaryWindow = overallCapItems
                    .sortedWith(
                        compareByDescending<BudgetProgressSummary> { it.budget.period == BudgetPeriod.MONTHLY }
                            .thenByDescending { it.window.totalDays },
                    )
                    .first()
                    .window
                overallCapItems.filter { it.window == primaryWindow }
            }
        } else {
            summaries
        }

        val sharedWindow: BudgetCycleWindow? = activeItems
            .mapTo(linkedSetOf()) { it.window }
            .singleOrNull()

        val totalEffectiveLimit = activeItems.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.effectiveLimit) }
        val totalSpent: BigDecimal = if (usesOverallCap && (sharedWindow != null)) {
            sumExpensesInWindow(expenseTransactions, sharedWindow, zoneId)
        } else {
            val uniqueTxAmounts = LinkedHashMap<Long, BigDecimal>()
            for (summary in activeItems) {
                val categoryIds = summary.budget.categories.mapTo(hashSetOf(), TransactionCategory::id)
                for (tx in expenseTransactions) {
                    val date = tx.localDate(zoneId)
                    if (date.isBefore(summary.window.startDate) || date.isAfter(summary.window.endDate)) continue
                    if (matchesBudget(tx, categoryIds, summary.budget.isAllExpenses)) {
                        uniqueTxAmounts[tx.id] = tx.amount
                    }
                }
            }
            uniqueTxAmounts.values.fold(BigDecimal.ZERO) { acc, amount -> acc.add(amount) }
        }

        val totalRemaining = totalEffectiveLimit.subtract(totalSpent)
        val usageRatioBd = computeUsageRatio(totalSpent, totalEffectiveLimit)

        val isPastCycle: Boolean
        val isFutureCycle: Boolean
        val isCurrentCycle: Boolean
        val remainingDays: Int?
        val timeProgressRatio: Float
        val dailySafeSpend: BigDecimal
        val projectedSpend: BigDecimal?
        val isSingleDayCycle: Boolean
        val statusWindow: BudgetCycleWindow

        if (sharedWindow != null) {
            isPastCycle = sharedWindow.isPastCycle
            isFutureCycle = sharedWindow.isFutureCycle
            isCurrentCycle = sharedWindow.isCurrentCycle
            remainingDays = sharedWindow.remainingDays
            timeProgressRatio = sharedWindow.timeProgressRatio
            dailySafeSpend = computeDailySafeSpend(totalEffectiveLimit, totalRemaining, sharedWindow)
            projectedSpend = if (sharedWindow.totalDays > 1) computeProjectedSpend(totalSpent, sharedWindow) else null
            isSingleDayCycle = sharedWindow.totalDays <= 1
            statusWindow = sharedWindow
        } else {
            isPastCycle = activeItems.isNotEmpty() && activeItems.all { it.window.isPastCycle }
            isFutureCycle = activeItems.isNotEmpty() && activeItems.all { it.window.isFutureCycle }
            isCurrentCycle = !isPastCycle && !isFutureCycle
            remainingDays = null
            timeProgressRatio = computeWeightedTimeProgress(activeItems, fallback = monthWindow.timeProgressRatio)
            dailySafeSpend = computeMixedDailySafeSpend(
                items = activeItems,
                totalRemaining = totalRemaining,
                isPastCycle = isPastCycle,
                isFutureCycle = isFutureCycle,
            )
            projectedSpend = computeMixedProjectedSpend(
                items = activeItems,
                totalSpent = totalSpent,
                isCurrentCycle = isCurrentCycle,
            )
            isSingleDayCycle = activeItems.isNotEmpty() && activeItems.all { it.window.totalDays <= 1 }
            statusWindow = monthWindow.copy(
                isCurrentCycle = isCurrentCycle,
                isPastCycle = isPastCycle,
                isFutureCycle = isFutureCycle,
            )
        }

        val projectedVariance = projectedSpend?.let(totalEffectiveLimit::subtract)
        val overBudgetCount = summaries.count { it.status == BudgetHealthStatus.OVER_BUDGET }
        val attentionCount = summaries.count {
            (it.status == BudgetHealthStatus.NEAR_LIMIT) || (it.status == BudgetHealthStatus.PACING_FAST)
        }
        val onTrackCount = summaries.count { it.status == BudgetHealthStatus.ON_TRACK }

        return BudgetsOverviewSummary(
            totalEffectiveLimit = totalEffectiveLimit,
            totalSpent = totalSpent,
            totalRemaining = totalRemaining,
            usageRatio = usageRatioBd.toFloat(),
            progressFraction = usageRatioBd.toFloat().coerceIn(0f, 1f),
            usagePercent = usageRatioBd.multiply(HUNDRED).toInt().coerceAtLeast(0),
            timeProgressRatio = timeProgressRatio,
            dailySafeSpend = dailySafeSpend,
            projectedSpend = projectedSpend,
            projectedVariance = projectedVariance,
            remainingDays = remainingDays,
            isCurrentCycle = isCurrentCycle,
            isPastCycle = isPastCycle,
            isFutureCycle = isFutureCycle,
            isSingleDayCycle = isSingleDayCycle,
            usesOverallCap = usesOverallCap,
            activeBudgetCount = summaries.size,
            overBudgetCount = overBudgetCount,
            attentionCount = attentionCount,
            onTrackCount = onTrackCount,
            overallStatus = resolveHealthStatus(
                spent = totalSpent,
                effectiveLimit = totalEffectiveLimit,
                usageRatio = usageRatioBd,
                thresholdRatio = DEFAULT_OVERVIEW_THRESHOLD,
                window = statusWindow,
                projectedSpend = projectedSpend,
            ),
        )
    }

    fun findUnbudgetedInsights(
        budgets: List<Budget>,
        expenseTransactions: List<TransactionRecord>,
        selectedMonth: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<UnbudgetedCategoryInsight> {
        val coveredCategoryIds = budgets.asSequence()
            .flatMap { it.categories.asSequence() }
            .mapTo(hashSetOf(), TransactionCategory::id)
        val startDate = selectedMonth.atDay(1)
        val endDate = selectedMonth.atEndOfMonth()

        val totals = LinkedHashMap<Long, Pair<TransactionCategory, BigDecimal>>()
        val counts = HashMap<Long, Int>()
        for (tx in expenseTransactions) {
            val category = tx.category ?: continue
            if (category.id in coveredCategoryIds) continue
            val txDate = tx.localDate(zoneId)
            if (txDate.isBefore(startDate) || txDate.isAfter(endDate)) continue
            val prevTotal = totals[category.id]?.second ?: BigDecimal.ZERO
            totals[category.id] = category to prevTotal.add(tx.amount)
            counts[category.id] = (counts[category.id] ?: 0) + 1
        }

        return totals.entries
            .map { (id, pair) ->
                val (category, spent) = pair
                UnbudgetedCategoryInsight(
                    category = category,
                    spent = spent,
                    transactionCount = counts[id] ?: 0,
                    suggestedLimit = roundUpToCleanLimit(spent.multiply(SUGGESTED_LIMIT_MULTIPLIER)),
                )
            }
            .sortedByDescending { it.spent }
    }

    fun buildDailyPaceSeries(
        summary: BudgetProgressSummary,
        matchingTransactions: List<TransactionRecord>,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<BudgetPacePoint> {
        val window = summary.window
        if (window.isFutureCycle || window.totalDays <= 0) return emptyList()

        val lastPlotDate = if (window.isPastCycle) window.endDate else minOf(today, window.endDate)
        val dailySpendMap = HashMap<LocalDate, BigDecimal>()
        for (tx in matchingTransactions) {
            val date = tx.localDate(zoneId)
            dailySpendMap[date] = (dailySpendMap[date] ?: BigDecimal.ZERO).add(tx.amount)
        }

        val points = ArrayList<BudgetPacePoint>(window.elapsedDays.coerceAtLeast(1))
        var runningSpent = BigDecimal.ZERO
        var cursor = window.startDate
        var dayIndex = 1
        val totalDaysBd = BigDecimal(window.totalDays)
        while (!cursor.isAfter(lastPlotDate)) {
            runningSpent = runningSpent.add(dailySpendMap[cursor] ?: BigDecimal.ZERO)
            val ideal = summary.effectiveLimit
                .multiply(BigDecimal(dayIndex))
                .divide(totalDaysBd, 2, RoundingMode.HALF_UP)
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
        val categoryIds = budget.categories.mapTo(hashSetOf(), TransactionCategory::id)
        val scopedExpenses = expenseTransactions.filter { tx ->
            matchesBudget(tx, categoryIds, budget.isAllExpenses)
        }
        val spendIndex = DailySpendIndex(scopedExpenses, zoneId)
        return BudgetRolloverCalculator.buildCycleHistory(
            budget = budget,
            selectedWindow = selectedWindow,
            spendIndex = spendIndex,
            today = today,
            cyclesCount = cyclesCount,
        )
    }

    fun roundUpToCleanLimit(raw: BigDecimal): BigDecimal {
        val value = raw.max(MIN_CLEAN_LIMIT)
        val step = when {
            value < BigDecimal("50") -> BigDecimal("5")
            value < BigDecimal("200") -> BigDecimal("10")
            value < BigDecimal("1000") -> BigDecimal("25")
            value < BigDecimal("5000") -> BigDecimal("50")
            value < BigDecimal("25000") -> BigDecimal("100")
            value < BigDecimal("100000") -> BigDecimal("500")
            value < BigDecimal("1000000") -> BigDecimal("10000")
            else -> BigDecimal("50000")
        }
        return value.divide(step, 0, RoundingMode.CEILING).multiply(step)
    }

    private fun evaluateBudgetInternal(
        budget: Budget,
        expenseTransactions: List<TransactionRecord>,
        window: BudgetCycleWindow,
        today: LocalDate,
        zoneId: ZoneId,
        includeTransactions: Boolean,
    ): BudgetDetailEvaluation {
        val categoryIds = budget.categories.mapTo(hashSetOf(), TransactionCategory::id)
        val scopedExpenses = expenseTransactions.filter { tx ->
            matchesBudget(tx, categoryIds, budget.isAllExpenses)
        }
        val rollover = if (budget.rolloverEnabled) {
            val spendIndex = DailySpendIndex(scopedExpenses, zoneId)
            BudgetRolloverCalculator.computeRollover(budget, window, spendIndex, today)
        } else {
            BigDecimal.ZERO
        }

        val effectiveLimit = budget.amount.add(rollover)
        // Repository already delivers transactions ordered by occurredAt DESC, id DESC.
        val matching = if (includeTransactions) ArrayList<TransactionRecord>() else null
        var spent = BigDecimal.ZERO
        var txCount = 0
        for (tx in scopedExpenses) {
            val date = tx.localDate(zoneId)
            if (!date.isBefore(window.startDate) && !date.isAfter(window.endDate)) {
                spent = spent.add(tx.amount)
                txCount += 1
                matching?.add(tx)
            }
        }

        val remaining = effectiveLimit.subtract(spent)
        val usageRatioBd = computeUsageRatio(spent, effectiveLimit)
        val dailySafeSpend = computeDailySafeSpend(effectiveLimit, remaining, window)
        val projectedSpend = if (window.totalDays > 1) computeProjectedSpend(spent, window) else null
        val thresholdRatio = BigDecimal(budget.alertThresholdPercent.coerceIn(50, 95))
            .divide(HUNDRED, 4, RoundingMode.HALF_UP)

        val summary = BudgetProgressSummary(
            budget = budget,
            window = window,
            baseLimit = budget.amount,
            rolloverAmount = rollover,
            effectiveLimit = effectiveLimit,
            spent = spent,
            remaining = remaining,
            usageRatio = usageRatioBd.toFloat(),
            progressFraction = usageRatioBd.toFloat().coerceIn(0f, 1f),
            usagePercent = usageRatioBd.multiply(HUNDRED).toInt().coerceAtLeast(0),
            dailySafeSpend = dailySafeSpend,
            projectedSpend = projectedSpend,
            projectedVariance = projectedSpend?.let(effectiveLimit::subtract),
            status = resolveHealthStatus(
                spent = spent,
                effectiveLimit = effectiveLimit,
                usageRatio = usageRatioBd,
                thresholdRatio = thresholdRatio,
                window = window,
                projectedSpend = projectedSpend,
            ),
            transactionCount = txCount,
        )
        return BudgetDetailEvaluation(
            summary = summary,
            matchingTransactions = matching.orEmpty(),
        )
    }

    private fun sumExpensesInWindow(
        expenseTransactions: List<TransactionRecord>,
        window: BudgetCycleWindow,
        zoneId: ZoneId,
    ): BigDecimal {
        var total = BigDecimal.ZERO
        for (tx in expenseTransactions) {
            val date = tx.localDate(zoneId)
            if (!date.isBefore(window.startDate) && !date.isAfter(window.endDate)) {
                total = total.add(tx.amount)
            }
        }
        return total
    }

    private fun computeUsageRatio(spent: BigDecimal, limit: BigDecimal): BigDecimal =
        if (limit > BigDecimal.ZERO) {
            spent.divide(limit, 4, RoundingMode.HALF_UP)
        } else if (spent > BigDecimal.ZERO) {
            BigDecimal.ONE
        } else {
            BigDecimal.ZERO
        }

    private fun computeDailySafeSpend(
        effectiveLimit: BigDecimal,
        remaining: BigDecimal,
        window: BudgetCycleWindow,
    ): BigDecimal = when {
        remaining <= BigDecimal.ZERO -> BigDecimal.ZERO
        window.isFutureCycle -> effectiveLimit.divide(BigDecimal(window.totalDays.coerceAtLeast(1)), 2, RoundingMode.DOWN)
        window.isPastCycle -> BigDecimal.ZERO
        else -> remaining.divide(BigDecimal(window.remainingDays.coerceAtLeast(1)), 2, RoundingMode.DOWN)
    }

    private fun computeMixedDailySafeSpend(
        items: List<BudgetProgressSummary>,
        totalRemaining: BigDecimal,
        isPastCycle: Boolean,
        isFutureCycle: Boolean,
    ): BigDecimal {
        if (isPastCycle || (totalRemaining <= BigDecimal.ZERO)) return BigDecimal.ZERO
        val rawSumDailySafe = items.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.dailySafeSpend) }
        if (isFutureCycle) return rawSumDailySafe.setScale(2, RoundingMode.DOWN)
        val sumPositiveRemaining = items.fold(BigDecimal.ZERO) { acc, item ->
            acc.add(item.remaining.coerceAtLeast(BigDecimal.ZERO))
        }
        return if ((sumPositiveRemaining > BigDecimal.ZERO) && (totalRemaining < sumPositiveRemaining)) {
            rawSumDailySafe.multiply(totalRemaining).divide(sumPositiveRemaining, 2, RoundingMode.DOWN)
        } else {
            rawSumDailySafe.min(totalRemaining).setScale(2, RoundingMode.DOWN)
        }
    }

    private fun computeMixedProjectedSpend(
        items: List<BudgetProgressSummary>,
        totalSpent: BigDecimal,
        isCurrentCycle: Boolean,
    ): BigDecimal? {
        if (!isCurrentCycle || (totalSpent <= BigDecimal.ZERO)) return null
        if (items.none { it.projectedSpend != null }) return null
        val rawProjected = items.fold(BigDecimal.ZERO) { acc, item ->
            acc.add(item.projectedSpend ?: item.spent)
        }
        val rawSpent = items.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.spent) }
        return if ((rawSpent > BigDecimal.ZERO) && (totalSpent < rawSpent)) {
            rawProjected.multiply(totalSpent).divide(rawSpent, 2, RoundingMode.HALF_UP)
        } else {
            rawProjected.setScale(2, RoundingMode.HALF_UP)
        }
    }

    private fun computeWeightedTimeProgress(
        items: List<BudgetProgressSummary>,
        fallback: Float,
    ): Float {
        var weightedSum = 0.0
        var totalWeight = 0.0
        for (item in items) {
            val weight = item.effectiveLimit.toDouble().coerceAtLeast(0.0)
            weightedSum += item.window.timeProgressRatio.toDouble() * weight
            totalWeight += weight
        }
        return if (totalWeight > 0.0) {
            (weightedSum / totalWeight).toFloat().coerceIn(0f, 1f)
        } else {
            fallback
        }
    }

    private fun computeProjectedSpend(
        spent: BigDecimal,
        window: BudgetCycleWindow,
    ): BigDecimal? = if (window.isCurrentCycle && (window.elapsedDays >= 1) && (spent > BigDecimal.ZERO)) {
        spent
            .multiply(BigDecimal(window.totalDays))
            .divide(BigDecimal(window.elapsedDays), 2, RoundingMode.HALF_UP)
    } else {
        null
    }

    private fun resolveHealthStatus(
        spent: BigDecimal,
        effectiveLimit: BigDecimal,
        usageRatio: BigDecimal,
        thresholdRatio: BigDecimal,
        window: BudgetCycleWindow,
        projectedSpend: BigDecimal?,
    ): BudgetHealthStatus = when {
        effectiveLimit > BigDecimal.ZERO && spent > effectiveLimit -> BudgetHealthStatus.OVER_BUDGET
        usageRatio >= thresholdRatio -> BudgetHealthStatus.NEAR_LIMIT
        window.isCurrentCycle &&
            usageRatio >= MIN_PACING_USAGE_RATIO &&
            projectedSpend != null &&
            effectiveLimit > BigDecimal.ZERO &&
            projectedSpend > effectiveLimit.multiply(PACING_FAST_BUFFER_MULTIPLIER) -> BudgetHealthStatus.PACING_FAST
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
}
