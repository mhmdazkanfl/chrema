package com.example.chrema.feature.transactions

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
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

enum class TransactionSortOrder(@param:StringRes val labelRes: Int) {
    NEWEST(R.string.transactions_sort_newest),
    OLDEST(R.string.transactions_sort_oldest),
    HIGHEST_AMOUNT(R.string.transactions_sort_highest),
    LOWEST_AMOUNT(R.string.transactions_sort_lowest),
}

@Immutable
data class TransactionFilterState(
    val searchQuery: String = "",
    val selectedType: TransactionType? = null,
    val selectedAccountId: Long? = null,
    val selectedCategoryIds: Set<Long> = emptySet(),
    val dateFilter: TransactionDateFilter = TransactionDateFilter.Month(YearMonth.now()),
    val sortOrder: TransactionSortOrder = TransactionSortOrder.NEWEST,
) {
    val hasActiveSecondaryFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            (selectedType != null) ||
            (selectedAccountId != null) ||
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
            val formatter = if (start.year == today.year && end.year == today.year) {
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
fun TransactionPeriodPickerDialog(
    selectedFilter: TransactionDateFilter,
    today: LocalDate,
    onSelectFilter: (TransactionDateFilter) -> Unit,
    onSelectCustomRange: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val currentMonth = remember(today) { YearMonth.from(today) }
    val lastMonth = remember(currentMonth) { currentMonth.minusMonths(1) }

    val presets = listOf(
        Triple(
            TransactionDateFilter.Month(currentMonth),
            stringResource(R.string.transactions_period_this_month),
            null,
        ),
        Triple(
            TransactionDateFilter.Month(lastMonth),
            stringResource(R.string.transactions_period_last_month),
            null,
        ),
        Triple(
            TransactionDateFilter.Today,
            stringResource(R.string.transactions_period_today),
            null,
        ),
        Triple(
            TransactionDateFilter.Past7Days,
            stringResource(R.string.transactions_period_past_7_days),
            null,
        ),
        Triple(
            TransactionDateFilter.Past30Days,
            stringResource(R.string.transactions_period_past_30_days),
            null,
        ),
        Triple(
            TransactionDateFilter.ThisYear,
            stringResource(R.string.transactions_period_this_year),
            null,
        ),
        Triple(
            TransactionDateFilter.AllTime,
            stringResource(R.string.transactions_period_all_time),
            null,
        ),
    )

    BasicAlertDialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Text(
                    text = stringResource(R.string.transactions_period_picker_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                        .selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                ) {
                    presets.forEachIndexed { index, (filter, label, subtitle) ->
                        val isSelected = selectedFilter == filter
                        FilterOptionRow(
                            title = label,
                            subtitle = subtitle,
                            isSelected = isSelected,
                            shapes = ListItemDefaults.segmentedShapes(
                                index = index,
                                count = presets.size,
                            ),
                            onClick = {
                                onSelectFilter(filter)
                                onDismissRequest()
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FilterOptionRow(
                        title = stringResource(R.string.transactions_period_custom_range),
                        subtitle = stringResource(R.string.transactions_period_custom_range_subtitle),
                        isSelected = selectedFilter is TransactionDateFilter.CustomRange,
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                        leadingIconRes = R.drawable.ic_date_range,
                        onClick = onSelectCustomRange,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismissRequest,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(text = stringResource(R.string.action_cancel))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
                    text = stringResource(R.string.home_cash_flow_custom_range_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp),
                )
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionAccountFilterSheet(
    accounts: List<Account>,
    selectedAccountId: Long?,
    locale: Locale,
    onSelectAccount: (Long?) -> Unit,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.transactions_account_sheet_title),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                val totalCount = accounts.size + 1
                FilterOptionRow(
                    title = stringResource(R.string.transactions_filter_all_accounts),
                    subtitle = null,
                    isSelected = selectedAccountId == null,
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = totalCount),
                    onClick = {
                        onSelectAccount(null)
                        onDismissRequest()
                    },
                )

                accounts.forEachIndexed { index, account ->
                    val formattedBalance = remember(account.balance, locale) {
                        formatCurrency(amount = account.balance, locale = locale)
                    }
                    FilterOptionRow(
                        title = account.name,
                        subtitle = formattedBalance,
                        isSelected = selectedAccountId == account.id,
                        shapes = ListItemDefaults.segmentedShapes(
                            index = index + 1,
                            count = totalCount,
                        ),
                        useTabularSubtitle = true,
                        onClick = {
                            onSelectAccount(account.id)
                            onDismissRequest()
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionCategoryFilterSheet(
    categories: List<TransactionCategory>,
    selectedCategoryIds: Set<Long>,
    onApply: (Set<Long>) -> Unit,
    onManageCategories: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var draftSelection by remember(selectedCategoryIds) { mutableStateOf(selectedCategoryIds) }
    val expenseCategories = remember(categories) {
        categories.filter { it.type == TransactionType.EXPENSE }
    }
    val incomeCategories = remember(categories) {
        categories.filter { it.type == TransactionType.INCOME }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.transactions_category_sheet_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (draftSelection.isNotEmpty()) {
                        TextButton(
                            onClick = { draftSelection = emptySet() },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(text = stringResource(R.string.transactions_category_sheet_clear))
                        }
                    }

                    TextButton(
                        onClick = {
                            onDismissRequest()
                            onManageCategories()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(text = stringResource(R.string.transactions_manage_categories_action))
                    }
                }
            }

            if (categories.isEmpty()) {
                Text(
                    text = stringResource(R.string.transactions_category_sheet_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (expenseCategories.isNotEmpty()) {
                        CategoryFilterGroup(
                            title = stringResource(R.string.transactions_filter_expense),
                            categories = expenseCategories,
                            selectedIds = draftSelection,
                            onToggle = { id ->
                                draftSelection = if (id in draftSelection) {
                                    draftSelection - id
                                } else {
                                    draftSelection + id
                                }
                            },
                        )
                    }

                    if (incomeCategories.isNotEmpty()) {
                        CategoryFilterGroup(
                            title = stringResource(R.string.transactions_filter_income),
                            categories = incomeCategories,
                            selectedIds = draftSelection,
                            onToggle = { id ->
                                draftSelection = if (id in draftSelection) {
                                    draftSelection - id
                                } else {
                                    draftSelection + id
                                }
                            },
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onApply(draftSelection)
                    onDismissRequest()
                },
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.transactions_category_sheet_done),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
            }
        }
    }
}

@Composable
private fun CategoryFilterGroup(
    title: String,
    categories: List<TransactionCategory>,
    selectedIds: Set<Long>,
    onToggle: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            categories.forEach { category ->
                val isSelected = category.id in selectedIds
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggle(category.id) },
                    label = {
                        Text(text = category.name)
                    },
                    shapes = FilterChipDefaults.shapes(),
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.transactions_sort_sheet_title),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                val entries = TransactionSortOrder.entries
                entries.forEachIndexed { index, sortOrder ->
                    FilterOptionRow(
                        title = stringResource(sortOrder.labelRes),
                        subtitle = null,
                        isSelected = selectedSort == sortOrder,
                        shapes = ListItemDefaults.segmentedShapes(
                            index = index,
                            count = entries.size,
                        ),
                        onClick = {
                            onSelectSort(sortOrder)
                            onDismissRequest()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterOptionRow(
    title: String,
    subtitle: String?,
    isSelected: Boolean,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes leadingIconRes: Int? = null,
    useTabularSubtitle: Boolean = false,
) {
    SegmentedListItem(
        selected = isSelected,
        onClick = onClick,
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        leadingContent = leadingIconRes?.let { iconRes ->
            {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        supportingContent = subtitle?.let { subtitleText ->
            {
                Text(
                    text = subtitleText,
                    style = if (useTabularSubtitle) {
                        MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                    } else {
                        MaterialTheme.typography.bodySmall
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
            text = title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
