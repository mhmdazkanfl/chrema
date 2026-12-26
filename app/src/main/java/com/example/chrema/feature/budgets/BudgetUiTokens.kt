package com.example.chrema.feature.budgets

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.example.chrema.R
import com.example.chrema.data.local.entity.BudgetAccentTone
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val BudgetSingleRowShape = RoundedCornerShape(22.dp)
private val BudgetTopRowShape = RoundedCornerShape(
    topStart = 22.dp,
    topEnd = 22.dp,
    bottomStart = 8.dp,
    bottomEnd = 8.dp,
)
private val BudgetMiddleRowShape = RoundedCornerShape(8.dp)
private val BudgetBottomRowShape = RoundedCornerShape(
    topStart = 8.dp,
    topEnd = 8.dp,
    bottomStart = 22.dp,
    bottomEnd = 22.dp,
)

fun budgetListRowShape(index: Int, count: Int): Shape = when {
    count <= 1 -> BudgetSingleRowShape
    index == 0 -> BudgetTopRowShape
    index == (count - 1) -> BudgetBottomRowShape
    else -> BudgetMiddleRowShape
}

@Immutable
data class BudgetTonePalette(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
)

@Immutable
data class BudgetStatusPalette(
    val indicator: Color,
    val track: Color,
    val badgeContainer: Color,
    val badgeContent: Color,
)

const val DEFAULT_CUSTOM_ACCENT_COLOR_ARGB: Int = 0xFF00897B.toInt()

fun formatHexColor(colorArgb: Int): String =
    "#%06X".format(Locale.US, colorArgb and 0x00FFFFFF)

private fun customTonePalette(
    seedColorArgb: Int,
    darkTheme: Boolean,
): BudgetTonePalette {
    val opaqueArgb = seedColorArgb or 0xFF000000.toInt()
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(opaqueArgb, hsl)
    val hue = hsl[0]
    val sat = hsl[1]
    val light = hsl[2]
    val isNeutral = sat < 0.08f

    return if (darkTheme) {
        val accentSat = if (isNeutral) sat else sat.coerceIn(0.45f, 0.90f)
        val containerSat = if (isNeutral) sat else (sat * 0.68f).coerceIn(0.24f, 0.74f)
        val onContainerSat = if (isNeutral) sat else (sat * 0.85f).coerceIn(0.32f, 0.90f)
        BudgetTonePalette(
            accent = Color(ColorUtils.HSLToColor(floatArrayOf(hue, accentSat, 0.78f))),
            container = Color(ColorUtils.HSLToColor(floatArrayOf(hue, containerSat, 0.27f))),
            onContainer = Color(ColorUtils.HSLToColor(floatArrayOf(hue, onContainerSat, 0.92f))),
        )
    } else {
        val accentSat = if (isNeutral) sat else sat.coerceIn(0.42f, 0.92f)
        val accentLight = if (isNeutral) light.coerceIn(0.26f, 0.50f) else light.coerceIn(0.30f, 0.48f)
        val containerSat = if (isNeutral) sat else (sat * 0.78f).coerceIn(0.28f, 0.86f)
        val onContainerSat = if (isNeutral) sat else (sat * 0.92f).coerceIn(0.42f, 0.95f)
        BudgetTonePalette(
            accent = Color(ColorUtils.HSLToColor(floatArrayOf(hue, accentSat, accentLight))),
            container = Color(ColorUtils.HSLToColor(floatArrayOf(hue, containerSat, 0.89f))),
            onContainer = Color(ColorUtils.HSLToColor(floatArrayOf(hue, onContainerSat, 0.16f))),
        )
    }
}

