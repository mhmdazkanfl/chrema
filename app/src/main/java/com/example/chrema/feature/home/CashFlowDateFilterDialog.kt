package com.example.chrema.feature.home

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.getSelectedDate
import androidx.compose.material3.getSelectedEndDate
import androidx.compose.material3.getSelectedStartDate
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
sealed interface CashFlowDateFilter {
    data object Today : CashFlowDateFilter
    data object OneWeek : CashFlowDateFilter
    data object OneMonth : CashFlowDateFilter
    data object OneYear : CashFlowDateFilter
    data object Max : CashFlowDateFilter

    @Immutable
    data class CustomRange(
        val startDate: LocalDate,
        val endDate: LocalDate,
    ) : CashFlowDateFilter

    @Immutable
    data class CustomDay(
        val date: LocalDate,
    ) : CashFlowDateFilter
}

val CashFlowDateFilterSaver: Saver<CashFlowDateFilter, List<String>> = Saver(
    save = { filter ->
        when (filter) {
            CashFlowDateFilter.Today -> listOf(FILTER_KEY_TODAY)
            CashFlowDateFilter.OneWeek -> listOf(FILTER_KEY_ONE_WEEK)
            CashFlowDateFilter.OneMonth -> listOf(FILTER_KEY_ONE_MONTH)
            CashFlowDateFilter.OneYear -> listOf(FILTER_KEY_ONE_YEAR)
            CashFlowDateFilter.Max -> listOf(FILTER_KEY_MAX)
            is CashFlowDateFilter.CustomRange -> listOf(
                FILTER_KEY_CUSTOM_RANGE,
                filter.startDate.toString(),
                filter.endDate.toString(),
            )

            is CashFlowDateFilter.CustomDay -> listOf(
                FILTER_KEY_CUSTOM_DAY,
                filter.date.toString(),
            )
        }
    },
) { saved ->
    when (saved.firstOrNull()) {
        FILTER_KEY_TODAY -> CashFlowDateFilter.Today
        FILTER_KEY_ONE_WEEK -> CashFlowDateFilter.OneWeek
        FILTER_KEY_ONE_MONTH -> CashFlowDateFilter.OneMonth
        FILTER_KEY_ONE_YEAR -> CashFlowDateFilter.OneYear
        FILTER_KEY_MAX -> CashFlowDateFilter.Max
        FILTER_KEY_CUSTOM_RANGE -> {
            val start = saved.getOrNull(1)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val end = saved.getOrNull(2)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            if ((start != null) && (end != null)) {
                CashFlowDateFilter.CustomRange(startDate = start, endDate = end)
            } else {
                CashFlowDateFilter.OneMonth
            }
        }

        FILTER_KEY_CUSTOM_DAY -> {
            val date = saved.getOrNull(1)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            if (date != null) {
                CashFlowDateFilter.CustomDay(date = date)
            } else {
                CashFlowDateFilter.OneMonth
            }
        }

        else -> CashFlowDateFilter.OneMonth
    }
}

@Immutable
data class DailyCashFlow(
    val date: LocalDate,
    val expense: BigDecimal,
    val income: BigDecimal,
)

fun summarizeCashFlow(
    entries: List<DailyCashFlow>,
    filter: CashFlowDateFilter,
    referenceDate: LocalDate,
): ExpenseIncomeSummary {
    val matching = when (filter) {
        CashFlowDateFilter.Today -> entries.filter { (date) -> date == referenceDate }
        CashFlowDateFilter.OneWeek -> {
            val start = referenceDate.minusDays(6)
            entries.filter { (date) -> !date.isBefore(start) && !date.isAfter(referenceDate) }
        }

        CashFlowDateFilter.OneMonth -> {
            val start = referenceDate.minusMonths(1)
            entries.filter { (date) -> !date.isBefore(start) && !date.isAfter(referenceDate) }
        }

        CashFlowDateFilter.OneYear -> {
            val start = referenceDate.minusYears(1)
            entries.filter { (date) -> !date.isBefore(start) && !date.isAfter(referenceDate) }
        }

        CashFlowDateFilter.Max -> entries
        is CashFlowDateFilter.CustomRange -> {
            val start = minOf(filter.startDate, filter.endDate)
            val end = maxOf(filter.startDate, filter.endDate)
            entries.filter { (date) -> !date.isBefore(start) && !date.isAfter(end) }
        }

        is CashFlowDateFilter.CustomDay -> entries.filter { (date) -> date == filter.date }
    }

    var totalExpense = BigDecimal.ZERO
    var totalIncome = BigDecimal.ZERO
    for ((_, expense, income) in matching) {
        totalExpense = totalExpense.add(expense.coerceAtLeast(BigDecimal.ZERO))
        totalIncome = totalIncome.add(income.coerceAtLeast(BigDecimal.ZERO))
    }

    return ExpenseIncomeSummary(
        filter = filter,
        expense = totalExpense,
        income = totalIncome,
        referenceDate = referenceDate,
    )
}

