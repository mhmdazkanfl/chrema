package com.example.chrema.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.formatYearMonthSkeleton
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

@Immutable
sealed interface PeriodDateFilter {
    @Immutable
    data class Month(val yearMonth: YearMonth) : PeriodDateFilter
    data object Today : PeriodDateFilter
    data object Past7Days : PeriodDateFilter
    data object Past30Days : PeriodDateFilter
    data object ThisYear : PeriodDateFilter
    data object AllTime : PeriodDateFilter

    @Immutable
    data class CustomRange(
        val startDate: LocalDate,
        val endDate: LocalDate,
    ) : PeriodDateFilter
}

fun PeriodDateFilter.matches(
    date: LocalDate,
    today: LocalDate,
): Boolean = when (this) {
    is PeriodDateFilter.Month -> YearMonth.from(date) == yearMonth
    PeriodDateFilter.Today -> date == today
    PeriodDateFilter.Past7Days -> {
        val start = today.minusDays(6)
        !date.isBefore(start) && !date.isAfter(today)
    }
    PeriodDateFilter.Past30Days -> {
        val start = today.minusDays(29)
        !date.isBefore(start) && !date.isAfter(today)
    }
    PeriodDateFilter.ThisYear -> date.year == today.year
    PeriodDateFilter.AllTime -> true
    is PeriodDateFilter.CustomRange -> {
        val start = minOf(startDate, endDate)
        val end = maxOf(startDate, endDate)
        !date.isBefore(start) && !date.isAfter(end)
    }
}

@Composable
fun formatPeriodLabel(
    filter: PeriodDateFilter,
    today: LocalDate,
    locale: Locale,
): String = when (filter) {
    is PeriodDateFilter.Month -> formatYearMonthSkeleton(
        yearMonth = filter.yearMonth,
        skeleton = "yMMMM",
        locale = locale,
    )
    PeriodDateFilter.Today -> stringResource(R.string.period_today)
    PeriodDateFilter.Past7Days -> stringResource(R.string.period_past_7_days)
    PeriodDateFilter.Past30Days -> stringResource(R.string.period_past_30_days)
    PeriodDateFilter.ThisYear -> stringResource(R.string.period_this_year)
    PeriodDateFilter.AllTime -> stringResource(R.string.period_all_time)
    is PeriodDateFilter.CustomRange -> {
        val start = minOf(filter.startDate, filter.endDate)
        val end = maxOf(filter.startDate, filter.endDate)
        val skeleton = if ((start.year == today.year) && (end.year == today.year)) {
            "MMMd"
        } else {
            "yMMMd"
        }
        val startText = formatDateSkeleton(date = start, skeleton = skeleton, locale = locale)
        val endText = formatDateSkeleton(date = end, skeleton = skeleton, locale = locale)
        if (start == end) {
            startText
        } else {
            stringResource(R.string.period_date_range_format, startText, endText)
        }
    }
}
