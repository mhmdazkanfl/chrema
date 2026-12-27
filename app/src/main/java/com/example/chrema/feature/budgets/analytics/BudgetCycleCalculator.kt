package com.example.chrema.feature.budgets.analytics

import com.example.chrema.data.local.entity.BudgetPeriod
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

object BudgetCycleCalculator {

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

    fun buildWindow(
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

    private fun monthlyCycleStart(yearMonth: YearMonth, resetDay: Int): LocalDate =
        yearMonth.atDay(resetDay.coerceIn(1, yearMonth.lengthOfMonth()))

    private fun yearlyCycleStart(year: Int, resetMonth: Int, resetDay: Int): LocalDate {
        val yearMonth = YearMonth.of(year, resetMonth.coerceIn(1, 12))
        return yearMonth.atDay(resetDay.coerceIn(1, yearMonth.lengthOfMonth()))
    }
}
