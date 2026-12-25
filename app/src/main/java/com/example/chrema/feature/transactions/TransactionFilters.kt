package com.example.chrema.feature.transactions

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
sealed interface TransactionDateFilter {
    @Immutable
    data class Month(val yearMonth: YearMonth) : TransactionDateFilter
    data object Today : TransactionDateFilter
    data object Past7Days : TransactionDateFilter
    data object Past30Days : TransactionDateFilter
    data object ThisYear : TransactionDateFilter
    data object AllTime : TransactionDateFilter

    @Immutable
    data class CustomRange(
        val startDate: LocalDate,
        val endDate: LocalDate,
    ) : TransactionDateFilter
}

enum class TransactionSortOrder(
    @param:StringRes val shortLabelRes: Int,
    @param:StringRes val labelRes: Int,
    @param:StringRes val descriptionRes: Int,
) {
    NEWEST(
        shortLabelRes = R.string.transactions_sort_newest,
        labelRes = R.string.transactions_sort_newest_full,
        descriptionRes = R.string.transactions_sort_newest_desc,
    ),
    OLDEST(
        shortLabelRes = R.string.transactions_sort_oldest,
        labelRes = R.string.transactions_sort_oldest_full,
        descriptionRes = R.string.transactions_sort_oldest_desc,
    ),
    HIGHEST_AMOUNT(
        shortLabelRes = R.string.transactions_sort_highest,
        labelRes = R.string.transactions_sort_highest_full,
        descriptionRes = R.string.transactions_sort_highest_desc,
    ),
    LOWEST_AMOUNT(
        shortLabelRes = R.string.transactions_sort_lowest,
        labelRes = R.string.transactions_sort_lowest_full,
        descriptionRes = R.string.transactions_sort_lowest_desc,
    );

    val isDescending: Boolean
        get() = (this == NEWEST) || (this == HIGHEST_AMOUNT)

    val isAmountSort: Boolean
        get() = (this == HIGHEST_AMOUNT) || (this == LOWEST_AMOUNT)

    fun flipped(): TransactionSortOrder = when (this) {
        NEWEST -> OLDEST
        OLDEST -> NEWEST
        HIGHEST_AMOUNT -> LOWEST_AMOUNT
        LOWEST_AMOUNT -> HIGHEST_AMOUNT
    }
}

@Immutable
data class TransactionFilterState(
    val searchQuery: String = "",
    val selectedType: TransactionType? = null,
    val selectedAccountIds: Set<Long> = emptySet(),
    val selectedCategoryIds: Set<Long> = emptySet(),
    val dateFilter: TransactionDateFilter = TransactionDateFilter.Month(YearMonth.now()),
    val sortOrder: TransactionSortOrder = TransactionSortOrder.NEWEST,
) {
    val activeSheetFilterCount: Int
        get() = (if (selectedType != null) 1 else 0) +
            selectedAccountIds.size +
            selectedCategoryIds.size

    val hasActiveSecondaryFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            (selectedType != null) ||
            selectedAccountIds.isNotEmpty() ||
            selectedCategoryIds.isNotEmpty() ||
            (sortOrder != TransactionSortOrder.NEWEST)
}

fun TransactionDateFilter.matches(
    date: LocalDate,
    today: LocalDate,
): Boolean = when (this) {
    is TransactionDateFilter.Month -> YearMonth.from(date) == yearMonth
    TransactionDateFilter.Today -> date == today
    TransactionDateFilter.Past7Days -> {
        val start = today.minusDays(6)
        !date.isBefore(start) && !date.isAfter(today)
    }

    TransactionDateFilter.Past30Days -> {
        val start = today.minusDays(29)
        !date.isBefore(start) && !date.isAfter(today)
    }

    TransactionDateFilter.ThisYear -> date.year == today.year
    TransactionDateFilter.AllTime -> true
    is TransactionDateFilter.CustomRange -> {
        val start = minOf(startDate, endDate)
        val end = maxOf(startDate, endDate)
        !date.isBefore(start) && !date.isAfter(end)
    }
}

