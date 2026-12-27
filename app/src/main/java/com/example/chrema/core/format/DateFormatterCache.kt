package com.example.chrema.core.format

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalLocale
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private data class DateFormatterKey(
    val locale: Locale,
    val skeleton: String,
)

private val dateFormatterCache = ConcurrentHashMap<DateFormatterKey, DateTimeFormatter>()

fun cachedDateTimeFormatter(
    skeleton: String,
    locale: Locale = Locale.getDefault(),
): DateTimeFormatter = dateFormatterCache.getOrPut(DateFormatterKey(locale, skeleton)) {
    val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
    DateTimeFormatter.ofPattern(pattern, locale)
}

fun formatDateSkeleton(
    date: LocalDate,
    skeleton: String,
    locale: Locale = Locale.getDefault(),
): String = date.format(cachedDateTimeFormatter(skeleton = skeleton, locale = locale))

fun formatYearMonthSkeleton(
    yearMonth: YearMonth,
    skeleton: String,
    locale: Locale = Locale.getDefault(),
): String = yearMonth.atDay(1).format(cachedDateTimeFormatter(skeleton = skeleton, locale = locale))

@Composable
@ReadOnlyComposable
fun rememberAppLocale(): Locale = LocalLocale.current.platformLocale
