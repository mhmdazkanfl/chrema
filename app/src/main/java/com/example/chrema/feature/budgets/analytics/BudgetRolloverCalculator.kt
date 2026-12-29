package com.example.chrema.feature.budgets.analytics

import com.example.chrema.data.repository.Budget
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.localDate
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import java.util.TreeMap

/**
 * Date-indexed prefix-sum accumulator allowing O(log D) spend queries over any date range
 * after a single pass over the scoped transactions.
 */
class DailySpendIndex(
    scopedExpenses: List<TransactionRecord>,
    zoneId: ZoneId,
) {
    private val dates: Array<LocalDate>
    private val prefixTotals: Array<BigDecimal>

    init {
        val byDate = TreeMap<LocalDate, BigDecimal>()
        for (tx in scopedExpenses) {
            val date = tx.localDate(zoneId)
            byDate[date] = (byDate[date] ?: BigDecimal.ZERO).add(tx.amount)
        }
        dates = Array(byDate.size) { LocalDate.EPOCH }
        prefixTotals = Array(byDate.size + 1) { BigDecimal.ZERO }
        var index = 0
        var running = BigDecimal.ZERO
        for ((date, amount) in byDate) {
            dates[index] = date
            running = running.add(amount)
            prefixTotals[index + 1] = running
            index += 1
        }
    }

    fun sumBetween(startInclusive: LocalDate, endInclusive: LocalDate): BigDecimal {
        if (dates.isEmpty() || endInclusive.isBefore(startInclusive)) return BigDecimal.ZERO
        val fromIdx = lowerBound(startInclusive)
        val toIdx = upperBound(endInclusive)
        if (toIdx <= fromIdx) return BigDecimal.ZERO
        return prefixTotals[toIdx].subtract(prefixTotals[fromIdx])
    }

    private fun lowerBound(target: LocalDate): Int {
        var low = 0
        var high = dates.size
        while (low < high) {
            val mid = (low + high) ushr 1
            if (dates[mid].isBefore(target)) low = mid + 1 else high = mid
        }
        return low
    }

    private fun upperBound(target: LocalDate): Int {
        var low = 0
        var high = dates.size
        while (low < high) {
            val mid = (low + high) ushr 1
            if (!dates[mid].isAfter(target)) low = mid + 1 else high = mid
        }
        return low
    }
}

object BudgetRolloverCalculator {

    private const val MAX_ROLLOVER_LOOKBACK_CYCLES = 12

    fun computeRollover(
        budget: Budget,
        targetWindow: BudgetCycleWindow,
        spendIndex: DailySpendIndex,
        today: LocalDate,
    ): BigDecimal {
        if (!budget.rolloverEnabled || targetWindow.isFutureCycle || !targetWindow.startDate.isAfter(budget.startDate)) {
            return BigDecimal.ZERO
        }

        val previousWindows = collectLookbackWindows(budget, targetWindow, today)
        var carry = BigDecimal.ZERO
        for (i in previousWindows.indices.reversed()) {
            val pastWindow = previousWindows[i]
            if (!pastWindow.isPastCycle) continue
            val spent = spendIndex.sumBetween(pastWindow.startDate, pastWindow.endDate)
            carry = budget.amount.add(carry).subtract(spent).coerceAtLeast(BigDecimal.ZERO)
        }
        return carry
    }

    fun buildCycleHistory(
        budget: Budget,
        selectedWindow: BudgetCycleWindow,
        spendIndex: DailySpendIndex,
        today: LocalDate,
        cyclesCount: Int = 6,
    ): List<BudgetCycleHistoryEntry> {
        if (cyclesCount <= 0) return emptyList()

        val historyNewestFirst = ArrayList<BudgetCycleWindow>(cyclesCount)
        var cursor = selectedWindow
        repeat(cyclesCount) {
            historyNewestFirst.add(cursor)
            cursor = BudgetCycleCalculator.previousCycleWindow(
                period = budget.period,
                resetDay = budget.resetDay,
                resetMonth = budget.resetMonth,
                current = cursor,
                today = today,
            )
        }

        val historyChronological = historyNewestFirst.reversed()
        var carry = if (budget.rolloverEnabled) {
            computeRollover(
                budget = budget,
                targetWindow = historyChronological.first(),
                spendIndex = spendIndex,
                today = today,
            )
        } else {
            BigDecimal.ZERO
        }

        val entries = ArrayList<BudgetCycleHistoryEntry>(historyChronological.size)
        for (window in historyChronological) {
            val effectiveCarry = if (budget.rolloverEnabled && !window.isFutureCycle && window.startDate.isAfter(budget.startDate)) {
                carry
            } else {
                BigDecimal.ZERO
            }
            val effectiveLimit = budget.amount.add(effectiveCarry)
            val spent = spendIndex.sumBetween(window.startDate, window.endDate)
            entries.add(
                BudgetCycleHistoryEntry(
                    window = window,
                    effectiveLimit = effectiveLimit,
                    spent = spent,
                    isSelected = window.startDate == selectedWindow.startDate,
                ),
            )
            if (budget.rolloverEnabled && window.isPastCycle && !window.endDate.isBefore(budget.startDate)) {
                carry = effectiveLimit.subtract(spent).coerceAtLeast(BigDecimal.ZERO)
            } else {
                carry = BigDecimal.ZERO
            }
        }
        return entries
    }

    private fun collectLookbackWindows(
        budget: Budget,
        targetWindow: BudgetCycleWindow,
        today: LocalDate,
    ): List<BudgetCycleWindow> {
        val windows = ArrayList<BudgetCycleWindow>(MAX_ROLLOVER_LOOKBACK_CYCLES)
        var cursor = BudgetCycleCalculator.previousCycleWindow(
            period = budget.period,
            resetDay = budget.resetDay,
            resetMonth = budget.resetMonth,
            current = targetWindow,
            today = today,
        )
        var depth = 0
        while (!cursor.endDate.isBefore(budget.startDate) && depth < MAX_ROLLOVER_LOOKBACK_CYCLES) {
            windows.add(cursor)
            if (!cursor.startDate.isAfter(budget.startDate)) break
            cursor = BudgetCycleCalculator.previousCycleWindow(
                period = budget.period,
                resetDay = budget.resetDay,
                resetMonth = budget.resetMonth,
                current = cursor,
                today = today,
            )
            depth += 1
        }
        return windows
    }
}