fun TransactionRecord.matchesSecondaryFilters(
    selectedType: TransactionType?,
    selectedAccountIds: Set<Long>,
    selectedCategoryIds: Set<Long>,
): Boolean {
    val matchesType = (selectedType == null) || (type == selectedType)
    val matchesAccount = selectedAccountIds.isEmpty() ||
        (account.id in selectedAccountIds) ||
        (destinationAccount?.id in selectedAccountIds)
    val matchesCategory = selectedCategoryIds.isEmpty() ||
        ((category != null) && (category.id in selectedCategoryIds))
    return matchesType && matchesAccount && matchesCategory
}

fun pruneCategoriesForType(
    selectedCategoryIds: Set<Long>,
    selectedType: TransactionType?,
    categories: List<TransactionCategory>,
): Set<Long> = when (selectedType) {
    null -> selectedCategoryIds
    TransactionType.TRANSFER -> emptySet()
    TransactionType.EXPENSE,
    TransactionType.INCOME,
    -> {
        val allowedIds = categories.asSequence()
            .filter { (_, _, type) -> type == selectedType }
            .map { (id) -> id }
            .toSet()
        selectedCategoryIds.filterTo(linkedSetOf()) { it in allowedIds }
    }
}

@Composable
fun formatTransactionPeriodLabel(
    filter: TransactionDateFilter,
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
        is TransactionDateFilter.Month -> remember(filter.yearMonth, monthFormatter) {
            filter.yearMonth.atDay(1).format(monthFormatter)
        }

        TransactionDateFilter.Today -> stringResource(R.string.transactions_period_today)
        TransactionDateFilter.Past7Days -> stringResource(R.string.transactions_period_past_7_days)
        TransactionDateFilter.Past30Days -> stringResource(R.string.transactions_period_past_30_days)
        TransactionDateFilter.ThisYear -> stringResource(R.string.transactions_period_this_year)
        TransactionDateFilter.AllTime -> stringResource(R.string.transactions_period_all_time)
        is TransactionDateFilter.CustomRange -> {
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
                stringResource(R.string.home_cash_flow_date_range_format, startText, endText)
            }
        }
    }
}