@Composable
fun budgetTonePalette(
    tone: BudgetAccentTone,
    customColorArgb: Int? = null,
): BudgetTonePalette {
    val darkTheme = isSystemInDarkTheme()
    val scheme = MaterialTheme.colorScheme
    return when (tone) {
        BudgetAccentTone.EMERALD -> BudgetTonePalette(
            accent = scheme.primary,
            container = scheme.primaryContainer,
            onContainer = scheme.onPrimaryContainer,
        )

        BudgetAccentTone.GOLD -> BudgetTonePalette(
            accent = scheme.tertiary,
            container = scheme.tertiaryContainer,
            onContainer = scheme.onTertiaryContainer,
        )

        BudgetAccentTone.COBALT -> if (darkTheme) {
            BudgetTonePalette(
                accent = Color(0xFFACC7FF),
                container = Color(0xFF09458E),
                onContainer = Color(0xFFD7E2FF),
            )
        } else {
            BudgetTonePalette(
                accent = Color(0xFF2E5DA8),
                container = Color(0xFFD7E2FF),
                onContainer = Color(0xFF001B3F),
            )
        }

        BudgetAccentTone.PLUM -> if (darkTheme) {
            BudgetTonePalette(
                accent = Color(0xFFE0B8F6),
                container = Color(0xFF5A3370),
                onContainer = Color(0xFFF4DAFF),
            )
        } else {
            BudgetTonePalette(
                accent = Color(0xFF744B8B),
                container = Color(0xFFF4DAFF),
                onContainer = Color(0xFF2C0841),
            )
        }

        BudgetAccentTone.CORAL -> if (darkTheme) {
            BudgetTonePalette(
                accent = Color(0xFFFFB4A1),
                container = Color(0xFF7B3221),
                onContainer = Color(0xFFFFDBD1),
            )
        } else {
            BudgetTonePalette(
                accent = Color(0xFFA64B37),
                container = Color(0xFFFFDBD1),
                onContainer = Color(0xFF3C0A00),
            )
        }

        BudgetAccentTone.SLATE -> BudgetTonePalette(
            accent = scheme.secondary,
            container = scheme.secondaryContainer,
            onContainer = scheme.onSecondaryContainer,
        )

        BudgetAccentTone.CUSTOM -> remember(customColorArgb, darkTheme) {
            customTonePalette(
                seedColorArgb = customColorArgb ?: DEFAULT_CUSTOM_ACCENT_COLOR_ARGB,
                darkTheme = darkTheme,
            )
        }
    }
}

@Composable
fun budgetStatusPalette(status: BudgetHealthStatus): BudgetStatusPalette {
    val scheme = MaterialTheme.colorScheme
    val (income, _, incomeContainer, onIncomeContainer, expense, _, expenseContainer, onExpenseContainer) =
        ChremaThemeDefaults.extendedColors
    return when (status) {
        BudgetHealthStatus.ON_TRACK -> BudgetStatusPalette(
            indicator = income,
            track = incomeContainer.copy(alpha = 0.55f),
            badgeContainer = incomeContainer,
            badgeContent = onIncomeContainer,
        )

        BudgetHealthStatus.PACING_FAST,
        BudgetHealthStatus.NEAR_LIMIT,
        -> BudgetStatusPalette(
            indicator = scheme.tertiary,
            track = scheme.tertiaryContainer.copy(alpha = 0.65f),
            badgeContainer = scheme.tertiaryContainer,
            badgeContent = scheme.onTertiaryContainer,
        )

        BudgetHealthStatus.OVER_BUDGET -> BudgetStatusPalette(
            indicator = expense,
            track = expenseContainer.copy(alpha = 0.70f),
            badgeContainer = expenseContainer,
            badgeContent = onExpenseContainer,
        )
    }
}

@StringRes
fun BudgetPeriod.labelRes(): Int = when (this) {
    BudgetPeriod.DAILY -> R.string.budgets_period_daily
    BudgetPeriod.WEEKLY -> R.string.budgets_period_weekly
    BudgetPeriod.MONTHLY -> R.string.budgets_period_monthly
    BudgetPeriod.YEARLY -> R.string.budgets_period_yearly
}

@StringRes
fun BudgetHealthStatus.labelRes(): Int = when (this) {
    BudgetHealthStatus.ON_TRACK -> R.string.budgets_status_on_track
    BudgetHealthStatus.PACING_FAST -> R.string.budgets_status_pacing_fast
    BudgetHealthStatus.NEAR_LIMIT -> R.string.budgets_status_near_limit
    BudgetHealthStatus.OVER_BUDGET -> R.string.budgets_status_over_budget
}

@StringRes
fun BudgetAccentTone.labelRes(): Int = when (this) {
    BudgetAccentTone.EMERALD -> R.string.budget_form_accent_emerald
    BudgetAccentTone.GOLD -> R.string.budget_form_accent_gold
    BudgetAccentTone.COBALT -> R.string.budget_form_accent_cobalt
    BudgetAccentTone.PLUM -> R.string.budget_form_accent_plum
    BudgetAccentTone.CORAL -> R.string.budget_form_accent_coral
    BudgetAccentTone.SLATE -> R.string.budget_form_accent_slate
    BudgetAccentTone.CUSTOM -> R.string.budget_form_accent_custom
}

