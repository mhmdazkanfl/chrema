package com.example.chrema.feature.budgets.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.formatYearMonthSkeleton
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.feature.budgets.analytics.BudgetCycleWindow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

fun formatMonthHeader(
    yearMonth: YearMonth,
    locale: Locale,
): String = formatYearMonthSkeleton(yearMonth = yearMonth, skeleton = "yMMMM", locale = locale)

fun formatYearlyResetDate(
    resetMonth: Int,
    resetDay: Int,
    locale: Locale,
): String {
    val safeMonth = Month.of(resetMonth.coerceIn(1, 12))
    val safeDay = resetDay.coerceIn(1, safeMonth.maxLength())
    // Leap year ensures Feb 29 formats cleanly.
    return formatDateSkeleton(date = LocalDate.of(2024, safeMonth, safeDay), skeleton = "MMMMd", locale = locale)
}

fun formatCycleWindowCompact(
    period: BudgetPeriod,
    window: BudgetCycleWindow,
    locale: Locale,
    resetDay: Int = 1,
    resetMonth: Int = 1,
): String = when (period) {
    BudgetPeriod.DAILY -> formatDateSkeleton(window.startDate, "MMMd", locale)
    BudgetPeriod.WEEKLY -> "${formatDateSkeleton(window.startDate, "MMMd", locale)} – ${formatDateSkeleton(window.endDate, "MMMd", locale)}"
    BudgetPeriod.MONTHLY -> if (resetDay <= 1) {
        formatDateSkeleton(window.startDate, "yMMM", locale)
    } else {
        "${formatDateSkeleton(window.startDate, "MMMd", locale)} – ${formatDateSkeleton(window.endDate, "MMMd", locale)}"
    }
    BudgetPeriod.YEARLY -> if ((resetMonth <= 1) && (resetDay <= 1)) {
        window.startDate.year.toString()
    } else {
        "${formatDateSkeleton(window.startDate, "yMMMd", locale)} – ${formatDateSkeleton(window.endDate, "yMMMd", locale)}"
    }
}

fun formatShortHistoryLabel(
    period: BudgetPeriod,
    window: BudgetCycleWindow,
    locale: Locale,
): String = when (period) {
    BudgetPeriod.DAILY,
    BudgetPeriod.WEEKLY,
    -> formatDateSkeleton(window.startDate, "Md", locale)
    BudgetPeriod.MONTHLY -> formatDateSkeleton(window.startDate, "MMM", locale)
    BudgetPeriod.YEARLY -> "'${window.startDate.year.toString().takeLast(2)}"
}

fun formatShortDate(
    date: LocalDate,
    locale: Locale,
): String = formatDateSkeleton(date = date, skeleton = "MMMd", locale = locale)

@Composable
fun formatBudgetResetSummary(
    period: BudgetPeriod,
    resetDay: Int,
    resetMonth: Int,
    locale: Locale,
): String = when (period) {
    BudgetPeriod.DAILY -> stringResource(R.string.budgets_reset_daily_summary)
    BudgetPeriod.WEEKLY -> {
        val dayName = remember(resetDay, locale) {
            DayOfWeek.of(resetDay.coerceIn(1, 7)).getDisplayName(TextStyle.FULL_STANDALONE, locale)
        }
        stringResource(R.string.budgets_reset_weekly_summary, dayName)
    }
    BudgetPeriod.MONTHLY -> stringResource(R.string.budgets_reset_monthly_summary, resetDay.coerceIn(1, 31))
    BudgetPeriod.YEARLY -> {
        val dateText = remember(resetMonth, resetDay, locale) {
            formatYearlyResetDate(resetMonth = resetMonth, resetDay = resetDay, locale = locale)
        }
        stringResource(R.string.budgets_reset_yearly_summary, dateText)
    }
}
