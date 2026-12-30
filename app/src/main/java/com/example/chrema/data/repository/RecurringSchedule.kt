package com.example.chrema.data.repository

import com.example.chrema.data.local.entity.RecurringFrequencyUnit
import com.example.chrema.data.local.entity.RecurringStatus
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

private val DAYS_PER_MONTH = BigDecimal("30.4375")
private val WEEKS_PER_MONTH = BigDecimal("4.3482142857")
private val MONTHS_PER_YEAR = BigDecimal("12")
private val DAYS_PER_YEAR = BigDecimal("365.25")
private val WEEKS_PER_YEAR = BigDecimal("52.1785714286")
private const val MAX_MONTH_PROJECTION_STEPS = 48

fun advanceScheduledDate(
    current: LocalDate,
    unit: RecurringFrequencyUnit,
    intervalCount: Int,
    anchorDayOfMonth: Int? = null,
): LocalDate {
    val safeInterval = intervalCount.coerceAtLeast(1)
    return when (unit) {
        RecurringFrequencyUnit.DAY -> current.plusDays(safeInterval.toLong())
        RecurringFrequencyUnit.WEEK -> current.plusWeeks(safeInterval.toLong())
        RecurringFrequencyUnit.MONTH -> {
            val targetMonth = YearMonth.from(current).plusMonths(safeInterval.toLong())
            val targetDay = (anchorDayOfMonth ?: current.dayOfMonth)
                .coerceIn(1, targetMonth.lengthOfMonth())
            targetMonth.atDay(targetDay)
        }
        RecurringFrequencyUnit.YEAR -> {
            val targetMonth = YearMonth.of(current.year + safeInterval, current.month)
            val targetDay = (anchorDayOfMonth ?: current.dayOfMonth)
                .coerceIn(1, targetMonth.lengthOfMonth())
            targetMonth.atDay(targetDay)
        }
    }
}

fun shouldCompleteSchedule(
    nextDueDate: LocalDate,
    completedCount: Int,
    endDate: LocalDate?,
    totalOccurrences: Int?,
): Boolean {
    if ((totalOccurrences != null) && (completedCount >= totalOccurrences)) {
        return true
    }
    if ((endDate != null) && nextDueDate.isAfter(endDate)) {
        return true
    }
    return false
}

fun computeNextDueAfterResume(
    currentNextDue: LocalDate,
    today: LocalDate,
    unit: RecurringFrequencyUnit,
    intervalCount: Int,
    anchorDayOfMonth: Int?,
    endDate: LocalDate?,
): LocalDate {
    var candidate = currentNextDue
    var safety = 0
    while (candidate.isBefore(today) && (safety < 500)) {
        val next = advanceScheduledDate(
            current = candidate,
            unit = unit,
            intervalCount = intervalCount,
            anchorDayOfMonth = anchorDayOfMonth,
        )
        if ((endDate != null) && next.isAfter(endDate)) {
            return next
        }
        candidate = next
        safety++
    }
    return candidate
}

fun monthlyEquivalent(
    amount: BigDecimal,
    unit: RecurringFrequencyUnit,
    intervalCount: Int,
): BigDecimal {
    val safeAmount = amount.coerceAtLeast(BigDecimal.ZERO)
    if (safeAmount.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
    val interval = BigDecimal.valueOf(intervalCount.coerceAtLeast(1).toLong())
    return when (unit) {
        RecurringFrequencyUnit.DAY ->
            safeAmount.multiply(DAYS_PER_MONTH).divide(interval, 2, RoundingMode.HALF_UP)
        RecurringFrequencyUnit.WEEK ->
            safeAmount.multiply(WEEKS_PER_MONTH).divide(interval, 2, RoundingMode.HALF_UP)
        RecurringFrequencyUnit.MONTH ->
            safeAmount.divide(interval, 2, RoundingMode.HALF_UP)
        RecurringFrequencyUnit.YEAR ->
            safeAmount.divide(MONTHS_PER_YEAR.multiply(interval), 2, RoundingMode.HALF_UP)
    }
}

fun annualEquivalent(
    amount: BigDecimal,
    unit: RecurringFrequencyUnit,
    intervalCount: Int,
): BigDecimal {
    val safeAmount = amount.coerceAtLeast(BigDecimal.ZERO)
    if (safeAmount.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
    val interval = BigDecimal.valueOf(intervalCount.coerceAtLeast(1).toLong())
    return when (unit) {
        RecurringFrequencyUnit.DAY ->
            safeAmount.multiply(DAYS_PER_YEAR).divide(interval, 2, RoundingMode.HALF_UP)
        RecurringFrequencyUnit.WEEK ->
            safeAmount.multiply(WEEKS_PER_YEAR).divide(interval, 2, RoundingMode.HALF_UP)
        RecurringFrequencyUnit.MONTH ->
            safeAmount.multiply(MONTHS_PER_YEAR).divide(interval, 2, RoundingMode.HALF_UP)
        RecurringFrequencyUnit.YEAR ->
            safeAmount.divide(interval, 2, RoundingMode.HALF_UP)
    }
}

fun projectUpcomingDates(
    rule: RecurringRule,
    maxCount: Int = 4,
    zoneId: ZoneId = ZoneId.systemDefault(),
): List<LocalDate> {
    if ((rule.status != RecurringStatus.ACTIVE) || (maxCount <= 0)) return emptyList()
    val endDate = rule.endDate(zoneId)
    val remainingCycles = rule.totalOccurrences?.let { total ->
        (total - rule.completedOccurrences).coerceAtLeast(0)
    }
    val limit = if (remainingCycles != null) minOf(maxCount, remainingCycles) else maxCount
    if (limit <= 0) return emptyList()

    val result = ArrayList<LocalDate>(limit)
    var cursor = rule.nextDueDate(zoneId)
    while (result.size < limit) {
        if ((endDate != null) && cursor.isAfter(endDate)) break
        result.add(cursor)
        cursor = advanceScheduledDate(
            current = cursor,
            unit = rule.frequencyUnit,
            intervalCount = rule.intervalCount,
            anchorDayOfMonth = rule.anchorDayOfMonth,
        )
    }
    return result
}

fun projectScheduledDatesInMonth(
    rule: RecurringRule,
    yearMonth: YearMonth,
    zoneId: ZoneId = ZoneId.systemDefault(),
): List<LocalDate> {
    if (rule.status != RecurringStatus.ACTIVE) return emptyList()
    val monthStart = yearMonth.atDay(1)
    val monthEnd = yearMonth.atEndOfMonth()
    val endDate = rule.endDate(zoneId)
    val remainingCycles = rule.totalOccurrences?.let { total ->
        (total - rule.completedOccurrences).coerceAtLeast(0)
    }
    if ((remainingCycles != null) && (remainingCycles <= 0)) return emptyList()

    var cursor = rule.nextDueDate(zoneId)
    var steps = 0
    var projectedCycleIndex = 0
    val matches = mutableListOf<LocalDate>()

    while (!cursor.isAfter(monthEnd) && (steps < MAX_MONTH_PROJECTION_STEPS)) {
        if ((endDate != null) && cursor.isAfter(endDate)) break
        if ((remainingCycles != null) && (projectedCycleIndex >= remainingCycles)) break

        if (!cursor.isBefore(monthStart)) {
            matches.add(cursor)
        }
        cursor = advanceScheduledDate(
            current = cursor,
            unit = rule.frequencyUnit,
            intervalCount = rule.intervalCount,
            anchorDayOfMonth = rule.anchorDayOfMonth,
        )
        projectedCycleIndex++
        steps++
    }
    return matches
}