fun sampleDailyCashFlowHistory(
    endDate: LocalDate = LocalDate.now(),
): List<DailyCashFlow> = List(SAMPLE_CASH_FLOW_DAYS) { index ->
    val daysBeforeEnd = (SAMPLE_CASH_FLOW_DAYS - 1 - index).toLong()
    val date = endDate.minusDays(daysBeforeEnd)
    val dayOfMonth = date.dayOfMonth
    val dayOfWeek = date.dayOfWeek.value

    val baseExpense = 4_500L + ((dayOfWeek * 1_200L) % 6_000L) + ((dayOfMonth * 350L) % 4_000L)
    val recurringBill = when (dayOfMonth) {
        1 -> 45_000L
        15 -> 22_000L
        else -> 0L
    }
    val income = when {
        dayOfMonth == 25 -> 260_000L
        dayOfMonth == 10 -> 60_000L
        (dayOfWeek == 5) && ((dayOfMonth % 2) == 0) -> 18_000L
        else -> 0L
    }

    DailyCashFlow(
        date = date,
        expense = BigDecimal.valueOf(baseExpense + recurringBill),
        income = BigDecimal.valueOf(income),
    )
}

@Composable
internal fun formatCashFlowFilterButtonLabel(
    filter: CashFlowDateFilter,
    referenceDate: LocalDate,
    locale: Locale,
): String {
    val shortDateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale)
    }
    val fullDateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
    }

    return when (filter) {
        CashFlowDateFilter.Today -> stringResource(R.string.home_cash_flow_period_today)
        CashFlowDateFilter.OneWeek -> stringResource(R.string.home_cash_flow_period_1w_short)
        CashFlowDateFilter.OneMonth -> stringResource(R.string.home_cash_flow_period_1m_short)
        CashFlowDateFilter.OneYear -> stringResource(R.string.home_cash_flow_period_1y_short)
        CashFlowDateFilter.Max -> stringResource(R.string.home_cash_flow_period_max_subtitle)
        is CashFlowDateFilter.CustomDay -> {
            val formatter = if (filter.date.year == referenceDate.year) {
                shortDateFormatter
            } else {
                fullDateFormatter
            }
            remember(filter.date, formatter) { filter.date.format(formatter) }
        }

        is CashFlowDateFilter.CustomRange -> {
            val start = minOf(filter.startDate, filter.endDate)
            val end = maxOf(filter.startDate, filter.endDate)
            formatDateSpan(
                start = start,
                end = end,
                referenceYear = referenceDate.year,
                shortFormatter = shortDateFormatter,
                fullFormatter = fullDateFormatter,
            )
        }
    }
}

@Composable
private fun formatDateSpan(
    start: LocalDate,
    end: LocalDate,
    referenceYear: Int,
    shortFormatter: DateTimeFormatter,
    fullFormatter: DateTimeFormatter,
): String {
    val sameYearAsReference = (start.year == referenceYear) && (end.year == referenceYear)
    val startText = remember(start, sameYearAsReference, shortFormatter, fullFormatter) {
        start.format(if (sameYearAsReference) shortFormatter else fullFormatter)
    }
    val endText = remember(end, sameYearAsReference, shortFormatter, fullFormatter) {
        end.format(if (sameYearAsReference) shortFormatter else fullFormatter)
    }
    return stringResource(R.string.home_cash_flow_date_range_format, startText, endText)
}

@Composable
internal fun CashFlowDateFilterDialog(
    selectedFilter: CashFlowDateFilter,
    referenceDate: LocalDate,
    locale: Locale,
    onDismissRequest: () -> Unit,
    onSelectPreset: (CashFlowDateFilter) -> Unit,
    onOpenCustomRange: () -> Unit,
    onOpenCustomDay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        CashFlowDateFilterDialogContent(
            selectedFilter = selectedFilter,
            referenceDate = referenceDate,
            locale = locale,
            onSelectPreset = onSelectPreset,
            onOpenCustomRange = onOpenCustomRange,
            onOpenCustomDay = onOpenCustomDay,
            onDismissRequest = onDismissRequest,
        )
    }
}