@StringRes
fun BudgetSortField.labelRes(): Int = when (this) {
    BudgetSortField.PRIORITY -> R.string.budgets_sort_priority
    BudgetSortField.USAGE -> R.string.budgets_sort_usage
    BudgetSortField.SPENT -> R.string.budgets_sort_spent
    BudgetSortField.REMAINING -> R.string.budgets_sort_remaining
    BudgetSortField.NAME -> R.string.budgets_sort_name
}

@StringRes
fun BudgetSortField.descriptionRes(): Int = when (this) {
    BudgetSortField.PRIORITY -> R.string.budgets_sort_priority_desc
    BudgetSortField.USAGE -> R.string.budgets_sort_usage_desc
    BudgetSortField.SPENT -> R.string.budgets_sort_spent_desc
    BudgetSortField.REMAINING -> R.string.budgets_sort_remaining_desc
    BudgetSortField.NAME -> R.string.budgets_sort_name_desc
}

@DrawableRes
fun BudgetSortField.iconRes(): Int = when (this) {
    BudgetSortField.PRIORITY -> R.drawable.ic_notifications
    BudgetSortField.USAGE -> R.drawable.ic_trending_up
    BudgetSortField.SPENT -> R.drawable.ic_payments
    BudgetSortField.REMAINING -> R.drawable.ic_budgets_outlined
    BudgetSortField.NAME -> R.drawable.ic_notes
}

@StringRes
fun BudgetSortField.directionDescriptionRes(direction: BudgetSortDirection): Int = when (this) {
    BudgetSortField.PRIORITY -> when (direction) {
        BudgetSortDirection.DESCENDING -> R.string.budgets_sort_order_priority_desc
        BudgetSortDirection.ASCENDING -> R.string.budgets_sort_order_priority_asc
    }

    BudgetSortField.USAGE -> when (direction) {
        BudgetSortDirection.DESCENDING -> R.string.budgets_sort_order_usage_desc
        BudgetSortDirection.ASCENDING -> R.string.budgets_sort_order_usage_asc
    }

    BudgetSortField.SPENT -> when (direction) {
        BudgetSortDirection.DESCENDING -> R.string.budgets_sort_order_spent_desc
        BudgetSortDirection.ASCENDING -> R.string.budgets_sort_order_spent_asc
    }

    BudgetSortField.REMAINING -> when (direction) {
        BudgetSortDirection.DESCENDING -> R.string.budgets_sort_order_remaining_desc
        BudgetSortDirection.ASCENDING -> R.string.budgets_sort_order_remaining_asc
    }

    BudgetSortField.NAME -> when (direction) {
        BudgetSortDirection.DESCENDING -> R.string.budgets_sort_order_name_desc
        BudgetSortDirection.ASCENDING -> R.string.budgets_sort_order_name_asc
    }
}

@Composable
fun formatMonthHeader(
    yearMonth: YearMonth,
    locale: Locale,
): String {
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMM"), locale)
    }
    return remember(yearMonth, formatter) {
        yearMonth.atDay(1).format(formatter)
    }
}

@Composable
fun formatYearlyResetDate(
    resetMonth: Int,
    resetDay: Int,
    locale: Locale,
): String {
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMMd"), locale)
    }
    return remember(resetMonth, resetDay, formatter) {
        val safeMonth = Month.of(resetMonth.coerceIn(1, 12))
        val safeDay = resetDay.coerceIn(1, safeMonth.maxLength())
        // Use a leap year (2024) so Feb 29 formats cleanly
        LocalDate.of(2024, safeMonth, safeDay).format(formatter)
    }
}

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

    BudgetPeriod.MONTHLY -> stringResource(
        R.string.budgets_reset_monthly_summary,
        resetDay.coerceIn(1, 31),
    )

    BudgetPeriod.YEARLY -> {
        val dateText = formatYearlyResetDate(
            resetMonth = resetMonth,
            resetDay = resetDay,
            locale = locale,
        )
        stringResource(R.string.budgets_reset_yearly_summary, dateText)
    }
}

