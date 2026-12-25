package com.example.chrema.ui

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.getSelectedEndDate
import androidx.compose.material3.getSelectedStartDate
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.ui.theme.ChremaTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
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

val PeriodDateFilterSaver: Saver<PeriodDateFilter, List<String>> = Saver(
    save = { filter ->
        when (filter) {
            is PeriodDateFilter.Month -> listOf(FILTER_KEY_MONTH, filter.yearMonth.toString())
            PeriodDateFilter.Today -> listOf(FILTER_KEY_TODAY)
            PeriodDateFilter.Past7Days -> listOf(FILTER_KEY_PAST_7_DAYS)
            PeriodDateFilter.Past30Days -> listOf(FILTER_KEY_PAST_30_DAYS)
            PeriodDateFilter.ThisYear -> listOf(FILTER_KEY_THIS_YEAR)
            PeriodDateFilter.AllTime -> listOf(FILTER_KEY_ALL_TIME)
            is PeriodDateFilter.CustomRange -> listOf(
                FILTER_KEY_CUSTOM_RANGE,
                filter.startDate.toString(),
                filter.endDate.toString(),
            )
        }
    },
) { saved ->
    when (saved.firstOrNull()) {
        FILTER_KEY_MONTH -> {
            val yearMonth = saved.getOrNull(1)?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
            PeriodDateFilter.Month(yearMonth ?: YearMonth.now())
        }

        FILTER_KEY_TODAY -> PeriodDateFilter.Today
        FILTER_KEY_PAST_7_DAYS -> PeriodDateFilter.Past7Days
        FILTER_KEY_PAST_30_DAYS -> PeriodDateFilter.Past30Days
        FILTER_KEY_THIS_YEAR -> PeriodDateFilter.ThisYear
        FILTER_KEY_ALL_TIME -> PeriodDateFilter.AllTime
        FILTER_KEY_CUSTOM_RANGE -> {
            val start = saved.getOrNull(1)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val end = saved.getOrNull(2)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            if ((start != null) && (end != null)) {
                PeriodDateFilter.CustomRange(startDate = start, endDate = end)
            } else {
                PeriodDateFilter.Month(YearMonth.now())
            }
        }

        else -> PeriodDateFilter.Month(YearMonth.now())
    }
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
): String {
    val monthFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMM"), locale)
    }
    val shortDateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale)
    }
    val fullDateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
    }

    return when (filter) {
        is PeriodDateFilter.Month -> remember(filter.yearMonth, monthFormatter) {
            filter.yearMonth.atDay(1).format(monthFormatter)
        }

        PeriodDateFilter.Today -> stringResource(R.string.period_today)
        PeriodDateFilter.Past7Days -> stringResource(R.string.period_past_7_days)
        PeriodDateFilter.Past30Days -> stringResource(R.string.period_past_30_days)
        PeriodDateFilter.ThisYear -> stringResource(R.string.period_this_year)
        PeriodDateFilter.AllTime -> stringResource(R.string.period_all_time)
        is PeriodDateFilter.CustomRange -> {
            val start = minOf(filter.startDate, filter.endDate)
            val end = maxOf(filter.startDate, filter.endDate)
            val formatter = if ((start.year == today.year) && (end.year == today.year)) {
                shortDateFormatter
            } else {
                fullDateFormatter
            }
            val startText = remember(start, formatter) { start.format(formatter) }
            val endText = remember(end, formatter) { end.format(formatter) }
            if (start == end) {
                startText
            } else {
                stringResource(R.string.period_date_range_format, startText, endText)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChremaPeriodPickerSheet(
    selectedFilter: PeriodDateFilter,
    today: LocalDate,
    locale: Locale,
    onSelectFilter: (PeriodDateFilter) -> Unit,
    onSelectCustomRange: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        ChremaPeriodPickerSheetContent(
            selectedFilter = selectedFilter,
            today = today,
            locale = locale,
            onSelectFilter = { filter ->
                onSelectFilter(filter)
                onDismissRequest()
            },
            onSelectCustomRange = onSelectCustomRange,
        )
    }
}

private data class PeriodPresetOption(
    val filter: PeriodDateFilter,
    val label: String,
    val subtitle: String,
    val weight: Float = 1f,
)

@Composable
private fun formatPeriodRangeSubtitle(
    start: LocalDate,
    end: LocalDate,
    includeYearOnEnd: Boolean,
    shortFormatter: DateTimeFormatter,
    fullFormatter: DateTimeFormatter,
): String {
    val startText = remember(start, shortFormatter) { start.format(shortFormatter) }
    val endFormatter = if (includeYearOnEnd) fullFormatter else shortFormatter
    val endText = remember(end, endFormatter) { end.format(endFormatter) }
    return stringResource(R.string.period_date_range_format, startText, endText)
}

@Composable
internal fun ChremaPeriodPickerSheetContent(
    selectedFilter: PeriodDateFilter,
    today: LocalDate,
    locale: Locale,
    onSelectFilter: (PeriodDateFilter) -> Unit,
    onSelectCustomRange: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentMonth = remember(today) { YearMonth.from(today) }
    val lastMonth = remember(currentMonth) { currentMonth.minusMonths(1) }
    val shortDateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale)
    }
    val fullDateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
    }

    val currentMonthSubtitle = formatPeriodRangeSubtitle(
        start = currentMonth.atDay(1),
        end = currentMonth.atEndOfMonth(),
        includeYearOnEnd = currentMonth.year != today.year,
        shortFormatter = shortDateFormatter,
        fullFormatter = fullDateFormatter,
    )
    val lastMonthSubtitle = formatPeriodRangeSubtitle(
        start = lastMonth.atDay(1),
        end = lastMonth.atEndOfMonth(),
        includeYearOnEnd = lastMonth.year != today.year,
        shortFormatter = shortDateFormatter,
        fullFormatter = fullDateFormatter,
    )
    val todaySubtitle = remember(today, shortDateFormatter) {
        today.format(shortDateFormatter)
    }
    val past7DaysSubtitle = formatPeriodRangeSubtitle(
        start = today.minusDays(6),
        end = today,
        includeYearOnEnd = false,
        shortFormatter = shortDateFormatter,
        fullFormatter = fullDateFormatter,
    )
    val past30DaysSubtitle = formatPeriodRangeSubtitle(
        start = today.minusDays(29),
        end = today,
        includeYearOnEnd = false,
        shortFormatter = shortDateFormatter,
        fullFormatter = fullDateFormatter,
    )
    val thisYearSubtitle = formatPeriodRangeSubtitle(
        start = LocalDate.of(today.year, 1, 1),
        end = LocalDate.of(today.year, 12, 31),
        includeYearOnEnd = true,
        shortFormatter = shortDateFormatter,
        fullFormatter = fullDateFormatter,
    )

    val presetRows = listOf(
        listOf(
            PeriodPresetOption(
                filter = PeriodDateFilter.Month(currentMonth),
                label = stringResource(R.string.period_this_month),
                subtitle = currentMonthSubtitle,
            ),
            PeriodPresetOption(
                filter = PeriodDateFilter.Month(lastMonth),
                label = stringResource(R.string.period_last_month),
                subtitle = lastMonthSubtitle,
            ),
        ),
        listOf(
            PeriodPresetOption(
                filter = PeriodDateFilter.Today,
                label = stringResource(R.string.period_today),
                subtitle = todaySubtitle,
                weight = 0.72f,
            ),
            PeriodPresetOption(
                filter = PeriodDateFilter.Past7Days,
                label = stringResource(R.string.period_past_7_days),
                subtitle = past7DaysSubtitle,
                weight = 1.08f,
            ),
            PeriodPresetOption(
                filter = PeriodDateFilter.Past30Days,
                label = stringResource(R.string.period_past_30_days),
                subtitle = past30DaysSubtitle,
                weight = 1.20f,
            ),
        ),
        listOf(
            PeriodPresetOption(
                filter = PeriodDateFilter.ThisYear,
                label = stringResource(R.string.period_this_year),
                subtitle = thisYearSubtitle,
            ),
            PeriodPresetOption(
                filter = PeriodDateFilter.AllTime,
                label = stringResource(R.string.period_max),
                subtitle = stringResource(R.string.period_all_time),
            ),
        ),
    )

    val customDateSubtitle = (selectedFilter as? PeriodDateFilter.CustomRange)?.let {
        formatPeriodLabel(filter = it, today = today, locale = locale)
    } ?: stringResource(R.string.period_custom_date_subtitle)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.period_picker_title),
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presetRows.forEach { rowPresets ->
                val isCompactRow = rowPresets.size > 2
                val horizontalPadding = if (isCompactRow) 6.dp else 14.dp
                ButtonGroup(
                    overflowIndicator = { menuState ->
                        ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                    },
                    horizontalArrangement = Arrangement.spacedBy(
                        ButtonGroupDefaults.ConnectedSpaceBetween,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowPresets.forEachIndexed { index, (filter, label, subtitle, weight) ->
                        val isSelected = selectedFilter == filter
                        customItem(
                            buttonGroupContent = {
                                val interactionSource = remember { MutableInteractionSource() }
                                val shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    rowPresets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                                val subtitleColor = if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                FilledTonalToggleButton(
                                    checked = isSelected,
                                    onCheckedChange = { onSelectFilter(filter) },
                                    buttonSize = ToggleButtonSize.Medium,
                                    shapes = shapes,
                                    colors = FilledTonalToggleButtonDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                    contentPadding = PaddingValues(
                                        horizontal = horizontalPadding,
                                        vertical = 6.dp,
                                    ),
                                    interactionSource = interactionSource,
                                    modifier = Modifier
                                        .weight(weight)
                                        .animateWidth(
                                            interactionSource = interactionSource,
                                            compressionLimit = horizontalPadding,
                                        )
                                        .semantics { role = Role.RadioButton },
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_check),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(
                                                    modifier = Modifier.width(
                                                        if (isCompactRow) 4.dp else 6.dp,
                                                    ),
                                                )
                                            }
                                            Text(
                                                text = label,
                                                style = if (isSelected) {
                                                    MaterialTheme.typography.labelLargeEmphasized
                                                } else {
                                                    MaterialTheme.typography.labelLarge
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = subtitleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            },
                            menuContent = { menuState ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(text = label)
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    },
                                    leadingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_check),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        onSelectFilter(filter)
                                        menuState.dismiss()
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }

        val isCustomRangeSelected = selectedFilter is PeriodDateFilter.CustomRange
        SegmentedListItem(
            selected = isCustomRangeSelected,
            onClick = onSelectCustomRange,
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedLeadingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedTrailingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedSupportingContentColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(
                    alpha = 0.8f,
                ),
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_date_range),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            supportingContent = {
                Text(
                    text = customDateSubtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingContent = {
                Icon(
                    painter = painterResource(
                        if (isCustomRangeSelected) R.drawable.ic_check else R.drawable.ic_chevron_right,
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
        ) {
            Text(
                text = stringResource(R.string.period_custom_date),
                style = MaterialTheme.typography.titleSmallEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ChremaCustomDateRangeDialog(
    initialRange: PeriodDateFilter.CustomRange?,
    onConfirm: (LocalDate, LocalDate) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDate = initialRange?.startDate,
        initialSelectedEndDate = initialRange?.endDate,
    )
    val startDate = state.getSelectedStartDate()
    val endDate = state.getSelectedEndDate()

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                enabled = startDate != null,
                onClick = {
                    val start = startDate ?: return@TextButton
                    val end = endDate ?: start
                    onConfirm(start, end)
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(text = stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    ) {
        DateRangePicker(
            state = state,
            title = {
                Text(
                    text = stringResource(R.string.period_custom_date_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp),
                )
            },
        )
    }
}

private const val FILTER_KEY_MONTH = "month"
private const val FILTER_KEY_TODAY = "today"
private const val FILTER_KEY_PAST_7_DAYS = "past_7_days"
private const val FILTER_KEY_PAST_30_DAYS = "past_30_days"
private const val FILTER_KEY_THIS_YEAR = "this_year"
private const val FILTER_KEY_ALL_TIME = "all_time"
private const val FILTER_KEY_CUSTOM_RANGE = "custom_range"

@Preview(name = "Period Sheet - Light", showBackground = true)
@Preview(
    name = "Period Sheet - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ChremaPeriodPickerSheetPreview() {
    ChremaTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ChremaPeriodPickerSheetContent(
                selectedFilter = PeriodDateFilter.Month(YearMonth.of(2026, 12)),
                today = LocalDate.of(2026, 12, 25),
                locale = Locale.US,
                onSelectFilter = {},
                onSelectCustomRange = {},
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}
