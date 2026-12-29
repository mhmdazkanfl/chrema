package com.example.chrema.feature.budgets.analytics

import com.example.chrema.data.local.entity.BudgetPeriod
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.DayOfWeek
import java.time.Duration as JavaDuration
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.time.Duration.Companion.milliseconds

object BudgetCycleCalculator {

    fun observeToday(zoneId: ZoneId = ZoneId.systemDefault()): Flow<LocalDate> = flow {
        while (true) {
            val now = ZonedDateTime.now(zoneId)
            val today = now.toLocalDate()
            emit(today)
            val nextMidnight = today.plusDays(1).atStartOfDay(zoneId)
            val delayMillis = JavaDuration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L)
            delay(delayMillis.milliseconds)
        }
    }.distinctUntilChanged()

    fun resolveCycleWindow(
        period: BudgetPeriod,
        resetDay: Int,
        resetMonth: Int,
        selectedMonth: YearMonth,
        today: LocalDate,
    ): BudgetCycleWindow {
        val currentMonth = YearMonth.from(today)

        val (startDate, endDate) = when (period) {
            BudgetPeriod.DAILY -> {
                val anchorDate = when {
                    selectedMonth == currentMonth -> today
                    selectedMonth.isBefore(currentMonth) -> selectedMonth.atEndOfMonth()
                    else -> selectedMonth.atDay(1)
                }
                anchorDate to anchorDate
            }

            BudgetPeriod.WEEKLY -> {
                val targetDayOfWeek = DayOfWeek.of(resetDay.coerceIn(1, 7))
                val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(targetDayOfWeek))
                val weekStart = when {
                    selectedMonth == currentMonth -> currentWeekStart
                    selectedMonth.isBefore(currentMonth) -> {
                        val candidate = selectedMonth.atEndOfMonth().with(TemporalAdjusters.previousOrSame(targetDayOfWeek))
                        if (!candidate.isBefore(currentWeekStart)) candidate.minusWeeks(1) else candidate
                    }
                    else -> {
                        val candidate = selectedMonth.atDay(1).with(TemporalAdjusters.previousOrSame(targetDayOfWeek))
                        if (!candidate.isAfter(currentWeekStart)) candidate.plusWeeks(1) else candidate
                    }
                }
                weekStart to weekStart.plusDays(6)
            }

            BudgetPeriod.MONTHLY -> {
                val safeResetDay = resetDay.coerceIn(1, 31)
                if (safeResetDay == 1) {
                    selectedMonth.atDay(1) to selectedMonth.atEndOfMonth()
                } else {
                    val thisMonthReset = monthlyCycleStart(currentMonth, safeResetDay)
                    val currentStartMonth = if (!today.isBefore(thisMonthReset)) {
                        currentMonth
                    } else {
                        currentMonth.minusMonths(1)
                    }
                    val monthDelta = ChronoUnit.MONTHS.between(currentMonth, selectedMonth)
                    val startMonth = currentStartMonth.plusMonths(monthDelta)
                    val start = monthlyCycleStart(startMonth, safeResetDay)
                    val end = monthlyCycleStart(startMonth.plusMonths(1), safeResetDay).minusDays(1)
                    start to end
                }
            }

            BudgetPeriod.YEARLY -> {
                val safeMonth = resetMonth.coerceIn(1, 12)
                val safeDay = resetDay.coerceIn(1, 31)
                val anchorDate = if (selectedMonth == currentMonth) today else selectedMonth.atEndOfMonth()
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
    ): BudgetCycleWindow = shiftCycleWindow(
        period = period,
        resetDay = resetDay,
        resetMonth = resetMonth,
        base = current,
        offset = -1,
        today = today,
    )

    fun shiftCycleWindow(
        period: BudgetPeriod,
        resetDay: Int,
        resetMonth: Int,
        base: BudgetCycleWindow,
        offset: Int,
        today: LocalDate,
    ): BudgetCycleWindow {
        if (offset == 0) return buildWindow(base.startDate, base.endDate, today)
        val (startDate, endDate) = when (period) {
            BudgetPeriod.DAILY -> {
                val targetDay = base.startDate.plusDays(offset.toLong())
                targetDay to targetDay
            }

            BudgetPeriod.WEEKLY -> {
                val start = base.startDate.plusWeeks(offset.toLong())
                start to start.plusDays(6)
            }

            BudgetPeriod.MONTHLY -> {
                val safeResetDay = resetDay.coerceIn(1, 31)
                val targetMonth = YearMonth.from(base.startDate).plusMonths(offset.toLong())
                val start = monthlyCycleStart(targetMonth, safeResetDay)
                val end = monthlyCycleStart(targetMonth.plusMonths(1), safeResetDay).minusDays(1)
                start to end
            }

            BudgetPeriod.YEARLY -> {
                val safeMonth = resetMonth.coerceIn(1, 12)
                val safeDay = resetDay.coerceIn(1, 31)
                val targetYear = base.startDate.year + offset
                val start = yearlyCycleStart(targetYear, safeMonth, safeDay)
                val end = yearlyCycleStart(targetYear + 1, safeMonth, safeDay).minusDays(1)
                start to end
            }
        }
        return buildWindow(startDate = startDate, endDate = endDate, today = today)
    }

    fun cycleOffsetBetween(
        period: BudgetPeriod,
        fromWindow: BudgetCycleWindow,
        toWindow: BudgetCycleWindow,
    ): Int = when (period) {
        BudgetPeriod.DAILY -> ChronoUnit.DAYS.between(fromWindow.startDate, toWindow.startDate).toInt()
        BudgetPeriod.WEEKLY -> (ChronoUnit.DAYS.between(fromWindow.startDate, toWindow.startDate) / 7L).toInt()
        BudgetPeriod.MONTHLY -> ChronoUnit.MONTHS.between(
            YearMonth.from(fromWindow.startDate),
            YearMonth.from(toWindow.startDate),
        ).toInt()
        BudgetPeriod.YEARLY -> toWindow.startDate.year - fromWindow.startDate.year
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