@Composable
internal fun CashFlowDateFilterDialogContent(
    selectedFilter: CashFlowDateFilter,
    referenceDate: LocalDate,
    locale: Locale,
    onSelectPreset: (CashFlowDateFilter) -> Unit,
    onOpenCustomRange: () -> Unit,
    onOpenCustomDay: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shortDateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale)
    }
    val fullDateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
    }

    val todaySubtitle = remember(referenceDate, shortDateFormatter) {
        referenceDate.format(shortDateFormatter)
    }
    val weekSubtitle = formatDateSpan(
        start = referenceDate.minusDays(6),
        end = referenceDate,
        referenceYear = referenceDate.year,
        shortFormatter = shortDateFormatter,
        fullFormatter = fullDateFormatter,
    )
    val monthSubtitle = formatDateSpan(
        start = referenceDate.minusMonths(1),
        end = referenceDate,
        referenceYear = referenceDate.year,
        shortFormatter = shortDateFormatter,
        fullFormatter = fullDateFormatter,
    )
    val yearSubtitle = formatDateSpan(
        start = referenceDate.minusYears(1),
        end = referenceDate,
        referenceYear = referenceDate.year,
        shortFormatter = shortDateFormatter,
        fullFormatter = fullDateFormatter,
    )
    val customRangeSubtitle = if (selectedFilter is CashFlowDateFilter.CustomRange) {
        formatDateSpan(
            start = minOf(selectedFilter.startDate, selectedFilter.endDate),
            end = maxOf(selectedFilter.startDate, selectedFilter.endDate),
            referenceYear = referenceDate.year,
            shortFormatter = shortDateFormatter,
            fullFormatter = fullDateFormatter,
        )
    } else {
        stringResource(R.string.home_cash_flow_period_custom_range_subtitle)
    }
    val customDaySubtitle = if (selectedFilter is CashFlowDateFilter.CustomDay) {
        remember(selectedFilter.date, fullDateFormatter) {
            selectedFilter.date.format(fullDateFormatter)
        }
    } else {
        stringResource(R.string.home_cash_flow_period_custom_day_subtitle)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
        ) {
            Text(
                text = stringResource(R.string.home_cash_flow_date_picker_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(DIALOG_ITEM_GAP),
                ) {
                    FilterOptionRow(
                        title = stringResource(R.string.home_cash_flow_period_today),
                        subtitle = todaySubtitle,
                        selected = selectedFilter is CashFlowDateFilter.Today,
                        shape = DialogGroupTopShape,
                        onClick = { onSelectPreset(CashFlowDateFilter.Today) },
                    )
                    FilterOptionRow(
                        title = stringResource(R.string.home_cash_flow_period_1w),
                        subtitle = weekSubtitle,
                        selected = selectedFilter is CashFlowDateFilter.OneWeek,
                        shape = DialogGroupMiddleShape,
                        onClick = { onSelectPreset(CashFlowDateFilter.OneWeek) },
                    )
                    FilterOptionRow(
                        title = stringResource(R.string.home_cash_flow_period_1m),
                        subtitle = monthSubtitle,
                        selected = selectedFilter is CashFlowDateFilter.OneMonth,
                        shape = DialogGroupMiddleShape,
                        onClick = { onSelectPreset(CashFlowDateFilter.OneMonth) },
                    )
                    FilterOptionRow(
                        title = stringResource(R.string.home_cash_flow_period_1y),
                        subtitle = yearSubtitle,
                        selected = selectedFilter is CashFlowDateFilter.OneYear,
                        shape = DialogGroupMiddleShape,
                        onClick = { onSelectPreset(CashFlowDateFilter.OneYear) },
                    )
                    FilterOptionRow(
                        title = stringResource(R.string.home_cash_flow_period_max),
                        subtitle = stringResource(R.string.home_cash_flow_period_max_subtitle),
                        selected = selectedFilter is CashFlowDateFilter.Max,
                        shape = DialogGroupBottomShape,
                        onClick = { onSelectPreset(CashFlowDateFilter.Max) },
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(DIALOG_ITEM_GAP),
                ) {
                    FilterOptionRow(
                        title = stringResource(R.string.home_cash_flow_period_custom_range),
                        subtitle = customRangeSubtitle,
                        selected = selectedFilter is CashFlowDateFilter.CustomRange,
                        shape = DialogGroupTopShape,
                        leadingIconRes = R.drawable.ic_date_range,
                        showTrailingChevron = true,
                        onClick = onOpenCustomRange,
                    )
                    FilterOptionRow(
                        title = stringResource(R.string.home_cash_flow_period_custom_day),
                        subtitle = customDaySubtitle,
                        selected = selectedFilter is CashFlowDateFilter.CustomDay,
                        shape = DialogGroupBottomShape,
                        leadingIconRes = R.drawable.ic_calendar_today,
                        showTrailingChevron = true,
                        onClick = onOpenCustomDay,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismissRequest) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        }
    }
}

@Composable
private fun FilterOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes leadingIconRes: Int? = null,
    showTrailingChevron: Boolean = false,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val titleColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subtitleColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        shape = shape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leadingIconRes?.let { iconRes ->
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = titleColor,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = if (selected) {
                        MaterialTheme.typography.titleSmallEmphasized
                    } else {
                        MaterialTheme.typography.titleSmall
                    },
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = titleColor,
                    modifier = Modifier.size(20.dp),
                )
            }

            if (showTrailingChevron) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = subtitleColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