@Composable
fun TransactionTypeFilterBar(
    selectedType: TransactionType?,
    onSelectType: (TransactionType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options: List<TransactionType?> = remember {
        listOf(
            null,
            TransactionType.EXPENSE,
            TransactionType.INCOME,
            TransactionType.TRANSFER,
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, type ->
            val isSelected = selectedType == type
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            val checkedContainerColor = type?.let { transactionTypeContainerColor(it) }
                ?: MaterialTheme.colorScheme.primaryContainer
            val checkedContentColor = type?.let { transactionTypeOnContainerColor(it) }
                ?: MaterialTheme.colorScheme.onPrimaryContainer
            val labelText = type?.let { stringResource(it.labelRes()) }
                ?: stringResource(R.string.transactions_filter_all)
            val segmentWeight = when (type) {
                null -> 0.72f
                TransactionType.INCOME -> 1.04f
                TransactionType.EXPENSE -> 1.12f
                TransactionType.TRANSFER -> 1.12f
            }

            FilledTonalToggleButton(
                checked = isSelected,
                onCheckedChange = { checked ->
                    if (checked) {
                        onSelectType(type)
                    } else if (type != null) {
                        onSelectType(null)
                    }
                },
                buttonSize = ToggleButtonSize.ExtraSmall,
                shapes = shapes,
                colors = FilledTonalToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = checkedContainerColor,
                    checkedContentColor = checkedContentColor,
                ),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.weight(segmentWeight),
            ) {
                Text(
                    text = labelText,
                    style = if (isSelected) {
                        MaterialTheme.typography.labelLargeEmphasized
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionPeriodPickerSheet(
    selectedFilter: TransactionDateFilter,
    today: LocalDate,
    locale: Locale,
    onSelectFilter: (TransactionDateFilter) -> Unit,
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
        TransactionPeriodPickerSheetContent(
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
    val filter: TransactionDateFilter,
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
    return stringResource(R.string.home_cash_flow_date_range_format, startText, endText)
}

@Composable
internal fun TransactionPeriodPickerSheetContent(
    selectedFilter: TransactionDateFilter,
    today: LocalDate,
    locale: Locale,
    onSelectFilter: (TransactionDateFilter) -> Unit,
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
                filter = TransactionDateFilter.Month(currentMonth),
                label = stringResource(R.string.transactions_period_this_month),
                subtitle = currentMonthSubtitle,
            ),
            PeriodPresetOption(
                filter = TransactionDateFilter.Month(lastMonth),
                label = stringResource(R.string.transactions_period_last_month),
                subtitle = lastMonthSubtitle,
            ),
        ),
        listOf(
            PeriodPresetOption(
                filter = TransactionDateFilter.Today,
                label = stringResource(R.string.transactions_period_today),
                subtitle = todaySubtitle,
                weight = 0.72f,
            ),
            PeriodPresetOption(
                filter = TransactionDateFilter.Past7Days,
                label = stringResource(R.string.transactions_period_past_7_days),
                subtitle = past7DaysSubtitle,
                weight = 1.08f,
            ),
            PeriodPresetOption(
                filter = TransactionDateFilter.Past30Days,
                label = stringResource(R.string.transactions_period_past_30_days),
                subtitle = past30DaysSubtitle,
                weight = 1.20f,
            ),
        ),
        listOf(
            PeriodPresetOption(
                filter = TransactionDateFilter.ThisYear,
                label = stringResource(R.string.transactions_period_this_year),
                subtitle = thisYearSubtitle,
            ),
            PeriodPresetOption(
                filter = TransactionDateFilter.AllTime,
                label = stringResource(R.string.transactions_period_max),
                subtitle = stringResource(R.string.transactions_period_all_time),
            ),
        ),
    )

    val customDateSubtitle = (selectedFilter as? TransactionDateFilter.CustomRange)?.let {
        formatTransactionPeriodLabel(filter = it, today = today, locale = locale)
    } ?: stringResource(R.string.transactions_period_custom_date_subtitle)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.transactions_period_picker_title),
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
                    rowPresets.forEachIndexed { index, option ->
                        val isSelected = selectedFilter == option.filter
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
                                    onCheckedChange = { onSelectFilter(option.filter) },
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
                                        .weight(option.weight)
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
                                                text = option.label,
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
                                            text = option.subtitle,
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
                                            Text(text = option.label)
                                            Text(
                                                text = option.subtitle,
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
                                        onSelectFilter(option.filter)
                                        menuState.dismiss()
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }

        val isCustomRangeSelected = selectedFilter is TransactionDateFilter.CustomRange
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
                    style = MaterialTheme.typography.bodySmall,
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
                text = stringResource(R.string.transactions_period_custom_date),
                style = MaterialTheme.typography.titleSmallEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun TransactionCustomDateRangeDialog(
    initialRange: TransactionDateFilter.CustomRange?,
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
                    text = stringResource(R.string.transactions_period_custom_date_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp),
                )
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFilterSheet(
    filterState: TransactionFilterState,
    accounts: List<Account>,
    categories: List<TransactionCategory>,
    periodTransactions: List<TransactionRecord>,
    locale: Locale,
    onApplyFilters: (
        selectedType: TransactionType?,
        selectedAccountIds: Set<Long>,
        selectedCategoryIds: Set<Long>,
    ) -> Unit,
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
        modifier = Modifier.fillMaxHeight(),
    ) {
        TransactionFilterSheetContent(
            filterState = filterState,
            accounts = accounts,
            categories = categories,
            periodTransactions = periodTransactions,
            locale = locale,
            onApplyFilters = { type, accountIds, categoryIds ->
                onApplyFilters(type, accountIds, categoryIds)
                onDismissRequest()
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
internal fun TransactionFilterSheetContent(
    filterState: TransactionFilterState,
    accounts: List<Account>,
    categories: List<TransactionCategory>,
    periodTransactions: List<TransactionRecord>,
    locale: Locale,
    onApplyFilters: (
        selectedType: TransactionType?,
        selectedAccountIds: Set<Long>,
        selectedCategoryIds: Set<Long>,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draftType by remember(filterState) { mutableStateOf(filterState.selectedType) }
    var draftAccountIds by remember(filterState) { mutableStateOf(filterState.selectedAccountIds) }
    var draftCategoryIds by remember(filterState) { mutableStateOf(filterState.selectedCategoryIds) }

    val expenseCategories = remember(categories) {
        categories.filter { (_, _, type) -> type == TransactionType.EXPENSE }
    }
    val incomeCategories = remember(categories) {
        categories.filter { (_, _, type) -> type == TransactionType.INCOME }
    }

    val matchingCount = remember(periodTransactions, draftType, draftAccountIds, draftCategoryIds) {
        periodTransactions.count { tx ->
            tx.matchesSecondaryFilters(
                selectedType = draftType,
                selectedAccountIds = draftAccountIds,
                selectedCategoryIds = draftCategoryIds,
            )
        }
    }

    val hasDraftFilters = (draftType != null) ||
        draftAccountIds.isNotEmpty() ||
        draftCategoryIds.isNotEmpty()

    val scrollState = rememberScrollState()
    val topFadeAlpha by animateFloatAsState(
        targetValue = if (scrollState.canScrollBackward) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "filterSheetTopScrollFade",
    )
    val bottomFadeAlpha by animateFloatAsState(
        targetValue = if (scrollState.canScrollForward) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "filterSheetBottomScrollFade",
    )
    val sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        // Sticky header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp)
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.transactions_filter_sheet_title),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )

            AnimatedVisibility(
                visible = hasDraftFilters,
                enter = fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
                exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                TextButton(
                    onClick = {
                        draftType = null
                        draftAccountIds = emptySet()
                        draftCategoryIds = emptySet()
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.transactions_filter_reset_action))
                }
            }
        }

        // Fixed-height scrollable body with edge fade indicators when more content can scroll
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // 1. Transaction type
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterSectionHeader(
                        title = stringResource(R.string.transactions_filter_section_type),
                    )
                    TransactionTypeFilterBar(
                        selectedType = draftType,
                        onSelectType = { nextType ->
                            draftType = nextType
                            draftCategoryIds = pruneCategoriesForType(
                                selectedCategoryIds = draftCategoryIds,
                                selectedType = nextType,
                                categories = categories,
                            )
                        },
                    )
                }

                // 2. Accounts (multi-select)
                if (accounts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterSectionHeader(
                            title = stringResource(R.string.transactions_filter_section_accounts),
                            selectedCount = draftAccountIds.size,
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                        ) {
                            accounts.forEachIndexed { index, (id, _, name, _, balance) ->
                                val isSelected = id in draftAccountIds
                                val formattedBalance = remember(balance, locale) {
                                    formatCurrency(amount = balance, locale = locale)
                                }
                                AccountMultiSelectRow(
                                    name = name,
                                    formattedBalance = formattedBalance,
                                    isSelected = isSelected,
                                    shapes = ListItemDefaults.segmentedShapes(
                                        index = index,
                                        count = accounts.size,
                                    ),
                                    onToggle = {
                                        draftAccountIds = if (isSelected) {
                                            draftAccountIds - id
                                        } else {
                                            draftAccountIds + id
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                // 3. Categories (hidden for Transfers; contextual for Expense / Income)
                AnimatedVisibility(
                    visible = draftType != TransactionType.TRANSFER,
                    enter = expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                        fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterSectionHeader(
                            title = stringResource(R.string.transactions_filter_section_categories),
                            selectedCount = draftCategoryIds.size,
                        )

                        val showExpenseGroup = ((draftType == null) || (draftType == TransactionType.EXPENSE)) &&
                            expenseCategories.isNotEmpty()
                        val showIncomeGroup = ((draftType == null) || (draftType == TransactionType.INCOME)) &&
                            incomeCategories.isNotEmpty()

                        if (!showExpenseGroup && !showIncomeGroup) {
                            Text(
                                text = stringResource(R.string.transactions_category_sheet_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            val extendedColors = ChremaThemeDefaults.extendedColors
                            val toggleCategory: (Long) -> Unit = { id ->
                                draftCategoryIds = if (id in draftCategoryIds) {
                                    draftCategoryIds - id
                                } else {
                                    draftCategoryIds + id
                                }
                            }

                            if (showExpenseGroup) {
                                CategoryChipGroup(
                                    title = if ((draftType == null) && showIncomeGroup) {
                                        stringResource(R.string.transactions_filter_expense)
                                    } else {
                                        null
                                    },
                                    categories = expenseCategories,
                                    selectedIds = draftCategoryIds,
                                    selectedContainerColor = extendedColors.expenseContainer,
                                    selectedContentColor = extendedColors.onExpenseContainer,
                                    onToggle = toggleCategory,
                                )
                            }

                            if (showIncomeGroup) {
                                CategoryChipGroup(
                                    title = if ((draftType == null) && showExpenseGroup) {
                                        stringResource(R.string.transactions_filter_income)
                                    } else {
                                        null
                                    },
                                    categories = incomeCategories,
                                    selectedIds = draftCategoryIds,
                                    selectedContainerColor = extendedColors.incomeContainer,
                                    selectedContentColor = extendedColors.onIncomeContainer,
                                    onToggle = toggleCategory,
                                )
                            }
                        }
                    }
                }
            }

            // Subtle top scroll fade when scrolled down
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(16.dp)
                    .graphicsLayer { alpha = topFadeAlpha }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(sheetContainerColor, Color.Transparent),
                        ),
                    ),
            )

            // Bottom scroll fade above the apply button when more content is below
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(40.dp)
                    .graphicsLayer { alpha = bottomFadeAlpha }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, sheetContainerColor),
                        ),
                    ),
            )
        }

        // Sticky footer with live result count CTA
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 24.dp),
        ) {
            val ctaText = if (matchingCount == 0) {
                stringResource(R.string.transactions_filter_show_no_results)
            } else {
                pluralStringResource(
                    R.plurals.transactions_filter_show_results,
                    matchingCount,
                    matchingCount,
                )
            }

            Button(
                onClick = { onApplyFilters(draftType, draftAccountIds, draftCategoryIds) },
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            ) {
                Text(
                    text = ctaText,
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
        }
    }
}

@Composable
private fun FilterSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    selectedCount: Int = 0,
) {
    Row(
        modifier = modifier.heightIn(min = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (selectedCount > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = stringResource(R.string.transactions_filter_selected_count, selectedCount),
                    style = MaterialTheme.typography.labelSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun AccountMultiSelectRow(
    name: String,
    formattedBalance: String,
    isSelected: Boolean,
    shapes: ListItemShapes,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        checked = isSelected,
        onCheckedChange = { onToggle() },
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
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
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        leadingContent = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            if (isSelected) {
                                R.drawable.ic_accounts_filled
                            } else {
                                R.drawable.ic_accounts_outlined
                            },
                        ),
                        contentDescription = null,
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        supportingContent = {
            Text(
                text = formattedBalance,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            SelectionCheckIndicator(isSelected = isSelected)
        },
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmallEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SelectionCheckIndicator(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(22.dp),
        shape = CircleShape,
        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        border = if (isSelected) {
            null
        } else {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
        },
    ) {
        if (isSelected) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun CategoryChipGroup(
    title: String?,
    categories: List<TransactionCategory>,
    selectedIds: Set<Long>,
    selectedContainerColor: Color,
    selectedContentColor: Color,
    onToggle: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        title?.let { heading ->
            Text(
                text = heading,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            categories.forEach { (id, name) ->
                val isSelected = id in selectedIds
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggle(id) },
                    shapes = FilterChipDefaults.shapes(),
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = selectedContainerColor,
                        selectedLabelColor = selectedContentColor,
                        selectedLeadingIconColor = selectedContentColor,
                    ),
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        null
                    },
                    label = {
                        Text(
                            text = name,
                            style = if (isSelected) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                        )
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionSortSheet(
    selectedSort: TransactionSortOrder,
    onSelectSort: (TransactionSortOrder) -> Unit,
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
        TransactionSortSheetContent(
            selectedSort = selectedSort,
            onSelectSort = { sortOrder ->
                onSelectSort(sortOrder)
                onDismissRequest()
            },
        )
    }
}

@Composable
internal fun TransactionSortSheetContent(
    selectedSort: TransactionSortOrder,
    onSelectSort: (TransactionSortOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateOptions = remember {
        listOf(TransactionSortOrder.NEWEST, TransactionSortOrder.OLDEST)
    }
    val amountOptions = remember {
        listOf(TransactionSortOrder.HIGHEST_AMOUNT, TransactionSortOrder.LOWEST_AMOUNT)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.transactions_sort_sheet_title),
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )

        SortOptionGroup(
            groupTitle = stringResource(R.string.transactions_sort_group_date),
            iconRes = R.drawable.ic_schedule,
            options = dateOptions,
            selectedSort = selectedSort,
            onSelectSort = onSelectSort,
        )

        SortOptionGroup(
            groupTitle = stringResource(R.string.transactions_sort_group_amount),
            iconRes = R.drawable.ic_payments,
            options = amountOptions,
            selectedSort = selectedSort,
            onSelectSort = onSelectSort,
        )
    }
}

@Composable
private fun SortOptionGroup(
    groupTitle: String,
    @DrawableRes iconRes: Int,
    options: List<TransactionSortOrder>,
    selectedSort: TransactionSortOrder,
    onSelectSort: (TransactionSortOrder) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = groupTitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            options.forEachIndexed { index, sortOrder ->
                val isSelected = selectedSort == sortOrder
                SegmentedListItem(
                    selected = isSelected,
                    onClick = { onSelectSort(sortOrder) },
                    shapes = ListItemDefaults.segmentedShapes(
                        index = index,
                        count = options.size,
                    ),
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
                    supportingContent = {
                        Text(
                            text = stringResource(sortOrder.descriptionRes),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingContent = if (isSelected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        null
                    },
                ) {
                    Text(
                        text = stringResource(sortOrder.labelRes),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Preview(name = "Filter Sheet - Light", showBackground = true, heightDp = 640)
@Preview(
    name = "Filter Sheet - Dark",
    showBackground = true,
    heightDp = 640,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TransactionFilterSheetPreview() {
    ChremaTheme {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxSize(),
        ) {
            TransactionFilterSheetContent(
                filterState = TransactionFilterState(
                    selectedType = TransactionType.EXPENSE,
                    selectedAccountIds = setOf(1L),
                    selectedCategoryIds = setOf(1L, 3L),
                ),
                accounts = listOf(
                    Account(1, null, "Main Checking", "", BigDecimal("5250.50")),
                    Account(2, null, "Savings", "", BigDecimal("9200.00")),
                    Account(3, null, "Credit Card", "", BigDecimal("-420.00")),
                    Account(4, null, "Cash Wallet", "", BigDecimal("180.00")),
                ),
                categories = listOf(
                    TransactionCategory(1, "Food & Dining", TransactionType.EXPENSE),
                    TransactionCategory(2, "Groceries", TransactionType.EXPENSE),
                    TransactionCategory(3, "Transport", TransactionType.EXPENSE),
                    TransactionCategory(4, "Subscriptions", TransactionType.EXPENSE),
                    TransactionCategory(5, "Utilities", TransactionType.EXPENSE),
                    TransactionCategory(6, "Health", TransactionType.EXPENSE),
                    TransactionCategory(7, "Entertainment", TransactionType.EXPENSE),
                    TransactionCategory(8, "Salary", TransactionType.INCOME),
                ),
                periodTransactions = emptyList(),
                locale = Locale.US,
                onApplyFilters = { _, _, _ -> },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 16.dp),
            )
        }
    }
}

@Preview(name = "Sort Sheet - Light", showBackground = true)
@Preview(
    name = "Sort Sheet - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TransactionSortSheetPreview() {
    ChremaTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            TransactionSortSheetContent(
                selectedSort = TransactionSortOrder.HIGHEST_AMOUNT,
                onSelectSort = {},
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Preview(name = "Period Sheet - Light", showBackground = true)
@Composable
private fun TransactionPeriodSheetPreview() {
    ChremaTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            TransactionPeriodPickerSheetContent(
                selectedFilter = TransactionDateFilter.Month(YearMonth.of(2026, 12)),
                today = LocalDate.of(2026, 12, 25),
                locale = Locale.US,
                onSelectFilter = {},
                onSelectCustomRange = {},
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}
