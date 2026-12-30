package com.example.chrema.feature.recurring.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.formatYearMonthSkeleton
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.feature.recurring.analytics.RecurringCalendarEntry
import com.example.chrema.feature.recurring.analytics.RecurringCalendarMonthData
import com.example.chrema.ui.components.ChremaMonthStepperHeader
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

private const val CALENDAR_COLUMNS = 7

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecurringCalendarSection(
    calendarData: RecurringCalendarMonthData,
    selectedDate: LocalDate,
    today: LocalDate,
    isValuesVisible: Boolean,
    locale: Locale,
    onStepMonth: (Int) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onItemClick: (Long) -> Unit,
    onQuickRecordRule: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val hapticFeedback = LocalHapticFeedback.current
    val hiddenText = stringResource(R.string.home_balance_hidden)
    val yearMonth = calendarData.yearMonth
    val currentMonth = remember(today) { YearMonth.from(today) }

    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weekdayHeaders = remember(firstDayOfWeek, locale) {
        (0 until CALENDAR_COLUMNS).map { offset ->
            val dow = DayOfWeek.of(((firstDayOfWeek.value - 1 + offset) % 7) + 1)
            dow.getDisplayName(TextStyle.NARROW, locale)
        }
    }
    val leadingBlanks = remember(yearMonth, firstDayOfWeek) {
        val firstDay = yearMonth.atDay(1).dayOfWeek
        ((firstDay.value - firstDayOfWeek.value) + 7) % 7
    }
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalRows = (leadingBlanks + daysInMonth + CALENDAR_COLUMNS - 1) / CALENDAR_COLUMNS

    val formattedMonthOutflow = remember(calendarData.totalScheduledOutflow, locale) {
        formatCurrency(calendarData.totalScheduledOutflow, locale)
    }
    val formattedMonthInflow = remember(calendarData.totalScheduledInflow, locale) {
        formatCurrency(calendarData.totalScheduledInflow, locale)
    }

    val currentMonthLabel = stringResource(R.string.recurring_calendar_current_month)
    val scheduledCountLabel = pluralStringResource(
        R.plurals.recurring_calendar_month_items,
        calendarData.totalEventCount,
        calendarData.totalEventCount,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.cardContentPadding),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                ChremaMonthStepperHeader(
                    selectedMonth = yearMonth,
                    monthLabelProvider = { ym ->
                        formatYearMonthSkeleton(ym, "MMMM yyyy", locale)
                    },
                    relativeLabelProvider = { ym ->
                        if (ym == currentMonth) {
                            "$currentMonthLabel · $scheduledCountLabel"
                        } else {
                            scheduledCountLabel
                        }
                    },
                    isCurrentMonth = { ym -> ym == currentMonth },
                    previousLabel = stringResource(R.string.recurring_calendar_prev_month),
                    nextLabel = stringResource(R.string.recurring_calendar_next_month),
                    onPreviousMonth = { onStepMonth(-1) },
                    onNextMonth = { onStepMonth(1) },
                )

                // Month scheduled outflow & inflow chips
                if ((calendarData.totalScheduledOutflow > BigDecimal.ZERO) ||
                    (calendarData.totalScheduledInflow > BigDecimal.ZERO)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        if (calendarData.totalScheduledOutflow > BigDecimal.ZERO) {
                            Surface(
                                shape = CircleShape,
                                color = extended.expenseContainer.copy(alpha = 0.6f),
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.recurring_calendar_month_outflow,
                                        if (isValuesVisible) formattedMonthOutflow else hiddenText,
                                    ),
                                    style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = extended.onExpenseContainer,
                                    modifier = Modifier.padding(
                                        horizontal = spacing.md,
                                        vertical = spacing.xs,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }
                        if (calendarData.totalScheduledInflow > BigDecimal.ZERO) {
                            Surface(
                                shape = CircleShape,
                                color = extended.incomeContainer.copy(alpha = 0.6f),
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.recurring_calendar_month_inflow,
                                        if (isValuesVisible) formattedMonthInflow else hiddenText,
                                    ),
                                    style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = extended.onIncomeContainer,
                                    modifier = Modifier.padding(
                                        horizontal = spacing.md,
                                        vertical = spacing.xs,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Weekday headers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    weekdayHeaders.forEach { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Calendar grid
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    for (row in 0 until totalRows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            for (col in 0 until CALENDAR_COLUMNS) {
                                val cellIndex = (row * CALENDAR_COLUMNS) + col
                                val dayNum = cellIndex - leadingBlanks + 1
                                if ((dayNum >= 1) && (dayNum <= daysInMonth)) {
                                    val date = yearMonth.atDay(dayNum)
                                    val entries = calendarData.entriesByDate[date].orEmpty()
                                    CalendarDayCell(
                                        date = date,
                                        entries = entries,
                                        isSelected = date == selectedDate,
                                        isToday = date == today,
                                        locale = locale,
                                        onClick = {
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.TextHandleMove,
                                            )
                                            onSelectDate(date)
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected day breakdown with expressive transition
        val selectedEntries = calendarData.entriesByDate[selectedDate].orEmpty()
        val formattedSelectedDate = remember(selectedDate, locale) {
            formatDateSkeleton(selectedDate, "EEE, MMM d", locale)
        }
        val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

        AnimatedContent(
            targetState = selectedDate to selectedEntries,
            transitionSpec = {
                (fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec))
                    .using(SizeTransform(clip = false))
            },
            label = "recurringCalendarDayDetail",
        ) { target ->
            val entries = target.second
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.recurring_calendar_day_header, formattedSelectedDate),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = spacing.xs),
                )

                if (entries.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.recurring_calendar_day_empty,
                                formattedSelectedDate,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(spacing.cardContentPadding),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        entries.forEachIndexed { index, entry ->
                            CalendarEntryRow(
                                entry = entry,
                                index = index,
                                total = entries.size,
                                isValuesVisible = isValuesVisible,
                                locale = locale,
                                onClick = { onItemClick(entry.rule.id) },
                                onQuickRecord = { onQuickRecordRule(entry.rule.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    entries: List<RecurringCalendarEntry>,
    isSelected: Boolean,
    isToday: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    val extended = ChremaThemeDefaults.extendedColors
    val colors = MaterialTheme.colorScheme
    val shape = if (isSelected) ChremaTileShapes.BadgeLarge else CircleShape

    val containerColor by animateColorAsState(
        targetValue = when {
            isSelected -> colors.primary
            entries.isNotEmpty() -> colors.surfaceContainerHigh
            else -> Color.Transparent
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "calDayBg",
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isSelected -> colors.onPrimary
            isToday -> colors.primary
            else -> colors.onSurface
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "calDayText",
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "calDayScale",
    )

    val formattedDescDate = remember(date, locale) {
        formatDateSkeleton(date, "MMMM d", locale)
    }
    val cellDescription = pluralStringResource(
        R.plurals.recurring_calendar_day_cd,
        entries.size,
        formattedDescDate,
        entries.size,
    )

    val dotColors = remember(entries, isSelected, extended, colors) {
        entries.take(3).map { entry ->
            if (isSelected) {
                colors.onPrimary.copy(alpha = if (entry.isPaidOccurrence) 0.55f else 0.95f)
            } else {
                val base = when (entry.rule.kind) {
                    RecurringKind.BILL -> extended.expense
                    RecurringKind.SUBSCRIPTION -> colors.tertiary
                    RecurringKind.INCOME -> extended.income
                    RecurringKind.TRANSFER -> extended.transfer
                }
                if (entry.isPaidOccurrence) base.copy(alpha = 0.45f) else base
            }
        }
    }

    Surface(
        shape = shape,
        color = containerColor,
        border = if (!isSelected && isToday) {
            BorderStroke(1.25.dp, colors.primary.copy(alpha = 0.7f))
        } else {
            null
        },
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                selected = isSelected
                contentDescription = cellDescription
            },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = (if (isSelected || isToday || entries.isNotEmpty()) {
                    MaterialTheme.typography.labelLargeEmphasized
                } else {
                    MaterialTheme.typography.bodySmall
                }).copy(fontFeatureSettings = "tnum"),
                color = textColor,
                maxLines = 1,
            )
            if (dotColors.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dotColors.forEach { dotColor ->
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CalendarEntryRow(
    entry: RecurringCalendarEntry,
    index: Int,
    total: Int,
    isValuesVisible: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    onQuickRecord: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val rule = entry.rule
    val palette = recurringKindPalette(rule.kind, isInactive = entry.isPaidOccurrence)
    val hiddenText = stringResource(R.string.home_balance_hidden)
    val formattedAmount = remember(entry.amount, locale) {
        formatCurrency(entry.amount, locale)
    }
    val cadence = recurringCadenceLabel(rule.frequencyUnit, rule.intervalCount)

    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = total),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemContentPadding,
        leadingContent = {
            Surface(
                shape = ChremaTileShapes.BadgeMedium,
                color = palette.container,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            if (entry.isPaidOccurrence) R.drawable.ic_check else rule.kind.iconRes(),
                        ),
                        contentDescription = null,
                        tint = palette.onContainer,
                    )
                }
            }
        },
        supportingContent = {
            val statusPart = if (entry.isPaidOccurrence) {
                stringResource(R.string.recurring_detail_occurrence_paid)
            } else {
                cadence
            }
            Text(
                text = "${stringResource(rule.kind.singleLabelRes())} · $statusPart",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Text(
                    text = if (isValuesVisible) formattedAmount else hiddenText,
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (isValuesVisible) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                if (!entry.isPaidOccurrence) {
                    FilledTonalButton(
                        onClick = onQuickRecord,
                        shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = palette.container,
                            contentColor = palette.onContainer,
                        ),
                        contentPadding = PaddingValues(
                            horizontal = spacing.md,
                            vertical = spacing.none,
                        ),
                        modifier = Modifier.height(ButtonDefaults.ExtraSmallContainerHeight),
                    ) {
                        Text(
                            text = stringResource(rule.kind.quickActionLabelRes()),
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            maxLines = 1,
                        )
                    }
                }
            }
        },
    ) {
        Text(
            text = rule.title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
