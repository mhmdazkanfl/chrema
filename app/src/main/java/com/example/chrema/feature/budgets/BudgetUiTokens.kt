package com.example.chrema.feature.budgets

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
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
data class BudgetStatusPalette(
    val indicator: Color,
    val track: Color,
    val badgeContainer: Color,
    val badgeContent: Color,
)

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

@Composable
internal fun BudgetMonthSwitcherBar(
    selectedMonth: YearMonth,
    currentMonth: YearMonth,
    locale: Locale,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val hapticFeedback = LocalHapticFeedback.current
    val prevLabel = stringResource(R.string.budgets_previous_month)
    val nextLabel = stringResource(R.string.budgets_next_month)
    val motionScheme = MaterialTheme.motionScheme

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = selectedMonth,
            transitionSpec = {
                val isForward = targetState.isAfter(initialState)
                val spatial = motionScheme.fastSpatialSpec<IntOffset>()
                val effects = motionScheme.fastEffectsSpec<Float>()
                val enterOffset: (Int) -> Int = { width -> if (isForward) width / 4 else -width / 4 }
                val exitOffset: (Int) -> Int = { width -> if (isForward) -width / 4 else width / 4 }
                (slideInHorizontally(animationSpec = spatial, initialOffsetX = enterOffset) +
                    fadeIn(animationSpec = effects))
                    .togetherWith(
                        slideOutHorizontally(animationSpec = spatial, targetOffsetX = exitOffset) +
                            fadeOut(animationSpec = effects),
                    )
                    .using(SizeTransform(clip = false))
            },
            label = "budgetMonthDisplay",
            modifier = Modifier
                .weight(1f)
                .padding(start = spacing.sectionHeaderInset),
        ) { month ->
            val monthLabel = formatMonthHeader(yearMonth = month, locale = locale)
            val monthDelta = ChronoUnit.MONTHS.between(currentMonth, month)
            val isCurrent = monthDelta == 0L
            val relativeLabel = when {
                isCurrent -> stringResource(R.string.budgets_month_current)
                monthDelta == -1L -> stringResource(R.string.budgets_month_previous)
                monthDelta == 1L -> stringResource(R.string.budgets_month_next)
                monthDelta < -1L -> {
                    val count = (-monthDelta).toInt()
                    pluralStringResource(R.plurals.budgets_months_ago, count, count)
                }

                else -> {
                    val count = monthDelta.toInt()
                    pluralStringResource(R.plurals.budgets_months_ahead, count, count)
                }
            }

            Column(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                ) {
                    if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                    Text(
                        text = relativeLabel,
                        style = if (isCurrent) {
                            MaterialTheme.typography.labelMediumEmphasized
                        } else {
                            MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            )
                        },
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        ButtonGroup(
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            },
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPreviousMonth()
                        },
                        shapes = ButtonDefaults.shapes(
                            shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                            pressedShape = ButtonGroupDefaults.connectedLeadingButtonPressShape,
                        ),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
                        interactionSource = interactionSource,
                        modifier = Modifier.animateWidth(
                            interactionSource = interactionSource,
                            compressionLimit = spacing.xs,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_left),
                            contentDescription = prevLabel,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = prevLabel) },
                        onClick = {
                            onPreviousMonth()
                            state.dismiss()
                        },
                    )
                },
            )

            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNextMonth()
                        },
                        shapes = ButtonDefaults.shapes(
                            shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                            pressedShape = ButtonGroupDefaults.connectedTrailingButtonPressShape,
                        ),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
                        interactionSource = interactionSource,
                        modifier = Modifier.animateWidth(
                            interactionSource = interactionSource,
                            compressionLimit = spacing.xs,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = nextLabel,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = nextLabel) },
                        onClick = {
                            onNextMonth()
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}

/**
 * Material 3 Expressive circular wavy usage ring shared across the Budgets overview and detail hero cards.
 */
@Composable
internal fun BudgetUsageRing(
    progress: Float,
    usagePercent: Int,
    palette: BudgetStatusPalette,
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "budgetUsageRingProgress",
    )
    val density = LocalDensity.current
    val ringStroke = remember(density) {
        Stroke(width = with(density) { 4.5.dp.toPx() }, cap = StrokeCap.Round)
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        CircularWavyProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier.fillMaxSize(),
            color = palette.indicator,
            trackColor = palette.track,
            stroke = ringStroke,
            trackStroke = ringStroke,
            gapSize = 5.dp,
            amplitude = { p -> if ((p <= 0.04f) || (p >= 0.98f)) 0f else 1f },
            wavelength = WavyProgressIndicatorDefaults.CircularWavelength,
            waveSpeed = 10.dp,
        )

        Text(
            text = stringResource(R.string.budgets_hero_used_percent, usagePercent),
            style = MaterialTheme.typography.titleMediumEmphasized.copy(
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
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