internal fun CashFlowCustomRangeDialog(
    initialStartDate: LocalDate,
    initialEndDate: LocalDate,
    onConfirm: (startDate: LocalDate, endDate: LocalDate) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pickerState = rememberDateRangePickerState(
        initialSelectedStartDate = initialStartDate,
        initialSelectedEndDate = initialEndDate,
        initialDisplayedMonth = YearMonth.from(initialEndDate),
    )
    val selectedStart = pickerState.getSelectedStartDate()
    val selectedEnd = pickerState.getSelectedEndDate()
    val canConfirm = (selectedStart != null) && (selectedEnd != null)

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        confirmButton = {
            TextButton(
                enabled = canConfirm,
                onClick = {
                    if ((selectedStart != null) && (selectedEnd != null)) {
                        onConfirm(selectedStart, selectedEnd)
                    }
                },
            ) {
                Text(text = stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    ) {
        DateRangePicker(
            state = pickerState,
            title = {
                Text(
                    text = stringResource(R.string.home_cash_flow_custom_range_title),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp),
                )
            },
            showModeToggle = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp),
        )
    }
}

@Composable
internal fun CashFlowCustomDayDialog(
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDate = initialDate,
        initialDisplayedMonth = YearMonth.from(initialDate),
    )
    val selectedDate = pickerState.getSelectedDate()

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        confirmButton = {
            TextButton(
                enabled = selectedDate != null,
                onClick = { selectedDate?.let(onConfirm) },
            ) {
                Text(text = stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    ) {
        DatePicker(
            state = pickerState,
            title = {
                Text(
                    text = stringResource(R.string.home_cash_flow_custom_day_title),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp),
                )
            },
            showModeToggle = true,
        )
    }
}

private const val FILTER_KEY_TODAY = "today"
private const val FILTER_KEY_ONE_WEEK = "1w"
private const val FILTER_KEY_ONE_MONTH = "1m"
private const val FILTER_KEY_ONE_YEAR = "1y"
private const val FILTER_KEY_MAX = "max"
private const val FILTER_KEY_CUSTOM_RANGE = "custom_range"
private const val FILTER_KEY_CUSTOM_DAY = "custom_day"

private const val SAMPLE_CASH_FLOW_DAYS = 900

private val DIALOG_ITEM_GAP = 2.dp
private val DIALOG_GROUP_OUTER_CORNER = 18.dp
private val DIALOG_GROUP_INNER_CORNER = 6.dp

private val DialogGroupTopShape = RoundedCornerShape(
    topStart = DIALOG_GROUP_OUTER_CORNER,
    topEnd = DIALOG_GROUP_OUTER_CORNER,
    bottomStart = DIALOG_GROUP_INNER_CORNER,
    bottomEnd = DIALOG_GROUP_INNER_CORNER,
)
private val DialogGroupMiddleShape = RoundedCornerShape(DIALOG_GROUP_INNER_CORNER)
private val DialogGroupBottomShape = RoundedCornerShape(
    topStart = DIALOG_GROUP_INNER_CORNER,
    topEnd = DIALOG_GROUP_INNER_CORNER,
    bottomStart = DIALOG_GROUP_OUTER_CORNER,
    bottomEnd = DIALOG_GROUP_OUTER_CORNER,
)

@Preview(name = "Period Dialog - Light", showBackground = true)
@Preview(
    name = "Period Dialog - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun CashFlowDateFilterDialogPreview() {
    ChremaTheme {
        Surface {
            CashFlowDateFilterDialogContent(
                selectedFilter = CashFlowDateFilter.OneMonth,
                referenceDate = DEFAULT_PREVIEW_END_DATE,
                locale = Locale.US,
                onSelectPreset = {},
                onOpenCustomRange = {},
                onOpenCustomDay = {},
                onDismissRequest = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Period Dialog - Custom Range Active", showBackground = true)
@Composable
private fun CashFlowDateFilterDialogCustomRangePreview() {
    ChremaTheme {
        Surface {
            CashFlowDateFilterDialogContent(
                selectedFilter = CashFlowDateFilter.CustomRange(
                    startDate = DEFAULT_PREVIEW_END_DATE.minusDays(10),
                    endDate = DEFAULT_PREVIEW_END_DATE,
                ),
                referenceDate = DEFAULT_PREVIEW_END_DATE,
                locale = Locale.US,
                onSelectPreset = {},
                onOpenCustomRange = {},
                onOpenCustomDay = {},
                onDismissRequest = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