@Composable
fun formatCycleWindowCompact(
    period: BudgetPeriod,
    window: BudgetCycleWindow,
    locale: Locale,
    resetDay: Int = 1,
    resetMonth: Int = 1,
): String {
    val shortMonthDay = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale)
    }
    val fullMonthDayYear = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
    }
    val monthYear = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMM"), locale)
    }
    return remember(period, window, resetDay, resetMonth, shortMonthDay, fullMonthDayYear, monthYear) {
        when (period) {
            BudgetPeriod.DAILY -> window.startDate.format(shortMonthDay)
            BudgetPeriod.WEEKLY -> "${window.startDate.format(shortMonthDay)} – ${window.endDate.format(shortMonthDay)}"
            BudgetPeriod.MONTHLY -> if (resetDay <= 1) {
                window.startDate.format(monthYear)
            } else {
                "${window.startDate.format(shortMonthDay)} – ${window.endDate.format(shortMonthDay)}"
            }

            BudgetPeriod.YEARLY -> if ((resetMonth <= 1) && (resetDay <= 1)) {
                window.startDate.year.toString()
            } else {
                "${window.startDate.format(fullMonthDayYear)} – ${window.endDate.format(fullMonthDayYear)}"
            }
        }
    }
}

@Composable
fun formatShortHistoryLabel(
    period: BudgetPeriod,
    window: BudgetCycleWindow,
    locale: Locale,
): String {
    val monthOnly = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMM"), locale)
    }
    val shortDay = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "Md"), locale)
    }
    return remember(period, window, monthOnly, shortDay) {
        when (period) {
            BudgetPeriod.DAILY,
            BudgetPeriod.WEEKLY,
            -> window.startDate.format(shortDay)

            BudgetPeriod.MONTHLY -> window.startDate.format(monthOnly)
            BudgetPeriod.YEARLY -> window.startDate.year.toString().takeLast(2).let { "'$it" }
        }
    }
}

fun formatShortDate(
    date: LocalDate,
    locale: Locale,
): String {
    val formatter = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale)
    return date.format(formatter)
}

/**
 * Material 3 Expressive wavy progress track enhanced with a vertical "Today" pace marker
 * so users immediately compare their spending progress against elapsed cycle time.
 */
@Composable
fun BudgetPaceProgressBar(
    progress: Float,
    timeProgress: Float,
    showPaceMarker: Boolean,
    indicatorColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    thickness: Dp = 7.dp,
    animateWave: Boolean = false,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "budgetPaceProgress",
    )
    val density = LocalDensity.current
    val strokePx = with(density) { thickness.toPx() }
    val indicatorStroke = remember(strokePx) {
        Stroke(width = strokePx, cap = StrokeCap.Round)
    }
    val trackStroke = remember(strokePx) {
        Stroke(width = strokePx, cap = StrokeCap.Round)
    }
    val markerOutlineColor = MaterialTheme.colorScheme.surfaceContainerLow
    val markerFillColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness + 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        LinearWavyProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(thickness + 6.dp),
            color = indicatorColor,
            trackColor = trackColor,
            stroke = indicatorStroke,
            trackStroke = trackStroke,
            gapSize = 4.dp,
            stopSize = 0.dp,
            amplitude = { p ->
                if ((p <= 0.04f) || (p >= 0.98f)) 0f else 0.72f
            },
            wavelength = 26.dp,
            waveSpeed = if (animateWave) 14.dp else 0.dp,
        )

        if (showPaceMarker && (timeProgress in 0.04f..0.96f)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(thickness + 10.dp),
            ) {
                val x = (size.width * timeProgress.coerceIn(0.04f, 0.96f))
                val markerWidth = 3.dp.toPx()
                val haloWidth = 6.dp.toPx()
                val markerHeight = size.height

                drawRoundRect(
                    color = markerOutlineColor,
                    topLeft = Offset(x = x - (haloWidth / 2f), y = 0f),
                    size = Size(width = haloWidth, height = markerHeight),
                    cornerRadius = CornerRadius(haloWidth / 2f, haloWidth / 2f),
                )
                drawRoundRect(
                    color = markerFillColor,
                    topLeft = Offset(x = x - (markerWidth / 2f), y = 1.dp.toPx()),
                    size = Size(width = markerWidth, height = (markerHeight - 2.dp.toPx()).coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(markerWidth / 2f, markerWidth / 2f),
                )
            }
        }
    }
}
